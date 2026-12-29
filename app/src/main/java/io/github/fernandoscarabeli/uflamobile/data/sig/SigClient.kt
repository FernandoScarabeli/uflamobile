package io.github.fernandoscarabeli.uflamobile.data.sig

import io.github.fernandoscarabeli.uflamobile.data.SourceError
import io.github.fernandoscarabeli.uflamobile.data.SourceException
import io.github.fernandoscarabeli.uflamobile.data.getBytes
import io.github.fernandoscarabeli.uflamobile.data.getText
import io.github.fernandoscarabeli.uflamobile.data.newHttpClient
import io.github.fernandoscarabeli.uflamobile.data.postForm
import io.github.fernandoscarabeli.uflamobile.domain.Assessment
import io.github.fernandoscarabeli.uflamobile.domain.ClassSession
import io.github.fernandoscarabeli.uflamobile.domain.CourseProgress
import io.github.fernandoscarabeli.uflamobile.domain.DayMenu
import java.time.LocalDate
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import org.jsoup.Jsoup
import org.jsoup.nodes.Document

/** O que o SIG mostra do período atual. Parte nula é página que o app não conseguiu ler. */
data class SigTerm(
    val subjects: List<SigSubject>,
    val classes: List<ClassSession>?,
    /** Nulo se não foi pedido. */
    val course: SigCourse?
) {
    val hasUnreadablePart: Boolean
        get() = classes == null || course?.hasUnreadablePart == true || subjects.any { it.assessments == null }
}

/** O que é do curso inteiro e quase nunca muda. Parte nula é página que o app não conseguiu ler. */
data class SigCourse(val credits: Map<String, Int>?, val progress: CourseProgress?) {
    val hasUnreadablePart: Boolean get() = credits == null || progress == null
}

data class SigSubject(
    val enrollmentId: String,
    val code: String,
    val name: String,
    val classGroup: String,
    val officialGrade: Double?,
    val assessments: List<Assessment>?,
    val syllabusUrl: String?
)

/** Uma sessão no SIG, só de leitura. Chame [signIn] antes do resto, menos de [fetchMenus]. */
class SigClient(private val baseUrl: HttpUrl = "https://sig.ufla.br/".toHttpUrl()) {
    private val http = newHttpClient()

    /** Poucos pedidos por vez, pra não pesar no SIG. */
    private val slots = Semaphore(MAX_PARALLEL_REQUESTS)

    suspend fun signIn(username: String, password: String) {
        val loginUrl = url("modulos/login/index.php")
        val form = SigPages.loginForm(Jsoup.parse(http.getText(loginUrl), loginUrl.toString()), username, password)
        val response = Jsoup.parse(http.postForm(ownUrl(form.action), form.fields))
        if (SigPages.hasLoginForm(response)) {
            throw SourceException(SourceError.REJECTED, "O SIG recusou o login")
        }
    }

    /** Se todas as matérias estiverem em [knownIds], as páginas do curso não são lidas de novo. */
    suspend fun fetchTerm(knownIds: Set<String> = emptySet()): SigTerm = coroutineScope {
        val course = if (knownIds.isEmpty()) async { fetchCourse() } else null
        val classes = async { orNullIfUnreadable { SigPages.classes(getPage("$STUDENT_PAGES/horario.php")) } }
        val subjects = fetchSubjects()
        val hasNewSubject = subjects.any { it.enrollmentId !in knownIds }
        SigTerm(subjects, classes.await(), course?.await() ?: if (hasNewSubject) fetchCourse() else null)
    }

    private suspend fun fetchCourse(): SigCourse = coroutineScope {
        val credits =
            async { orNullIfUnreadable { SigPages.credits(getPage("$STUDENT_PAGES/dados_matriz_curricular.php")) } }
        val progress = async { orNullIfUnreadable { fetchProgress() } }
        SigCourse(credits.await(), progress.await())
    }

    /** Matérias e notas. As de [closedIds] já têm nota final, então as avaliações não são lidas de novo. */
    suspend fun fetchSubjects(closedIds: Set<String> = emptySet()): List<SigSubject> = coroutineScope {
        fetchSubjectRows().map { row ->
            val isClosed = row.officialGrade != null && row.enrollmentId in closedIds
            async {
                SigSubject(
                    enrollmentId = row.enrollmentId,
                    code = row.code,
                    name = row.name,
                    classGroup = row.classGroup,
                    officialGrade = row.officialGrade,
                    assessments = if (isClosed) {
                        null
                    } else {
                        orNullIfUnreadable { SigPages.assessments(getPage(ownUrl(row.gradesUrl))) }
                    },
                    syllabusUrl = row.syllabusUrl
                )
            }
        }.awaitAll()
    }

    /** Da página de dados do aluno, que tem muita coisa pessoal, o app só tira a previsão de formatura. */
    private suspend fun fetchProgress(): CourseProgress = coroutineScope {
        val expectedEnd = async { SigPages.expectedEnd(getPage("$STUDENT_PAGES/dados_aluno.php")) }
        SigPages.progress(getPage("$STUDENT_PAGES/progresso_curso.php")).copy(expectedEnd = expectedEnd.await())
    }

    /** O cardápio do RU em cada dia, sem os que o app não conseguiu ler. É público, então não precisa de login. */
    suspend fun fetchMenus(days: List<LocalDate>): List<DayMenu> = coroutineScope {
        val pageUrl = url("modulos/publico/praec/consultar_cardapios.php")
        days.map { day ->
            async {
                val fields = mapOf(
                    "data_dia" to "${day.dayOfMonth}",
                    "data_mes" to "${day.monthValue}",
                    "data_ano" to "${day.year}",
                    "enviar" to "Consultar"
                )
                val html = slots.withPermit { http.postForm(pageUrl, fields) }
                orNullIfUnreadable { SigPages.menu(Jsoup.parse(html, pageUrl.toString()), day) }
            }
        }.awaitAll().filterNotNull()
    }

    /** Nulo se o aluno não tiver cadastro no RU. */
    suspend fun fetchRestaurantCredits(): Int? = SigPages.restaurantCredits(getPage(RESTAURANT_PAGE))

    /** PDF do plano de ensino. */
    suspend fun fetchSyllabus(syllabusUrl: String): ByteArray = slots.withPermit { http.getBytes(ownUrl(syllabusUrl)) }

    /** Nas férias o SIG já marca o período seguinte, ainda sem matérias. Aí vale o que acabou de fechar. */
    private suspend fun fetchSubjectRows(): List<SubjectRow> {
        val pageUrl = url("$STUDENT_PAGES/disciplinas_cursadas.php")

        suspend fun send(form: SigForm): Document =
            signedInPage(slots.withPermit { http.postForm(ownUrl(form.action), form.fields) }, pageUrl)

        val current = send(SigPages.currentTermForm(getPage(pageUrl)))
        val subjects = SigPages.subjects(current)
        if (subjects.isNotEmpty()) return subjects
        return SigPages.previousTermForm(current)?.let { SigPages.subjects(send(it)) }.orEmpty()
    }

    private suspend fun getPage(path: String): Document = getPage(url(path))

    private suspend fun getPage(pageUrl: HttpUrl): Document =
        signedInPage(slots.withPermit { http.getText(pageUrl) }, pageUrl)

    private fun signedInPage(html: String, pageUrl: HttpUrl): Document {
        val page = Jsoup.parse(html, pageUrl.toString())
        if (SigPages.hasLoginForm(page)) throw SourceException(SourceError.SESSION_EXPIRED, "O SIG pediu login de novo")
        return page
    }

    private fun url(path: String): HttpUrl = baseUrl.newBuilder().addPathSegments(path).build()

    /** Os endereços vêm do HTML, então a senha e a sessão só seguem se forem do próprio SIG. */
    private fun ownUrl(address: String): HttpUrl = address.toHttpUrlOrNull()
        ?.takeIf { it.scheme == baseUrl.scheme && it.host == baseUrl.host && it.port == baseUrl.port }
        ?: throw SourceException(SourceError.UNREADABLE, "Endereço de fora do SIG")

    private suspend fun <T> orNullIfUnreadable(read: suspend () -> T): T? = try {
        read()
    } catch (e: SourceException) {
        if (e.error == SourceError.UNREADABLE) null else throw e
    }

    companion object {
        private const val STUDENT_PAGES = "modulos/alunos/utilidades"
        private const val RESTAURANT_PAGE = "modulos/restaurante_universitario/utilizador/index.php"
        private const val MAX_PARALLEL_REQUESTS = 3

        /** Onde o aluno compra créditos, no navegador. */
        const val RESTAURANT_URL = "https://sig.ufla.br/$RESTAURANT_PAGE"
    }
}
