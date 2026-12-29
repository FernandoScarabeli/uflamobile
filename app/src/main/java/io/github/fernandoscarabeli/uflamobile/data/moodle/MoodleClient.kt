package io.github.fernandoscarabeli.uflamobile.data.moodle

import io.github.fernandoscarabeli.uflamobile.data.SourceError
import io.github.fernandoscarabeli.uflamobile.data.SourceException
import io.github.fernandoscarabeli.uflamobile.data.newHttpClient
import io.github.fernandoscarabeli.uflamobile.data.postForm
import io.github.fernandoscarabeli.uflamobile.domain.Delivery
import io.github.fernandoscarabeli.uflamobile.domain.DueDate
import io.github.fernandoscarabeli.uflamobile.domain.Material
import io.github.fernandoscarabeli.uflamobile.domain.MaterialKind
import io.github.fernandoscarabeli.uflamobile.domain.Submission
import io.github.fernandoscarabeli.uflamobile.domain.findSubjectCode
import java.time.Instant
import java.time.ZoneId
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.serialization.KSerializer
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import org.jsoup.parser.Parser

/** Uma turma no Campus Virtual. */
@Serializable
data class MoodleCourse(val id: Long, val subjectCode: String)

/** Uma sessão no Campus Virtual, pela mesma API do app oficial do Moodle. Chame [signIn] antes do resto. */
class MoodleClient(private val baseUrl: HttpUrl = "https://campusvirtual.ufla.br/presencial/".toHttpUrl()) {
    private val http = newHttpClient()
    private val slots = Semaphore(MAX_PARALLEL_REQUESTS)
    private var token = ""

    suspend fun signIn(username: String, password: String) {
        val answer = http.postForm(
            url("login/token.php"),
            mapOf("username" to username, "password" to password, "service" to "moodle_mobile_app")
        ).parse(TokenAnswer.serializer())
        token = answer.token ?: throw SourceException(
            if (answer.errorcode == "invalidlogin") SourceError.REJECTED else SourceError.UNAVAILABLE,
            "Campus Virtual não deu acesso: ${answer.errorcode}"
        )
    }

    /** Turmas das matérias do período mais recente. */
    suspend fun fetchCourses(): List<MoodleCourse> {
        val userId = call("core_webservice_get_site_info", SiteInfo.serializer()).userid
        val courses = call(
            "core_enrol_get_users_courses",
            ListSerializer(Course.serializer()),
            mapOf("userid" to userId.toString())
        )
        val currentTerm = courses.filter { it.subjectCode != null }.mapNotNull { it.term }.maxOrNull()
        return courses
            .filter { it.term == currentTerm }
            .mapNotNull { course -> course.subjectCode?.let { MoodleCourse(course.id, it) } }
    }

    /**
     * Tarefas do período, mesmo as vencidas, e o que mais tiver prazo de [now] em diante, como
     * questionários. [known] é o que já foi lido antes: evita perguntar de novo por tarefa encerrada.
     *
     * Com [onlyChanges], também não pergunta pelo envio de tarefa conhecida que segue com o mesmo prazo.
     */
    suspend fun fetchDeliveries(
        courses: List<MoodleCourse>,
        now: Instant,
        known: List<Delivery>,
        onlyChanges: Boolean = false
    ): List<Delivery> = coroutineScope {
        val knownById = known.associateBy { it.id }
        val upcoming = async { fetchUpcoming(now) }
        val assignments = fetchAssignments(courses).map { (assignment, code) ->
            async {
                val old = knownById[assignment.cmid]
                if (onlyChanges && old != null && assignment.isSameAs(old, now)) {
                    old
                } else {
                    assignment.toDelivery(code, now, old)
                }
            }
        }.awaitAll()
        (assignments + upcoming.await()).distinctBy { it.id }
    }

    /** O que vence logo é sempre conferido, pra não lembrar de entrega já enviada. */
    private fun Assignment.isSameAs(old: Delivery, now: Instant): Boolean {
        val isSoon = duedate - now.epochSecond in 0..SOON_SECONDS && !old.submission.isDone
        return !isSoon && plainText(name) == old.title && dueDateOf(duedate) == old.due
    }

    /** O calendário só traz o que o aluno ainda não fez. */
    private suspend fun fetchUpcoming(now: Instant): List<Delivery> = call(
        "core_calendar_get_action_events_by_timesort",
        EventList.serializer(),
        mapOf("timesortfrom" to now.epochSecond.toString(), "limitnum" to MAX_EVENTS.toString())
    ).events.map { event ->
        Delivery(
            // O mesmo número da tarefa ou do questionário nas outras respostas.
            id = event.instance ?: event.id,
            title = plainText(event.activityname ?: event.name),
            subjectCode = event.course?.subjectCode,
            due = dueDateOf(event.timesort),
            url = event.url?.takeIf(::isOwnUrl)
        )
    }

    private suspend fun fetchAssignments(courses: List<MoodleCourse>): List<Pair<Assignment, String>> {
        // Sem turma nenhuma, o Moodle devolveria as tarefas de todos os períodos.
        if (courses.isEmpty()) return emptyList()
        val codes = courses.associate { it.id to it.subjectCode }
        val ids = courses.withIndex().associate { (index, course) -> "courseids[$index]" to course.id.toString() }
        return call("mod_assign_get_assignments", AssignmentCourses.serializer(), ids).courses.flatMap { course ->
            val code = codes[course.id] ?: return@flatMap emptyList()
            course.assignments.filter { it.duedate > 0 }.map { it to code }
        }
    }

    private suspend fun Assignment.toDelivery(subjectCode: String, now: Instant, known: Delivery?): Delivery {
        val isSettled = known != null && known.submission.isDone && duedate < now.epochSecond
        val attempt = if (isSettled || nosubmissions == 1) null else fetchAttempt(id)
        val extension = attempt?.extensionduedate ?: 0
        return Delivery(
            id = cmid,
            title = plainText(name),
            subjectCode = subjectCode,
            due = dueDateOf(maxOf(duedate, extension)),
            url = url("mod/assign/view.php").newBuilder().addQueryParameter("id", cmid.toString()).build().toString(),
            submission = if (nosubmissions == 1) null else attempt?.submissionState() ?: known?.submission
        )
    }

    private val Submission?.isDone get() = this == Submission.SENT || this == Submission.GRADED

    /** Nulo se o Campus Virtual não disser. Uma tarefa com problema não impede as outras. */
    private suspend fun fetchAttempt(assignmentId: Long): Attempt? = try {
        call(
            "mod_assign_get_submission_status",
            SubmissionStatus.serializer(),
            mapOf("assignid" to assignmentId.toString())
        ).lastattempt
    } catch (e: SourceException) {
        if (e.error == SourceError.SESSION_EXPIRED) throw e
        null
    }

    private fun Attempt.submissionState(): Submission? = when {
        graded -> Submission.GRADED
        submission?.status == SUBMITTED || teamsubmission?.status == SUBMITTED -> Submission.SENT
        submissionsenabled -> Submission.NOT_SENT
        else -> null
    }

    suspend fun fetchMaterials(courses: List<MoodleCourse>): List<Material> = coroutineScope {
        courses.map { async { fetchMaterials(it) } }.awaitAll().flatten()
    }

    private suspend fun fetchMaterials(course: MoodleCourse): List<Material> = call(
        "core_course_get_contents",
        ListSerializer(Section.serializer()),
        mapOf("courseid" to course.id.toString())
    ).flatMap { section ->
        section.modules
            .filter { it.uservisible && it.url != null && isOwnUrl(it.url) }
            .mapNotNull { it.toMaterial(course.subjectCode, plainText(section.name)) }
    }

    private fun Module.toMaterial(subjectCode: String, section: String): Material? {
        val kind = MATERIAL_KINDS[modname] ?: return null
        val main = contents.firstOrNull()
        // O link abre direto, sem pedir o login do Campus Virtual no navegador.
        val link = main?.fileurl?.takeIf { kind == MaterialKind.LINK }?.toHttpUrlOrNull()?.toString()
        return Material(
            id = id,
            title = plainText(name),
            subjectCode = subjectCode,
            section = section,
            url = link ?: url!!,
            kind = kind,
            extension = main?.filename?.substringAfterLast('.', "")?.lowercase()
                ?.takeIf { kind == MaterialKind.FILE && it.length in 1..MAX_EXTENSION },
            sizeBytes = contents.sumOf { it.filesize }
                .takeIf { it > 0 && (kind == MaterialKind.FILE || kind == MaterialKind.FOLDER) }
        )
    }

    private suspend fun <T> call(
        function: String,
        serializer: KSerializer<T>,
        parameters: Map<String, String> = emptyMap()
    ): T {
        val fields = mapOf("wstoken" to token, "wsfunction" to function, "moodlewsrestformat" to "json") + parameters
        val body = slots.withPermit { http.postForm(url("webservice/rest/server.php"), fields) }
        // Um erro do Moodle vem com status 200, no lugar da resposta.
        val answer = body.parse(JsonElement.serializer())
        val error = (answer as? JsonObject)?.get("errorcode")
        if (error != null) {
            val expired = error.toString().contains("invalidtoken")
            throw SourceException(
                if (expired) SourceError.SESSION_EXPIRED else SourceError.UNAVAILABLE,
                "$function: $error"
            )
        }
        return readable { JSON.decodeFromJsonElement(serializer, answer) }
    }

    private fun <T> String.parse(serializer: KSerializer<T>): T = readable { JSON.decodeFromString(serializer, this) }

    private inline fun <T> readable(decode: () -> T): T = try {
        decode()
    } catch (_: SerializationException) {
        // Sem a causa: a mensagem dela traz um pedaço da resposta.
        throw SourceException(SourceError.UNREADABLE, "Resposta desconhecida do Campus Virtual")
    }

    private fun dueDateOf(epochSecond: Long): DueDate {
        val due = Instant.ofEpochSecond(epochSecond).atZone(CAMPUS_ZONE)
        return DueDate(due.toLocalDate(), due.toLocalTime())
    }

    private fun url(path: String): HttpUrl = baseUrl.newBuilder().addPathSegments(path).build()

    private fun isOwnUrl(address: String) = address.startsWith(baseUrl.toString())

    /** O nome curto é como "ABC123-2030/1--10A-14A". */
    private val Course.subjectCode: String? get() = findSubjectCode(shortname)

    private val Course.term: String? get() = TERM.find(shortname)?.value

    @Serializable
    private class TokenAnswer(val token: String? = null, val errorcode: String? = null)

    @Serializable
    private class SiteInfo(val userid: Long)

    @Serializable
    private class EventList(val events: List<Event>)

    @Serializable
    private class Event(
        val id: Long,
        val instance: Long? = null,
        val name: String,
        val activityname: String? = null,
        val timesort: Long,
        val course: Course? = null,
        val url: String? = null
    )

    @Serializable
    private class AssignmentCourses(val courses: List<AssignmentCourse>)

    @Serializable
    private class AssignmentCourse(val id: Long, val assignments: List<Assignment> = emptyList())

    @Serializable
    private class Assignment(
        val id: Long,
        val cmid: Long,
        val name: String,
        val duedate: Long = 0,
        /** 1 quando a entrega é fora do Campus Virtual. */
        val nosubmissions: Int = 0
    )

    @Serializable
    private class SubmissionStatus(val lastattempt: Attempt? = null)

    @Serializable
    private class Attempt(
        val submission: SubmissionInfo? = null,
        val teamsubmission: SubmissionInfo? = null,
        val submissionsenabled: Boolean = false,
        val graded: Boolean = false,
        val extensionduedate: Long = 0
    )

    @Serializable
    private class SubmissionInfo(val status: String = "")

    @Serializable
    private class Course(val id: Long, val shortname: String = "")

    @Serializable
    private class Section(val name: String = "", val modules: List<Module> = emptyList())

    @Serializable
    private class Module(
        val id: Long,
        val name: String,
        val modname: String,
        val url: String? = null,
        val uservisible: Boolean = true,
        val contents: List<Content> = emptyList()
    )

    @Serializable
    private class Content(val filename: String = "", val filesize: Long = 0, val fileurl: String? = null)

    private companion object {
        /** O maior valor que o Moodle aceita. */
        const val MAX_EVENTS = 50
        const val MAX_PARALLEL_REQUESTS = 3
        const val SOON_SECONDS = 2 * 24 * 60 * 60L
        val TERM = Regex("\\d{4}/\\d")
        val CAMPUS_ZONE: ZoneId = ZoneId.of("America/Sao_Paulo")
        const val SUBMITTED = "submitted"
        const val MAX_EXTENSION = 4
        val MATERIAL_KINDS = mapOf(
            "resource" to MaterialKind.FILE,
            "folder" to MaterialKind.FOLDER,
            "url" to MaterialKind.LINK,
            "page" to MaterialKind.PAGE,
            "book" to MaterialKind.PAGE
        )
        val JSON = Json {
            ignoreUnknownKeys = true
            coerceInputValues = true
        }

        /** O Moodle manda "P&amp;D" no lugar de "P&D". */
        fun plainText(text: String): String = Parser.unescapeEntities(text, false).trim()
    }
}
