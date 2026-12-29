package io.github.fernandoscarabeli.uflamobile.ui.home

import io.github.fernandoscarabeli.uflamobile.domain.ActivityList
import io.github.fernandoscarabeli.uflamobile.domain.DueDate
import io.github.fernandoscarabeli.uflamobile.ui.SampleNow
import io.github.fernandoscarabeli.uflamobile.ui.SampleStudent
import java.time.LocalTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class HomeSummaryTest {
    @Test
    fun `activities leave out what has no date or is over`() {
        val today = SampleNow.toLocalDate()
        val base = SampleStudent.activities.active.first { !it.isGraded }
        fun with(id: String, due: DueDate?) = base.copy(id = id, due = due)
        val active = listOf(
            with("ontem", DueDate(today.minusDays(1))),
            with("hoje sem hora", DueDate(today)),
            with("hoje cedo", DueDate(today, LocalTime.of(8, 0))),
            with("hoje à noite", DueDate(today, LocalTime.of(23, 59))),
            with("sem data", null)
        )

        val summary = SampleStudent.copy(activities = ActivityList(active, emptyList())).homeSummary(SampleNow)

        assertEquals(listOf("hoje sem hora", "hoje à noite"), summary.activities.map { it.id })
    }

    @Test
    fun `first name comes from the username`() {
        assertEquals("Ana", firstNameOf("ana.exemplo"))
        assertEquals("Ana", firstNameOf("ana"))
        assertNull(firstNameOf("202010123"))
        assertNull(firstNameOf("a.exemplo"))
    }
}
