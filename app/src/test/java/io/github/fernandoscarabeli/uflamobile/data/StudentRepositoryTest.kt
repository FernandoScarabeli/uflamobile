package io.github.fernandoscarabeli.uflamobile.data

import androidx.datastore.core.DataStore
import androidx.datastore.core.DataStoreFactory
import io.github.fernandoscarabeli.uflamobile.data.local.CredentialStore
import io.github.fernandoscarabeli.uflamobile.data.local.Credentials
import io.github.fernandoscarabeli.uflamobile.data.local.EncryptedCredentials
import io.github.fernandoscarabeli.uflamobile.data.local.JsonSerializer
import io.github.fernandoscarabeli.uflamobile.data.local.MemoryKey
import io.github.fernandoscarabeli.uflamobile.data.local.Snapshot
import io.github.fernandoscarabeli.uflamobile.data.local.StudentChanges
import io.github.fernandoscarabeli.uflamobile.data.moodle.MoodleClient
import io.github.fernandoscarabeli.uflamobile.data.sig.SigClient
import io.github.fernandoscarabeli.uflamobile.domain.ClassSession
import io.github.fernandoscarabeli.uflamobile.domain.DatedMeal
import io.github.fernandoscarabeli.uflamobile.domain.DueDate
import io.github.fernandoscarabeli.uflamobile.domain.MealKind
import io.github.fernandoscarabeli.uflamobile.domain.News
import io.github.fernandoscarabeli.uflamobile.domain.Syllabus
import io.github.fernandoscarabeli.uflamobile.domain.SyllabusAssessment
import java.time.Clock
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.KSerializer
import kotlinx.serialization.builtins.MapSerializer
import kotlinx.serialization.builtins.nullable
import kotlinx.serialization.builtins.serializer
import mockwebserver3.MockResponse
import okio.Buffer
import org.jsoup.Jsoup
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class StudentRepositoryTest {
    @get:Rule
    val folder = TemporaryFolder()

    private val site = FakeSite()
    private var now = Instant.parse("2030-03-08T12:00:00Z")
    private var examDate = LocalDate.of(2030, 3, 12)
    private lateinit var credentials: CredentialStore

    private val clock = object : Clock() {
        override fun getZone(): ZoneId = ZoneId.of("America/Sao_Paulo")

        override fun withZone(zone: ZoneId) = this

        override fun instant() = now
    }

    @After
    fun close() = site.close()

    private fun <T> TestScope.store(name: String, serializer: KSerializer<T>, default: T): DataStore<T> =
        DataStoreFactory.create(JsonSerializer(serializer, default), scope = backgroundScope) {
            folder.root.resolve("$name.json")
        }

    private fun TestScope.newRepository(): StudentRepository {
        credentials = CredentialStore(store("login", EncryptedCredentials.serializer().nullable, null), MemoryKey())
        return StudentRepository(
            credentials = credentials,
            snapshots = store("snapshot", Snapshot.serializer(), Snapshot()),
            changes = store("changes", MapSerializer(String.serializer(), StudentChanges.serializer()), emptyMap()),
            newSigClient = { SigClient(site.sigUrl) },
            newMoodleClient = { MoodleClient(site.moodleUrl) },
            readSyllabus = { pdf ->
                assertEquals(FakeSite.SYLLABUS, pdf.decodeToString())
                Syllabus(listOf(SyllabusAssessment("Prova 2", 47.5, examDate, emptyList())), emptyList())
            },
            clock = clock
        )
    }

    private suspend fun StudentRepository.enter(username: String = FakeSite.USERNAME) =
        signIn(username, FakeSite.PASSWORD)

    private suspend fun StudentRepository.current() = student.first()!!

    private suspend fun StudentRepository.exam() = current().activities.active.single { it.title == "Prova 2" }

    @Test
    fun `signs in with the whole email and downloads everything`() = runTest {
        val repository = newRepository()
        assertNull(repository.student.first())

        assertNull(repository.enter(" ${FakeSite.USERNAME.uppercase()}@estudante.ufla.br "))
        assertEquals(RefreshResult(null, null), repository.refresh())

        val student = repository.current()
        assertEquals(FakeSite.USERNAME, student.username)
        assertEquals(listOf(4, null), student.subjects.map { it.credits })
        assertEquals(2, student.classes.size)
        assertEquals("Curso Fictício", student.progress?.course)
        assertEquals(4, student.materials.size)
        val pending = student.activities.active.filter { !it.isGraded }
        assertEquals(listOf("Lista 1", "Pesquisa", "Prova 2"), pending.map { it.title }.sorted())
        assertEquals(now, student.sigUpdatedAt)
        assertEquals(now, student.moodleUpdatedAt)
    }

    @Test
    fun `does not save a refused password`() = runTest {
        val repository = newRepository()

        assertEquals(SourceError.REJECTED, repository.signIn(FakeSite.USERNAME, "errada"))
        assertNull(repository.student.first())
        assertNull(credentials.read())
    }

    @Test
    fun `one site down does not stop the other and keeps its old data`() = runTest {
        val repository = newRepository()
        repository.enter()
        repository.refresh()
        val before = repository.current()
        now += Duration.ofHours(1)

        site.overrides["POST token.php"] = MockResponse(code = 503)
        assertEquals(RefreshResult(null, SourceError.UNAVAILABLE), repository.refresh())
        val withoutMoodle = repository.current()
        site.overrides.clear()
        site.overrides["GET index.php"] = MockResponse(code = 503)
        assertEquals(RefreshResult(SourceError.UNAVAILABLE, null), repository.refresh())
        val withoutSig = repository.current()

        assertEquals(before.materials, withoutMoodle.materials)
        assertEquals(before.moodleUpdatedAt, withoutMoodle.moodleUpdatedAt)
        assertEquals(now, withoutMoodle.sigUpdatedAt)
        assertEquals(before.subjects, withoutSig.subjects)
        assertEquals(now, withoutSig.moodleUpdatedAt)
    }

    @Test
    fun `keeps the old part when a SIG page is unreadable`() = runTest {
        val repository = newRepository()
        repository.enter()
        repository.refresh()
        val before = repository.current()

        val broken = MockResponse(body = "<p>Em manutenção</p>")
        site.overrides["GET horario.php"] = broken
        site.overrides["GET dados_matriz_curricular.php"] = broken
        site.overrides["GET notas_atividades.php cod_matricula_oferta_disciplina=111"] = broken

        assertEquals(RefreshResult(SourceError.UNREADABLE, null), repository.refresh())
        assertEquals(before.classes, repository.current().classes)
        assertEquals(before.subjects, repository.current().subjects)
    }

    @Test
    fun `only a SIG refusal sends the student back to the login`() = runTest {
        val repository = newRepository()
        repository.enter()

        site.overrides["POST token.php"] = site.json("""{"errorcode":"invalidlogin"}""")
        assertEquals(RefreshResult(null, SourceError.REJECTED), repository.refresh())
        assertNotNull(repository.student.first())

        site.overrides["POST index.php"] = site.page("login")
        assertNull(repository.expiredUsername.first())
        assertEquals(SourceError.REJECTED, repository.refresh().sigError)
        assertNull(repository.student.first())
        assertNull(credentials.read())
        assertEquals(FakeSite.USERNAME, repository.expiredUsername.first())

        site.overrides.clear()
        repository.enter()
        assertNull(repository.expiredUsername.first())
    }

    @Test
    fun `signing out erases downloads but keeps the student's changes for that user`() = runTest {
        val repository = newRepository()
        val day = LocalDate.of(2030, 3, 5)
        repository.enter()
        repository.refresh()
        repository.setAbsence("111", day, isAbsent = true)
        repository.deleteActivity(repository.exam())

        repository.signOut()
        assertNull(repository.student.first())
        assertNull(repository.expiredUsername.first())
        assertNull(credentials.read())
        val snapshotFile = folder.root.resolve("snapshot.json").readText()
        assertTrue(snapshotFile, "ABC123" !in snapshotFile && FakeSite.USERNAME !in snapshotFile)

        // Outro aluno no mesmo aparelho não vê nada disso.
        credentials.save(Credentials("outra.pessoa", FakeSite.PASSWORD))
        assertEquals(emptyMap<String, Set<LocalDate>>(), repository.current().markedAbsences)

        repository.enter()
        repository.refresh()
        assertEquals(mapOf("111" to setOf(day)), repository.current().markedAbsences)
        assertEquals(listOf("Prova 2"), repository.current().activities.deleted.map { it.title })
    }

    @Test
    fun `an edit survives the update and the new date is offered the next day`() = runTest {
        val repository = newRepository()
        repository.enter()
        repository.refresh()
        val exam = repository.exam()
        val chosen = DueDate(LocalDate.of(2030, 3, 15))
        repository.editActivity(exam, exam.copy(due = chosen))

        examDate = LocalDate.of(2030, 3, 19)
        repository.refresh()
        assertNull("O plano só é lido uma vez por dia", repository.exam().changedDue)

        now += Duration.ofDays(1)
        repository.refresh()
        assertEquals(chosen, repository.exam().due)
        assertEquals(DueDate(examDate), repository.exam().changedDue)

        repository.resolveChangedDue(repository.exam(), useNewDue = true)
        assertEquals(DueDate(examDate), repository.exam().due)
        assertNull(repository.exam().changedDue)
    }

    @Test
    fun `creates an own activity`() = runTest {
        val repository = newRepository()
        repository.enter()
        repository.refresh()
        val exam = repository.exam()

        repository.createActivity(exam.copy(title = "Estudar"))

        val own = repository.current().activities.active.single { it.title == "Estudar" }
        assertTrue(own.id.startsWith("own:"))
        assertEquals(exam.due, own.due)
        assertNull(own.changedDue)
    }

    @Test
    fun `only materials that appear later are new`() = runTest {
        val repository = newRepository()
        val contents = "POST server.php core_course_get_contents"
        repository.enter()
        site.overrides[contents] = site.json("[]")
        repository.refresh()

        site.overrides.clear()
        repository.refresh()
        assertEquals(setOf(LocalDate.of(2030, 3, 8)), repository.materialDays())

        now += Duration.ofDays(1)
        repository.refresh()
        assertEquals(setOf(LocalDate.of(2030, 3, 8)), repository.materialDays())
    }

    @Test
    fun `the menu and the credits come with the update and fail on their own`() = runTest {
        val repository = newRepository()
        val friday = LocalDate.of(2030, 3, 8)
        site.menus[friday] = "cardapio"
        repository.enter()

        assertEquals(RefreshResult(null, null, null), repository.refresh())
        val before = repository.current()
        assertEquals(12, before.restaurantCredits)
        assertEquals((4..10).map { LocalDate.of(2030, 3, it) }, before.menus.map { it.date })
        assertEquals(listOf(friday), before.menus.filter { it.meals.isNotEmpty() }.map { it.date })

        site.overrides["POST consultar_cardapios.php"] = MockResponse(code = 503)
        site.overrides["GET utilizador_ru.php"] = MockResponse(code = 503)
        assertEquals(RefreshResult(null, null, SourceError.UNAVAILABLE), repository.refresh())
        assertEquals(before.menus, repository.current().menus)
        assertEquals(12, repository.current().restaurantCredits)
    }

    @Test
    fun `an unreadable day keeps what it had and does not lose the week`() = runTest {
        val repository = newRepository()
        val friday = LocalDate.of(2030, 3, 8)
        val saturday = friday.plusDays(1)
        site.menus[friday] = "cardapio_almoco"
        repository.enter()
        repository.refresh()
        val before = repository.current().menus.single { it.date == friday }

        site.menus += mapOf(friday to "cardapio_sem_pratos", saturday to "cardapio")
        assertEquals(SourceError.UNREADABLE, repository.refreshMenus(friday))

        val menus = repository.current().menus.associateBy { it.date }
        assertEquals(before, menus[friday])
        assertEquals(2, menus.getValue(saturday).meals.size)
    }

    @Test
    fun `the menu check skips an unreadable day`() = runTest {
        val repository = newRepository()
        val friday = LocalDate.of(2030, 3, 8)
        repository.enter()
        repository.refresh()

        site.menus += mapOf(friday to "cardapio_sem_pratos", friday.plusDays(1) to "cardapio_almoco")
        assertEquals(listOf(9), repository.checkMenus().map { it.date.dayOfMonth })
    }

    @Test
    fun `the menu check tells each meal once and asks little`() = runTest {
        val repository = newRepository()
        val friday = LocalDate.of(2030, 3, 8)
        repository.enter()
        assertEquals(emptyList<DatedMeal>(), repository.checkMenus())

        site.menus[friday] = "cardapio_almoco"
        site.requests.clear()
        assertEquals(listOf(MealKind.LUNCH), repository.checkMenus().map { it.kind })
        assertEquals(List(2) { "POST consultar_cardapios.php" }, site.requests.map { it.target })

        site.menus[friday] = "cardapio"
        assertEquals(listOf(MealKind.DINNER), repository.checkMenus().map { it.kind })
        assertEquals(emptyList<DatedMeal>(), repository.checkMenus())

        site.menus += mapOf(friday.plusDays(1) to "cardapio_almoco", friday.plusDays(3) to "cardapio")
        assertEquals(listOf(9, 11, 11), repository.checkMenus().map { it.date.dayOfMonth })
    }

    @Test
    fun `the menu check does not ask again for a complete day`() = runTest {
        val repository = newRepository()
        val friday = LocalDate.of(2030, 3, 8)
        site.menus[friday] = "cardapio"
        repository.enter()
        repository.checkMenus()
        site.requests.clear()

        repository.checkMenus()

        assertEquals(listOf("9"), site.requests.map { it.fields["data_dia"] })
    }

    @Test
    fun `reads the pages of the course once a day, or when a new subject shows up`() = runTest {
        val repository = newRepository()
        fun courseRequests() = site.requests.count { request ->
            listOf("matriz", "progresso", "dados_aluno").any { it in request.target }
        }
        repository.enter()
        val list = site.page("disciplinas")
        site.overrides["POST disciplinas_cursadas.php"] = list.withoutSubject("222")
        repository.refresh()
        val before = repository.current()
        assertEquals(1, before.subjects.size)
        assertEquals(3, courseRequests())

        assertEquals(RefreshResult(null, null), repository.refresh())
        assertEquals(3, courseRequests())
        assertEquals(before.progress, repository.current().progress)
        assertEquals(listOf(4), repository.current().subjects.map { it.credits })

        site.overrides.clear()
        repository.refresh()
        assertEquals(2, repository.current().subjects.size)
        assertEquals(6, courseRequests())

        now += Duration.ofDays(1)
        repository.refresh()
        assertEquals(9, courseRequests())
    }

    @Test
    fun `a course page that failed is read again on the next update`() = runTest {
        val repository = newRepository()
        repository.enter()
        site.overrides["GET progresso_curso.php"] = MockResponse(body = "<p>Em manutenção</p>")
        assertEquals(RefreshResult(SourceError.UNREADABLE, null), repository.refresh())

        site.overrides.clear()
        assertEquals(RefreshResult(null, null), repository.refresh())
        assertNotNull(repository.current().progress)
    }

    @Test
    fun `the classes follow who is signed in`() = runTest {
        val repository = newRepository()
        assertNull(repository.classes.first())

        repository.enter()
        assertEquals(emptyList<ClassSession>(), repository.classes.first())
        repository.refresh()
        assertEquals(repository.current().classes, repository.classes.first())

        repository.signOut()
        assertNull(repository.classes.first())
    }

    private suspend fun StudentRepository.materialDays() = current().materials.map { it.firstSeenOn }.toSet()

    @Test
    fun `only deliveries that appear later are new`() = runTest {
        val repository = newRepository()
        val assignments = "POST server.php mod_assign_get_assignments"
        val events = "POST server.php core_calendar_get_action_events_by_timesort"
        repository.enter()
        site.overrides[assignments] = site.json("""{"courses":[]}""")
        site.overrides[events] = site.json("""{"events":[]}""")
        repository.refresh()

        site.overrides -= assignments
        repository.refresh()

        val delivery = repository.current().activities.active.single { it.title == "Lista 1" }
        assertEquals(LocalDate.of(2030, 3, 8), delivery.firstSeenOn)
    }

    @Test
    fun `the background check finds a new grade with few requests`() = runTest {
        val repository = newRepository()
        repository.enter()
        site.overrides[GRADES] = site.page("notas_111").withoutFirstGrade()
        repository.refresh()
        val before = repository.current()
        site.overrides.clear()
        site.requests.clear()

        val found = repository.check()

        assertEquals(listOf("Prova 1"), found.map { (it as News.Grade).assessment.name })
        assertEquals(emptyList<News>(), repository.check())
        val targets = site.requests.map { it.target }
        val skipped = listOf("horario", "matriz", "progresso", "dados_aluno", "plano_aula", "get_contents", "site_info")
        assertTrue(targets.toString(), targets.none { target -> skipped.any { it in target } })
        val after = repository.current()
        assertEquals(before.classes, after.classes)
        assertEquals(before.materials, after.materials)
        assertEquals(
            before.subjects.map {
                it.credits to it.syllabus
            },
            after.subjects.map { it.credits to it.syllabus }
        )
    }

    @Test
    fun `the background check finds a new delivery and a new due date`() = runTest {
        val repository = newRepository()
        repository.enter()
        site.overrides[ASSIGNMENTS] = site.json("""{"courses":[]}""")
        site.overrides[EVENTS] = site.json("""{"events":[]}""")
        repository.refresh()

        site.overrides -= ASSIGNMENTS
        val delivery = (repository.check().single() as News.NewDelivery).activity
        assertEquals("Lista 1", delivery.title)
        assertEquals(emptyList<News>(), repository.check())

        site.overrides[ASSIGNMENTS] = site.json(
            """{"courses":[{"id":10,"assignments":[{"id":7,"cmid":77,"name":"Lista 1","duedate":1899601140}]}]}"""
        )
        val changed = repository.check().single() as News.ChangedDue
        assertEquals(delivery.due!!.date.plusDays(1), changed.due.date)
    }

    @Test
    fun `the background check does nothing before the first update or without the student`() = runTest {
        val repository = newRepository()
        assertEquals(emptyList<News>(), repository.check())
        repository.enter()
        site.requests.clear()

        assertEquals(emptyList<News>(), repository.check())

        assertEquals(0, site.requests.size)
    }

    @Test
    fun `a refused password in the background is not tried again`() = runTest {
        val repository = newRepository()
        repository.enter()
        repository.refresh()
        site.overrides["POST index.php"] = site.page("login")

        assertEquals(emptyList<News>(), repository.check())
        site.requests.clear()
        assertEquals(emptyList<News>(), repository.check())

        assertNull(credentials.read())
        assertEquals(0, site.requests.size)
    }

    private fun MockResponse.withoutSubject(enrollmentId: String): MockResponse {
        val page = Jsoup.parse(Buffer().also { body!!.writeTo(it) }.readUtf8())
        page.select("#tabela_disciplinas_cursadas tr:has(a[href*=disciplina=$enrollmentId])").remove()
        return MockResponse(body = page.outerHtml())
    }

    private fun MockResponse.withoutFirstGrade() = MockResponse(
        body = Buffer().also { body!!.writeTo(it) }.readUtf8()
            .replace("<td>82,5</td>", "<td class=\"nao_preenchido\"><img alt=\"Aguarde\"></td>")
    )

    private companion object {
        const val GRADES = "GET notas_atividades.php cod_matricula_oferta_disciplina=111"
        const val ASSIGNMENTS = "POST server.php mod_assign_get_assignments"
        const val EVENTS = "POST server.php core_calendar_get_action_events_by_timesort"
    }
}
