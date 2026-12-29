package io.github.fernandoscarabeli.uflamobile.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.core.DataStoreFactory
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.dataStoreFile
import io.github.fernandoscarabeli.uflamobile.data.local.CredentialStore
import io.github.fernandoscarabeli.uflamobile.data.local.Credentials
import io.github.fernandoscarabeli.uflamobile.data.local.EncryptedCredentials
import io.github.fernandoscarabeli.uflamobile.data.local.JsonSerializer
import io.github.fernandoscarabeli.uflamobile.data.local.KeystoreKey
import io.github.fernandoscarabeli.uflamobile.data.local.Snapshot
import io.github.fernandoscarabeli.uflamobile.data.local.StudentChanges
import io.github.fernandoscarabeli.uflamobile.data.moodle.MoodleClient
import io.github.fernandoscarabeli.uflamobile.data.sig.SigClient
import io.github.fernandoscarabeli.uflamobile.data.sig.SigSubject
import io.github.fernandoscarabeli.uflamobile.data.sig.SigTerm
import io.github.fernandoscarabeli.uflamobile.data.syllabus.PdfTextExtractor
import io.github.fernandoscarabeli.uflamobile.data.syllabus.SyllabusParser
import io.github.fernandoscarabeli.uflamobile.domain.Activity
import io.github.fernandoscarabeli.uflamobile.domain.ActivityList
import io.github.fernandoscarabeli.uflamobile.domain.ClassSession
import io.github.fernandoscarabeli.uflamobile.domain.CourseProgress
import io.github.fernandoscarabeli.uflamobile.domain.DatedMeal
import io.github.fernandoscarabeli.uflamobile.domain.DayMenu
import io.github.fernandoscarabeli.uflamobile.domain.Delivery
import io.github.fernandoscarabeli.uflamobile.domain.Material
import io.github.fernandoscarabeli.uflamobile.domain.News
import io.github.fernandoscarabeli.uflamobile.domain.Subject
import io.github.fernandoscarabeli.uflamobile.domain.Syllabus
import io.github.fernandoscarabeli.uflamobile.domain.buildActivities
import io.github.fernandoscarabeli.uflamobile.domain.findNews
import io.github.fernandoscarabeli.uflamobile.domain.releasedMeals
import io.github.fernandoscarabeli.uflamobile.domain.startOfWeek
import java.io.IOException
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.util.UUID
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.KSerializer
import kotlinx.serialization.builtins.MapSerializer
import kotlinx.serialization.builtins.nullable
import kotlinx.serialization.builtins.serializer

/** Tudo que as telas mostram do aluno que entrou. */
data class StudentData(
    val username: String,
    val subjects: List<Subject>,
    val classes: List<ClassSession>,
    val activities: ActivityList,
    val materials: List<Material>,
    /** Dias de falta marcados pelo aluno, por matrícula na turma. */
    val markedAbsences: Map<String, Set<LocalDate>>,
    val sigUpdatedAt: Instant?,
    val moodleUpdatedAt: Instant?,
    val progress: CourseProgress? = null,
    /** Dias do RU já consultados, também os sem cardápio. */
    val menus: List<DayMenu> = emptyList(),
    val restaurantCredits: Int? = null
)

/** Nulo é sucesso. Uma parte com erro não impede as outras de atualizar. O RU fica no SIG, mas falha à parte. */
data class RefreshResult(
    val sigError: SourceError?,
    val moodleError: SourceError?,
    val restaurantError: SourceError? = null
)

private const val DAYS_IN_WEEK = 7L

/** Semanas de cardápio que ficam guardadas. */
private const val KEPT_WEEKS = 8L

/** Junta o SIG, o Campus Virtual e o que o aluno mudou. Só pode existir um por processo. */
class StudentRepository(
    private val credentials: CredentialStore,
    private val snapshots: DataStore<Snapshot>,
    private val changes: DataStore<Map<String, StudentChanges>>,
    private val newSigClient: () -> SigClient,
    private val newMoodleClient: () -> MoodleClient,
    private val readSyllabus: suspend (ByteArray) -> Syllabus?,
    private val clock: Clock = Clock.systemDefaultZone(),
    /** Ler as páginas e juntar os dados é pesado demais pra thread que desenha a tela. */
    private val dispatcher: CoroutineDispatcher = Dispatchers.Default
) : StudentEditor {
    private val refreshLock = Mutex()

    /** Evita que uma atualização em andamento grave dados depois de o aluno sair. */
    private val sessionLock = Mutex()

    /** Nulo quando ninguém entrou. */
    val student: Flow<StudentData?> =
        combine(credentials.username, snapshots.data, changes.data) { username, saved, allChanges ->
            if (username == null) return@combine null
            val snapshot = saved.takeIf { it.username == username } ?: Snapshot(username)
            val own = allChanges[username] ?: StudentChanges()
            StudentData(
                username = username,
                subjects = snapshot.subjects,
                classes = snapshot.classes,
                activities = buildActivities(
                    snapshot.subjects,
                    snapshot.deliveries,
                    own.activities.values,
                    own.handedIn
                ),
                materials = snapshot.materials,
                markedAbsences = own.absences,
                sigUpdatedAt = snapshot.sigUpdatedAt,
                moodleUpdatedAt = snapshot.moodleUpdatedAt,
                progress = snapshot.progress,
                menus = snapshot.menus,
                restaurantCredits = snapshot.restaurantCredits
            )
        }.flowOn(dispatcher)

    /** Só as aulas, pra quem não precisa do resto. Nulo quando ninguém entrou. */
    val classes: Flow<List<ClassSession>?> = combine(credentials.username, snapshots.data) { username, saved ->
        if (username == null) null else saved.takeIf { it.username == username }?.classes.orEmpty()
    }.distinctUntilChanged()

    /** Usuário que precisa digitar a senha de novo, ou nulo. */
    val expiredUsername: Flow<String?> = combine(credentials.username, snapshots.data) { username, saved ->
        saved.username.takeIf { username == null && saved.isSessionExpired }
    }.distinctUntilChanged()

    /** Confere o login no SIG e guarda a senha só se ele aceitar. Nulo é sucesso. */
    suspend fun signIn(username: String, password: String): SourceError? {
        // O login é a parte do e-mail antes do "@", e muita gente digita o e-mail inteiro.
        val normalized = username.trim().substringBefore('@').lowercase()
        return errorOf {
            newSigClient().signIn(normalized, password)
            sessionLock.withLock {
                snapshots.updateData {
                    if (it.username == normalized) it.copy(isSessionExpired = false) else Snapshot(normalized)
                }
                credentials.save(Credentials(normalized, password))
            }
        }
    }

    /** Apaga senha e dados baixados. As faltas marcadas e as edições ficam, ligadas ao usuário. */
    suspend fun signOut() = sessionLock.withLock {
        credentials.clear()
        snapshots.updateData { Snapshot() }
        Unit
    }

    /**
     * Baixa tudo de novo. Se o SIG recusar a senha, o aluno sai: tentar de novo com ela poderia
     * bloquear a conta.
     */
    suspend fun refresh(): RefreshResult = refreshLock.withLock {
        coroutineScope {
            val menuError = async { refreshMenus(LocalDate.now(clock)) }
            var creditsError: SourceError? = null
            val result = download({ creditsError = refreshSig(it) }, ::refreshMoodle)
            result.copy(restaurantError = menuError.await() ?: creditsError)
        }
    }

    /** Baixa o cardápio da semana de [day]. Nulo é sucesso. Dia ilegível dá erro, mas os outros ficam salvos. */
    suspend fun refreshMenus(day: LocalDate): SourceError? {
        val username = credentials.username.first() ?: return null
        val today = LocalDate.now(clock)
        val complete = snapshots.data.first().completeMenuDays()
        // Dia que passou não muda mais. Amanhã entra porque, no domingo, já é da outra semana.
        val days = (0 until DAYS_IN_WEEK).map { day.startOfWeek().plusDays(it) }
            .plus(listOfNotNull(today.plusDays(1).takeIf { day == today }))
            .distinct()
            .filter { it >= today || it !in complete }
        return errorOf {
            val menus = newSigClient().fetchMenus(days)
            saveMenus(username, menus)
            if (menus.size < days.size) throw SourceException(SourceError.UNREADABLE, "Parte do cardápio não foi lida")
        }
    }

    /** Checagem leve do cardápio, pra rodar em segundo plano. Devolve as refeições que saíram. */
    suspend fun checkMenus(): List<DatedMeal> = refreshLock.withLock {
        val username = credentials.username.first() ?: return emptyList()
        val old = snapshots.data.first()
        val today = LocalDate.now(clock)
        val tomorrow = today.plusDays(1)
        // Dia com almoço e jantar não tem mais o que sair.
        val complete = old.completeMenuDays()
        val error = errorOf {
            val client = newSigClient()
            val next = client.fetchMenus(listOf(today, tomorrow) - complete)
            // O RU costuma lançar só o do dia. Se o de amanhã já saiu, pode ter saído a semana.
            val isTomorrowOut = tomorrow in complete || next.any { it.date == tomorrow && it.meals.isNotEmpty() }
            val later = if (isTomorrowOut) {
                client.fetchMenus((2 until DAYS_IN_WEEK).map(today::plusDays) - complete)
            } else {
                emptyList()
            }
            saveMenus(username, next + later)
        }
        if (error != null) return emptyList()
        releasedMeals(old.menus, snapshots.data.first().menus, LocalDateTime.now(clock))
    }

    private fun Snapshot.completeMenuDays(): Set<LocalDate> =
        menus.filter { it.lunch != null && it.dinner != null }.map { it.date }.toSet()

    private suspend fun saveMenus(username: String, menus: List<DayMenu>) = saveSnapshot(username) { snapshot ->
        val days = menus.map { it.date }.toSet()
        val oldest = LocalDate.now(clock).minusWeeks(KEPT_WEEKS)
        val kept = snapshot.menus.filter { it.date !in days && it.date >= oldest }
        snapshot.copy(menus = (kept + menus).sortedBy { it.date })
    }

    /**
     * Checagem leve, pra rodar em segundo plano: só notas e entregas, sem o que quase nunca muda. Devolve o
     * que mudou. Sem uma primeira atualização completa, não há com o que comparar.
     */
    suspend fun check(): List<News> = refreshLock.withLock {
        val old = student.first() ?: return emptyList()
        download(::checkSig, ::checkMoodle)
        val new = student.first()?.takeIf { it.username == old.username } ?: return emptyList()
        findNews(old.subjects, new.subjects, old.activities, new.activities, LocalDateTime.now(clock))
    }

    private suspend fun download(
        fromSig: suspend (Credentials) -> Unit,
        fromMoodle: suspend (Credentials) -> Unit
    ): RefreshResult {
        val login = sessionLock.withLock {
            withContext(dispatcher) { credentials.read() } ?: expireSession().let { null }
        }
            ?: return RefreshResult(SourceError.REJECTED, null)
        return coroutineScope {
            val sig = async { errorOf { fromSig(login) } }
            val moodle = async { errorOf { fromMoodle(login) } }
            val sigError = sig.await()
            val result = RefreshResult(sigError, moodle.await())
            if (sigError == SourceError.REJECTED) {
                sessionLock.withLock { if (credentials.username.first() == login.username) expireSession() }
            }
            result
        }
    }

    private suspend fun expireSession() {
        snapshots.updateData { it.copy(isSessionExpired = true) }
        credentials.clear()
    }

    override suspend fun setAbsence(enrollmentId: String, day: LocalDate, isAbsent: Boolean) =
        change { if (isAbsent) it.markAbsence(enrollmentId, day) else it.unmarkAbsence(enrollmentId, day) }

    override suspend fun createActivity(activity: Activity) {
        val own = activity.copy(id = "own:${UUID.randomUUID()}")
        change { it.editActivity(own.copy(due = null), own) }
    }

    override suspend fun editActivity(original: Activity, edited: Activity) = change {
        it.editActivity(original, edited)
    }

    override suspend fun deleteActivity(activity: Activity) = change { it.deleteActivity(activity) }

    override suspend fun restoreActivity(id: String) = change { it.restoreActivity(id) }

    override suspend fun setHandedIn(id: String, isHandedIn: Boolean) = change { it.setHandedIn(id, isHandedIn) }

    override suspend fun resolveChangedDue(activity: Activity, useNewDue: Boolean) =
        change { it.resolveChangedDue(activity, useNewDue) }

    private suspend fun change(transform: (StudentChanges) -> StudentChanges) {
        val username = credentials.username.first() ?: return
        changes.updateData { all -> all + (username to transform(all[username] ?: StudentChanges())) }
    }

    /** Devolve o erro só dos créditos do RU, que não atrapalha o resto. */
    private suspend fun refreshSig(login: Credentials): SourceError? {
        val client = newSigClient()
        client.signIn(login.username, login.password)
        val saved = snapshots.data.first()
        // As páginas do curso, como os planos, são lidas uma vez por dia.
        val isCourseRead = saved.courseReadOn == LocalDate.now(clock)
        val term = client.fetchTerm(if (isCourseRead) saved.subjects.map { it.enrollmentId }.toSet() else emptySet())
        // Grava antes de ler os planos, que demoram mais.
        saveSnapshot(login.username) { it.withTerm(term) }
        val creditsError = errorOf {
            val credits = client.fetchRestaurantCredits()
            saveSnapshot(login.username) { it.copy(restaurantCredits = credits) }
        }
        refreshSyllabi(login, client, term)
        if (term.hasUnreadablePart) throw SourceException(SourceError.UNREADABLE, "Parte do SIG não foi lida")
        return creditsError
    }

    private suspend fun checkSig(login: Credentials) {
        val saved = snapshots.data.first()
        if (saved.sigUpdatedAt == null) return
        val client = newSigClient()
        client.signIn(login.username, login.password)
        val closedIds = saved.subjects.filter { it.officialGrade != null }.map { it.enrollmentId }.toSet()
        val subjects = client.fetchSubjects(closedIds)
        // Vazio aqui é mais provável ser falha do SIG. Só a atualização completa apaga.
        if (subjects.isNotEmpty()) {
            saveSnapshot(login.username) {
                it.copy(subjects = it.merge(subjects, credits = null))
            }
        }
    }

    private fun Snapshot.withTerm(term: SigTerm) = copy(
        subjects = merge(term.subjects, term.course?.credits),
        classes = term.classes ?: classes,
        progress = term.course?.progress ?: progress,
        courseReadOn = if (term.course?.hasUnreadablePart == false) LocalDate.now(clock) else courseReadOn,
        sigUpdatedAt = clock.instant()
    )

    /** Parte nula fica como estava. */
    private fun Snapshot.merge(new: List<SigSubject>, credits: Map<String, Int>?): List<Subject> {
        val previous = subjects.associateBy { it.enrollmentId }
        return new.map { subject ->
            val old = previous[subject.enrollmentId]
            Subject(
                enrollmentId = subject.enrollmentId,
                code = subject.code,
                name = subject.name,
                classGroup = subject.classGroup,
                credits = if (credits == null) old?.credits else credits[subject.code],
                officialGrade = subject.officialGrade,
                assessments = subject.assessments ?: old?.assessments.orEmpty(),
                syllabus = old?.syllabus
            )
        }
    }

    /** Lê cada plano no máximo uma vez por dia. Plano que falhar fica como estava. */
    private suspend fun refreshSyllabi(login: Credentials, client: SigClient, term: SigTerm) {
        val today = LocalDate.now(clock)
        val readOn = snapshots.data.first().syllabusReadOn
        val syllabi = coroutineScope {
            term.subjects.filter { it.syllabusUrl != null && readOn[it.enrollmentId] != today }.map { subject ->
                async {
                    val syllabus = try {
                        readSyllabus(client.fetchSyllabus(subject.syllabusUrl!!))
                    } catch (_: IOException) {
                        null
                    }
                    subject.enrollmentId to syllabus
                }
            }.awaitAll()
        }.mapNotNull { (id, syllabus) -> syllabus?.let { id to it } }.toMap()
        if (syllabi.isEmpty()) return

        saveSnapshot(login.username) { snapshot ->
            snapshot.copy(
                subjects = snapshot.subjects.map { it.copy(syllabus = syllabi[it.enrollmentId] ?: it.syllabus) },
                syllabusReadOn = snapshot.syllabusReadOn + syllabi.mapValues { today }
            )
        }
    }

    private suspend fun refreshMoodle(login: Credentials) {
        val client = newMoodleClient()
        client.signIn(login.username, login.password)
        val now = clock.instant()
        val courses = client.fetchCourses()
        val saved = snapshots.data.first()
        val (deliveries, materials) = coroutineScope {
            val deliveries = async { client.fetchDeliveries(courses, now, saved.deliveries) }
            val materials = async { client.fetchMaterials(courses) }
            deliveries.await() to materials.await()
        }
        saveSnapshot(login.username) { snapshot ->
            val knownMaterials = snapshot.materials.associate { it.id to it.firstSeenOn }
            snapshot.copy(
                deliveries = snapshot.dated(deliveries),
                materials = materials.map { it.copy(firstSeenOn = snapshot.firstSeenOn(it.id, knownMaterials)) },
                moodleCourses = courses,
                moodleUpdatedAt = now
            )
        }
    }

    private suspend fun checkMoodle(login: Credentials) {
        val saved = snapshots.data.first()
        if (saved.moodleUpdatedAt == null) return
        val client = newMoodleClient()
        client.signIn(login.username, login.password)
        val courses = saved.moodleCourses.ifEmpty { client.fetchCourses() }
        val deliveries = client.fetchDeliveries(courses, clock.instant(), saved.deliveries, onlyChanges = true)
        saveSnapshot(login.username) { it.copy(deliveries = it.dated(deliveries), moodleCourses = courses) }
    }

    private fun Snapshot.dated(new: List<Delivery>): List<Delivery> {
        val known = deliveries.associate { it.id to it.firstSeenOn }
        return new.map { it.copy(firstSeenOn = firstSeenOn(it.id, known)) }
    }

    /** O que já estava lá na primeira vez não é novidade. */
    private fun Snapshot.firstSeenOn(id: Long, known: Map<Long, LocalDate?>): LocalDate? =
        if (moodleUpdatedAt == null || id in known) known[id] else LocalDate.now(clock)

    private suspend fun saveSnapshot(username: String, transform: (Snapshot) -> Snapshot) = sessionLock.withLock {
        if (credentials.username.first() == username) snapshots.updateData(transform)
    }

    private suspend fun errorOf(block: suspend () -> Unit): SourceError? = try {
        withContext(dispatcher) { block() }
        null
    } catch (e: SourceException) {
        e.error
    } catch (_: IOException) {
        SourceError.OFFLINE
    }

    companion object {
        fun create(context: Context): StudentRepository {
            val extractor by lazy { PdfTextExtractor(context) }
            return StudentRepository(
                credentials = CredentialStore(
                    context.jsonStore("credentials", EncryptedCredentials.serializer().nullable, null),
                    KeystoreKey
                ),
                snapshots = context.jsonStore("snapshot", Snapshot.serializer(), Snapshot()),
                changes = context.jsonStore(
                    "changes",
                    MapSerializer(String.serializer(), StudentChanges.serializer()),
                    emptyMap()
                ),
                newSigClient = { SigClient() },
                newMoodleClient = { MoodleClient() },
                readSyllabus = { pdf ->
                    withContext(Dispatchers.Default) { SyllabusParser.parse(extractor.extract(pdf)) }
                }
            )
        }

        /** Arquivo corrompido volta ao valor inicial, em vez de travar o app pra sempre. */
        private fun <T> Context.jsonStore(name: String, serializer: KSerializer<T>, default: T): DataStore<T> =
            DataStoreFactory.create(
                serializer = JsonSerializer(serializer, default),
                corruptionHandler = ReplaceFileCorruptionHandler { default },
                produceFile = { dataStoreFile("$name.json") }
            )
    }
}
