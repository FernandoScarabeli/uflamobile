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
import io.github.fernandoscarabeli.uflamobile.data.sig.SigTerm
import io.github.fernandoscarabeli.uflamobile.data.syllabus.PdfTextExtractor
import io.github.fernandoscarabeli.uflamobile.data.syllabus.SyllabusParser
import io.github.fernandoscarabeli.uflamobile.domain.Activity
import io.github.fernandoscarabeli.uflamobile.domain.ActivityList
import io.github.fernandoscarabeli.uflamobile.domain.ClassSession
import io.github.fernandoscarabeli.uflamobile.domain.CourseProgress
import io.github.fernandoscarabeli.uflamobile.domain.Material
import io.github.fernandoscarabeli.uflamobile.domain.Subject
import io.github.fernandoscarabeli.uflamobile.domain.Syllabus
import io.github.fernandoscarabeli.uflamobile.domain.buildActivities
import java.io.IOException
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.util.UUID
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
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
    val progress: CourseProgress? = null
)

/** Nulo é sucesso. Um site com erro não impede o outro de atualizar. */
data class RefreshResult(val sigError: SourceError?, val moodleError: SourceError?)

/** Junta o SIG, o Campus Virtual e o que o aluno mudou. Só pode existir um por processo. */
class StudentRepository(
    private val credentials: CredentialStore,
    private val snapshots: DataStore<Snapshot>,
    private val changes: DataStore<Map<String, StudentChanges>>,
    private val newSigClient: () -> SigClient,
    private val newMoodleClient: () -> MoodleClient,
    private val readSyllabus: suspend (ByteArray) -> Syllabus?,
    private val clock: Clock = Clock.systemDefaultZone()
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
                progress = snapshot.progress
            )
        }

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
        val login = sessionLock.withLock { credentials.read() ?: expireSession().let { null } }
            ?: return RefreshResult(SourceError.REJECTED, null)
        coroutineScope {
            val sig = async { errorOf { refreshSig(login) } }
            val moodle = async { errorOf { refreshMoodle(login) } }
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

    private suspend fun refreshSig(login: Credentials) {
        val client = newSigClient()
        client.signIn(login.username, login.password)
        val term = client.fetchTerm()
        // Grava antes de ler os planos, que demoram mais.
        saveSnapshot(login) { it.withTerm(term) }
        refreshSyllabi(login, client, term)
        if (term.hasUnreadablePart) throw SourceException(SourceError.UNREADABLE, "Parte do SIG não foi lida")
    }

    private fun Snapshot.withTerm(term: SigTerm): Snapshot {
        val previous = subjects.associateBy { it.enrollmentId }
        return copy(
            subjects = term.subjects.map { subject ->
                val old = previous[subject.enrollmentId]
                Subject(
                    enrollmentId = subject.enrollmentId,
                    code = subject.code,
                    name = subject.name,
                    classGroup = subject.classGroup,
                    credits = if (term.credits == null) old?.credits else term.credits[subject.code],
                    officialGrade = subject.officialGrade,
                    assessments = subject.assessments ?: old?.assessments.orEmpty(),
                    syllabus = old?.syllabus
                )
            },
            classes = term.classes ?: classes,
            progress = term.progress ?: progress,
            sigUpdatedAt = clock.instant()
        )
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

        saveSnapshot(login) { snapshot ->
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
        val today = LocalDate.now(clock)
        saveSnapshot(login) { snapshot ->
            val isFirstTime = snapshot.moodleUpdatedAt == null
            val knownDeliveries = snapshot.deliveries.associate { it.id to it.firstSeenOn }
            val knownMaterials = snapshot.materials.associate { it.id to it.firstSeenOn }

            fun firstSeenOn(id: Long, known: Map<Long, LocalDate?>) = if (isFirstTime ||
                id in known
            ) {
                known[id]
            } else {
                today
            }
            snapshot.copy(
                deliveries = deliveries.map { it.copy(firstSeenOn = firstSeenOn(it.id, knownDeliveries)) },
                materials = materials.map { it.copy(firstSeenOn = firstSeenOn(it.id, knownMaterials)) },
                moodleUpdatedAt = now
            )
        }
    }

    private suspend fun saveSnapshot(login: Credentials, transform: (Snapshot) -> Snapshot) = sessionLock.withLock {
        if (credentials.username.first() == login.username) snapshots.updateData(transform)
    }

    private suspend fun errorOf(block: suspend () -> Unit): SourceError? = try {
        block()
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
