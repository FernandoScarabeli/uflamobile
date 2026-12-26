package io.github.fernandoscarabeli.uflamobile.domain

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import org.junit.Assert.assertEquals
import org.junit.Test

class LastClassDaysTest {
    private val monday = LocalDate.of(2030, 3, 4)

    private fun session(day: DayOfWeek, hour: Int) =
        ClassSession("ABC101", "Cálculo", "10A", day, LocalTime.of(hour, 0), LocalTime.of(hour + 1, 40), "PV2-107")

    private val classes = listOf(
        session(DayOfWeek.MONDAY, 19),
        session(DayOfWeek.MONDAY, 17),
        session(DayOfWeek.WEDNESDAY, 17)
    )

    @Test
    fun `goes back from today, one entry per day`() {
        val days = classes.lastClassDays(monday)

        assertEquals(listOf(monday, monday.minusDays(5), monday.minusDays(7)), days.map { it.first })
        assertEquals(LocalTime.of(17, 0), days.first().second.start)
    }

    @Test
    fun `skips the days already marked`() {
        val days = classes.lastClassDays(monday, except = setOf(monday))

        assertEquals(listOf(monday.minusDays(5), monday.minusDays(7), monday.minusDays(12)), days.map { it.first })
    }

    @Test
    fun `subject without schedule has no day`() {
        assertEquals(emptyList<Any>(), emptyList<ClassSession>().lastClassDays(monday))
    }
}
