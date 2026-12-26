package io.github.fernandoscarabeli.uflamobile.domain

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class AbsencesTest {
    private fun subject(credits: Int?, vararg classHours: Int) = Subject(
        enrollmentId = "1",
        code = "ABC123",
        name = "Matéria",
        classGroup = "10A",
        credits = credits,
        assessments = classHours.map { Assessment("Prova", 10.0, absentClassHours = it) }
    )

    @Test
    fun `turns SIG class hours into days and adds the marked ones`() {
        val count = subject(4, 2, 6).absenceCount(setOf(LocalDate.of(2030, 3, 5)))

        assertEquals(AbsenceCount(fromSig = 4, markedByStudent = 1, limit = 8), count)
        assertEquals(5, count.total)
        assertEquals(3, count.remaining)
    }

    @Test
    fun `limit is two days per credit`() {
        assertEquals(listOf(4, 8, 12), listOf(2, 4, 6).map { subject(it).absenceCount(emptySet()).limit })
    }

    @Test
    fun `rounds half a day up and never goes below zero`() {
        assertEquals(2, subject(4, 3).absenceCount(emptySet()).fromSig)
        assertEquals(0, subject(2, 20).absenceCount(emptySet()).remaining)
    }

    @Test
    fun `has no limit without credits`() {
        assertNull(subject(null, 2).absenceCount(emptySet()).limit)
        assertNull(subject(null, 2).absenceCount(emptySet()).remaining)
    }
}
