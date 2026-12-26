package io.github.fernandoscarabeli.uflamobile.data.moodle

import io.github.fernandoscarabeli.uflamobile.data.FakeSite
import io.github.fernandoscarabeli.uflamobile.data.SourceError
import io.github.fernandoscarabeli.uflamobile.data.sourceErrorOf
import io.github.fernandoscarabeli.uflamobile.domain.Delivery
import io.github.fernandoscarabeli.uflamobile.domain.DueDate
import io.github.fernandoscarabeli.uflamobile.domain.Material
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

    @Test
    fun `reads deliveries in campus time`() = runTest {
        signIn()

        assertEquals(
            listOf(
                Delivery(
                    900,
                    "Lista 1",
                    "ABC123",
                    DueDate(LocalDate.of(2030, 3, 11), LocalTime.of(23, 59)),
                    "${site.moodleUrl}mod/assign/view.php?id=77"
                ),
                Delivery(901, "Pesquisa", null, DueDate(LocalDate.of(2030, 3, 12), LocalTime.MIDNIGHT), null)
            ),
            client.fetchDeliveries(now)
        )
    }

    @Test
    fun `reads the visible materials of this term's subjects`() = runTest {
        signIn()

        assertEquals(
            listOf(
                Material(501, "Slides P&D", "ABC123", "Semana 1", "${site.moodleUrl}mod/resource/view.php?id=501")
            ),
            client.fetchMaterials(now)
        )
        assertEquals(
            listOf("10"),
            site.requests.filter { it.target.endsWith("core_course_get_contents") }.map { it.fields["courseid"] }
        )
    }

    @Test
    fun `turns a Moodle error into a source error`() = runTest {
        signIn()
        val events = "POST server.php core_calendar_get_action_events_by_timesort"

        site.overrides[events] = site.json("""{"exception":"x","errorcode":"invalidtoken","message":"x"}""")
        assertEquals(SourceError.SESSION_EXPIRED, sourceErrorOf { client.fetchDeliveries(now) })

        site.overrides[events] = site.json("""{"exception":"x","errorcode":"accessexception","message":"x"}""")
        assertEquals(SourceError.UNAVAILABLE, sourceErrorOf { client.fetchDeliveries(now) })
    }
}
