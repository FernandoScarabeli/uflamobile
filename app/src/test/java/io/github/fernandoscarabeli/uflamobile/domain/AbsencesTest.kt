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

        assertEquals(AbsenceCount(fromSig = 4, notInSig = 1, limit = 8), count)
        assertEquals(5, count.total)
        assertEquals(3, count.remaining)
    }

    private fun day(day: Int) = LocalDate.of(2030, 3, day)

    private fun graded(absentClassHours: Int, day: Int) =
        Assessment("Prova", 10.0, grade = 80.0, absentClassHours = absentClassHours, sigDate = day(day))

    @Test
    fun `does not count twice a day that SIG already counted`() {
        val subject = subject(4).copy(assessments = listOf(graded(absentClassHours = 4, day = 2)))

        val count = subject.absenceCount(setOf(day(1), day(2), day(3)))

        assertEquals(AbsenceCount(fromSig = 2, notInSig = 1, limit = 8), count)
    }

    @Test
    fun `keeps the larger number until the last graded assessment`() {
        val subject = subject(4).copy(assessments = listOf(graded(absentClassHours = 2, day = 10)))

        assertEquals(3, subject.absenceCount(setOf(day(1), day(2), day(3))).total)
        assertEquals(1, subject.absenceCount(setOf(day(1))).total)
        assertEquals(1, subject.absenceCount(emptySet()).total)
    }

    @Test
    fun `an assessment without a grade does not cover marked days`() {
        val pending = Assessment("Prova 2", 10.0, sigDate = day(20))
        val subject = subject(4).copy(assessments = listOf(graded(absentClassHours = 2, day = 2), pending))

        assertEquals(2, subject.absenceCount(setOf(day(1), day(15))).total)
    }

    @Test
    fun `limit is two days per credit`() {
        assertEquals(listOf(4, 8, 12), listOf(2, 4, 6).map { subject(it).absenceCount(emptySet()).limit })
    }

    @Test
    fun `warns from 75 percent of the limit and tells the limit from past it`() {
        fun levels(limit: Int?) = (0..13).map { AbsenceCount(fromSig = it, notInSig = 0, limit = limit).level }

        for ((limit, firstWarning) in mapOf(4 to 3, 8 to 6, 12 to 9)) {
            val levels = levels(limit)
            assertEquals(firstWarning, levels.indexOf(AbsenceLevel.WARNING))
            assertEquals(limit, levels.indexOf(AbsenceLevel.AT_LIMIT))
            assertEquals(limit + 1, levels.indexOf(AbsenceLevel.OVER_LIMIT))
        }
        assertEquals(setOf(AbsenceLevel.SAFE), levels(null).toSet())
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
