package io.github.fernandoscarabeli.uflamobile.data.sig

import io.github.fernandoscarabeli.uflamobile.data.FakeSite
import io.github.fernandoscarabeli.uflamobile.data.SourceError
import io.github.fernandoscarabeli.uflamobile.data.sourceErrorOf
import io.github.fernandoscarabeli.uflamobile.domain.Assessment
import io.github.fernandoscarabeli.uflamobile.domain.ClassSession
import io.github.fernandoscarabeli.uflamobile.domain.CourseProgress
import io.github.fernandoscarabeli.uflamobile.domain.Requirement
import io.github.fernandoscarabeli.uflamobile.domain.TermCra
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import kotlinx.coroutines.test.runTest
import mockwebserver3.MockResponse
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SigClientTest {
    private val site = FakeSite()
    private val client = SigClient(site.sigUrl)

    @After
    fun close() = site.close()

    private suspend fun fetchTerm(): SigTerm {
        client.signIn(FakeSite.USERNAME, FakeSite.PASSWORD)
        return client.fetchTerm()
    }

    @Test
    fun `signs in with the fields of the form`() = runTest {
        client.signIn(FakeSite.USERNAME, FakeSite.PASSWORD)

        assertEquals(
            mapOf(
                "login" to FakeSite.USERNAME,
                "senha" to FakeSite.PASSWORD,
                "token_csrf" to "token-do-login",
                "entrar" to "Entrar"
            ),
            site.requests.last().fields
        )
    }

    @Test
    fun `tells a wrong password from a site that is down`() = runTest {
        assertEquals(SourceError.REJECTED, sourceErrorOf { client.signIn(FakeSite.USERNAME, "errada") })

        site.overrides["GET index.php"] = MockResponse(code = 503)
        assertEquals(
            SourceError.UNAVAILABLE,
            sourceErrorOf { client.signIn(FakeSite.USERNAME, FakeSite.PASSWORD) }
        )
    }

    @Test
    fun `never sends the password to another address`() = runTest {
        site.overrides["GET index.php"] = MockResponse(
            body = """<form action="https://outro.exemplo/"><input name="login">""" +
                """<input type="password" name="senha"></form>"""
        )

        assertEquals(
            SourceError.UNREADABLE,
            sourceErrorOf { client.signIn(FakeSite.USERNAME, FakeSite.PASSWORD) }
        )
        assertEquals(1, site.requests.size)
    }

    @Test
    fun `reads the subjects of the current term`() = runTest {
        val term = fetchTerm()

        assertEquals(
            "2",
            site.requests.single {
                it.target == "POST disciplinas_cursadas.php"
            }.fields["cod_periodo_letivo"]
        )
        assertFalse(term.hasUnreadablePart)
        assertEquals(mapOf("ABC123" to 4), term.credits)
        val (calculus, writing) = term.subjects
        assertEquals("111", calculus.enrollmentId)
        assertEquals("ABC123", calculus.code)
        assertEquals("Cálculo - Parte Fictícia", calculus.name)
        assertEquals("10A", calculus.classGroup)
        assertNull(calculus.officialGrade)
        assertTrue(calculus.syllabusUrl!!.endsWith("cod_plano_aula=901"))
        assertEquals(
            listOf(
                Assessment("Prova 1", 40.0, 82.5, 2, LocalDate.of(2030, 3, 12), LocalDate.of(2030, 3, 20)),
                Assessment("Trabalho: maquete", 12.5, 0.0, 4, null, LocalDate.of(2030, 3, 21)),
                Assessment("Prova 2", 47.5, null, 0, LocalDate.of(2030, 4, 2))
            ),
            calculus.assessments
        )
        assertEquals(62.5, writing.officialGrade!!, 0.0)
        assertEquals(emptyList<Assessment>(), writing.assessments)
        assertNull(writing.syllabusUrl)
    }

    @Test
    fun `reads each class once`() = runTest {
        assertEquals(
            listOf(
                ClassSession(
                    "ABC123",
                    "Cálculo / Parte Fictícia",
                    "10A",
                    DayOfWeek.MONDAY,
                    LocalTime.of(19, 0),
                    LocalTime.of(20, 40),
                    "PV1-02",
                    "Sala 02 do Pavilhão 1"
                ),
                ClassSession(
                    "XYZ789",
                    "Redação Inventada",
                    "14A",
                    DayOfWeek.SATURDAY,
                    LocalTime.of(7, 0),
                    LocalTime.of(7, 50),
                    "ANP-001",
                    "Atividades Não Presenciais 001"
                )
            ),
            fetchTerm().classes
        )
    }

    @Test
    fun `reads the progress in the course`() = runTest {
        assertEquals(
            CourseProgress(
                studentName = "ANA DE EXEMPLO",
                enrollmentNumber = "203010001",
                course = "Curso Fictício",
                period = "3º",
                percentDone = 40.25,
                mandatory = Requirement("", 800, 200, 2000),
                electives = Requirement("", 150, 100, 300),
                electiveGroups = listOf(Requirement("Exatas", 150, 0, 100), Requirement("Humanas", 0, 100, 200)),
                complementary = Requirement("", 2, 0, 7),
                cra = 78.05,
                craByTerm = listOf(TermCra("2029/1", 70.1), TermCra("2029/2", 86.0)),
                expectedEnd = "2032/2"
            ),
            fetchTerm().progress
        )
    }

    @Test
    fun `an unreadable progress page does not lose the subjects`() = runTest {
        site.overrides["GET progresso_curso.php"] = MockResponse(body = "<p>Em manutenção</p>")

        val term = fetchTerm()

        assertNull(term.progress)
        assertTrue(term.hasUnreadablePart)
        assertEquals(2, term.subjects.size)
    }

    @Test
    fun `a term without subjects is empty, not an error`() = runTest {
        site.overrides["POST disciplinas_cursadas.php"] = site.page("filtro")

        assertEquals(emptyList<SigSubject>(), fetchTerm().subjects)
    }

    @Test
    fun `an empty term falls back to the previous one`() = runTest {
        site.emptyTerms += "2"

        assertEquals(listOf("111", "222"), fetchTerm().subjects.map { it.enrollmentId })
        val searches = site.requests.filter { it.target == "POST disciplinas_cursadas.php" }.map { it.fields }
        assertEquals(listOf("2", "1"), searches.map { it["cod_periodo_letivo"] })
        assertEquals("token-novo", searches.last()["token_csrf"])
    }

    @Test
    fun `one unreadable page does not lose the others`() = runTest {
        site.overrides["GET horario.php"] = MockResponse(body = "<p>Em manutenção</p>")
        site.overrides["GET notas_atividades.php cod_matricula_oferta_disciplina=222"] = MockResponse(body = "<p>?</p>")

        val term = fetchTerm()

        assertTrue(term.hasUnreadablePart)
        assertNull(term.classes)
        assertEquals(listOf(3, null), term.subjects.map { it.assessments?.size })
    }

    @Test
    fun `notices when the session expires`() = runTest {
        site.overrides["GET horario.php"] = site.page("login")

        assertEquals(SourceError.SESSION_EXPIRED, sourceErrorOf { fetchTerm() })
    }
}
