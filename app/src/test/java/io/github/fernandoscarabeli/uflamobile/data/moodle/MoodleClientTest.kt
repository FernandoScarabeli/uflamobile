package io.github.fernandoscarabeli.uflamobile.data.moodle

import io.github.fernandoscarabeli.uflamobile.data.FakeSite
import io.github.fernandoscarabeli.uflamobile.data.SourceError
import io.github.fernandoscarabeli.uflamobile.data.sourceErrorOf
import io.github.fernandoscarabeli.uflamobile.domain.Delivery
import io.github.fernandoscarabeli.uflamobile.domain.DueDate
import io.github.fernandoscarabeli.uflamobile.domain.Material
import io.github.fernandoscarabeli.uflamobile.domain.MaterialKind
import io.github.fernandoscarabeli.uflamobile.domain.Submission
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Test

class MoodleClientTest {
    private val site = FakeSite()
    private val client = MoodleClient(site.moodleUrl)
    private val now = Instant.parse("2030-03-08T12:00:00Z")

    @After
    fun close() = site.close()

    private suspend fun signIn() = client.signIn(FakeSite.USERNAME, FakeSite.PASSWORD)

    @Test
    fun `tells a wrong password from other refusals`() = runTest {
        assertEquals(SourceError.REJECTED, sourceErrorOf { client.signIn(FakeSite.USERNAME, "errada") })

        site.overrides["POST token.php"] = site.json("""{"error":"Manutenção","errorcode":"sitemaintenance"}""")
        assertEquals(SourceError.UNAVAILABLE, sourceErrorOf { signIn() })

        site.overrides["POST token.php"] = site.json("<html>Manutenção</html>")
        assertEquals(SourceError.UNREADABLE, sourceErrorOf { signIn() })
    }

    private val courses = listOf(MoodleCourse(10, "ABC123"))
    private val statusCall = "POST server.php mod_assign_get_submission_status"

    private suspend fun fetchDeliveries(known: List<Delivery> = emptyList(), at: Instant = now) =
        client.fetchDeliveries(courses, at, known)

    private suspend fun assignment(known: List<Delivery> = emptyList(), at: Instant = now) =
        fetchDeliveries(known, at).first { it.id == 77L }

    private fun status(attempt: String) = site.json("""{"lastattempt": {$attempt}, "warnings": []}""")

    @Test
    fun `finds the courses of the current term`() = runTest {
        signIn()

        assertEquals(courses, client.fetchCourses())
    }

    @Test
    fun `reads each delivery once, in campus time`() = runTest {
        signIn()

        assertEquals(
            listOf(
                Delivery(
                    77,
                    "Lista 1",
                    "ABC123",
                    DueDate(LocalDate.of(2030, 3, 11), LocalTime.of(23, 59)),
                    "${site.moodleUrl}mod/assign/view.php?id=77",
                    Submission.NOT_SENT
                ),
                Delivery(88, "Pesquisa", null, DueDate(LocalDate.of(2030, 3, 12), LocalTime.MIDNIGHT), null)
            ),
            fetchDeliveries()
        )
        assertEquals("10", site.requests.single { it.target.endsWith("get_assignments") }.fields["courseids[0]"])
    }

    @Test
    fun `does not ask for the assignments of every term when there is no course`() = runTest {
        signIn()

        client.fetchDeliveries(emptyList(), now, emptyList())

        assertEquals(emptyList<String>(), site.requests.map { it.target }.filter { "mod_assign" in it })
    }

    @Test
    fun `tells what was sent, alone or in a group, and what was graded`() = runTest {
        signIn()
        val answers = mapOf(
            """"submission": {"status": "submitted"}, "submissionsenabled": true""" to Submission.SENT,
            """"teamsubmission": {"status": "submitted"}, "submissionsenabled": true""" to Submission.SENT,
            """"submission": {"status": "new"}, "submissionsenabled": true, "graded": true""" to Submission.GRADED,
            """"submission": {"status": "new"}, "submissionsenabled": true""" to Submission.NOT_SENT,
            """"submissionsenabled": false""" to null
        )

        answers.forEach { (attempt, expected) ->
            site.overrides[statusCall] = status(attempt)
            assertEquals(attempt, expected, assignment().submission)
        }
    }

    @Test
    fun `uses the extended deadline`() = runTest {
        signIn()
        site.overrides[statusCall] = status(""""submissionsenabled": true, "extensionduedate": 1899601140""")

        assertEquals(LocalDate.of(2030, 3, 12), assignment().due.date)
    }

    @Test
    fun `an assignment that cannot be read keeps the last known state`() = runTest {
        signIn()
        val known = assignment().copy(submission = Submission.SENT)
        site.overrides[statusCall] = site.json("""{"exception":"x","errorcode":"accessexception"}""")

        assertEquals(null, assignment().submission)
        assertEquals(Submission.SENT, assignment(listOf(known)).submission)

        site.overrides[statusCall] = site.json("""{"exception":"x","errorcode":"invalidtoken"}""")
        assertEquals(SourceError.SESSION_EXPIRED, sourceErrorOf { fetchDeliveries() })
    }

    @Test
    fun `does not ask again about a closed assignment that was sent`() = runTest {
        signIn()
        val sent = assignment().copy(submission = Submission.SENT)
        val afterDue = Instant.parse("2030-03-20T12:00:00Z")
        fun asked() = site.requests.count { it.target == statusCall }

        val before = asked()
        assertEquals(Submission.SENT, assignment(listOf(sent), afterDue).submission)
        assertEquals(before, asked())

        assignment(listOf(sent.copy(submission = Submission.NOT_SENT)), afterDue)
        assertEquals(before + 1, asked())
    }

    @Test
    fun `reads the visible materials with their type and size`() = runTest {
        signIn()
        fun page(type: String, id: Int) = "${site.moodleUrl}mod/$type/view.php?id=$id"

        assertEquals(
            listOf(
                Material(
                    501,
                    "Slides P&D",
                    "ABC123",
                    "Semana 1",
                    page("resource", 501),
                    MaterialKind.FILE,
                    "pdf",
                    1_258_291
                ),
                Material(505, "Aula gravada", "ABC123", "Semana 1", "https://video.exemplo/aula", MaterialKind.LINK),
                Material(506, "Link estranho", "ABC123", "Semana 1", page("url", 506), MaterialKind.LINK),
                Material(
                    507,
                    "Exemplos",
                    "ABC123",
                    "Semana 1",
                    page("folder", 507),
                    MaterialKind.FOLDER,
                    sizeBytes = 1500
                )
            ),
            client.fetchMaterials(courses)
        )
    }

    @Test
    fun `turns a Moodle error into a source error`() = runTest {
        signIn()
        val events = "POST server.php core_calendar_get_action_events_by_timesort"

        site.overrides[events] = site.json("""{"exception":"x","errorcode":"invalidtoken","message":"x"}""")
        assertEquals(SourceError.SESSION_EXPIRED, sourceErrorOf { fetchDeliveries() })

        site.overrides[events] = site.json("""{"exception":"x","errorcode":"accessexception","message":"x"}""")
        assertEquals(SourceError.UNAVAILABLE, sourceErrorOf { fetchDeliveries() })
    }
}
