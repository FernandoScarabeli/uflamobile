package io.github.fernandoscarabeli.uflamobile.domain

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class GradeStandingTest {
    private fun subject(vararg weightToGrade: Pair<Double, Double?>, officialGrade: Double? = null) = Subject(
        enrollmentId = "1",
        code = "ABC123",
        name = "Matéria",
        classGroup = "10A",
        officialGrade = officialGrade,
        assessments = weightToGrade.mapIndexed { i, (weight, grade) -> Assessment("Prova ${i + 1}", weight, grade) }
    )

    @Test
    fun `is not graded before the first grade`() {
        assertEquals(GradeStanding.NotGraded, subject().gradeStanding())
        assertEquals(GradeStanding.NotGraded, subject(50.0 to null, 50.0 to null).gradeStanding())
    }

    @Test
    fun `passes at 59,5 because UFLA rounds up`() {
        assertTrue(subject(100.0 to 59.5).gradeStanding() is GradeStanding.Passed)
        assertEquals(GradeStanding.BelowPassing(59.4), subject(100.0 to 59.4).gradeStanding())
    }

    @Test
    fun `passes before the last grade when the points are enough`() {
        assertEquals(GradeStanding.Passed(63.0), subject(70.0 to 90.0, 30.0 to null).gradeStanding())
    }

    @Test
    fun `computes the needed grade in what is left`() {
        val standing = subject(30.0 to 50.0, 35.0 to 80.0, 35.0 to null).gradeStanding() as GradeStanding.InProgress

        assertEquals(43.0, standing.points, 1e-9)
        assertEquals(16.5 / 0.35, standing.neededGrade, 1e-9)
        assertEquals(listOf("Prova 3"), standing.pending.map { it.name })
    }

    @Test
    fun `is out of reach when even the maximum is not enough`() {
        assertEquals(GradeStanding.OutOfReach(8.0, 28.0), subject(80.0 to 10.0, 20.0 to null).gradeStanding())
    }

    @Test
    fun `counts the weight the professor has not registered yet`() {
        val standing = subject(30.0 to 50.0).gradeStanding() as GradeStanding.InProgress

        assertEquals(44.5 / 0.7, standing.neededGrade, 1e-9)
    }

    @Test
    fun `a zero is a grade`() {
        assertTrue(subject(50.0 to 0.0, 50.0 to null).gradeStanding() is GradeStanding.OutOfReach)
    }

    @Test
    fun `official grade wins over the sum`() {
        assertEquals(GradeStanding.Passed(60.0), subject(100.0 to 40.0, officialGrade = 60.0).gradeStanding())
        assertEquals(GradeStanding.BelowPassing(59.0), subject(officialGrade = 59.0).gradeStanding())
    }

    @Test
    fun `only the official grade says the student failed`() {
        assertEquals(GradeGroup.OPEN, subject(100.0 to 40.0).gradeGroup())
        assertEquals(GradeGroup.FAILED, subject(100.0 to 40.0, officialGrade = 40.0).gradeGroup())
    }

    @Test
    fun `open subjects start with the hardest one`() {
        val easy = subject(50.0 to 90.0, 50.0 to null)
        val hard = subject(50.0 to 30.0, 50.0 to null)
        val impossible = subject(80.0 to 10.0, 20.0 to null)

        val open = listOf(easy, impossible, subject(100.0 to 90.0), hard).inGroup(GradeGroup.OPEN)

        assertEquals(listOf(impossible, hard, easy), open.map { it.first })
    }

    @Test
    fun `a grade is new for three days`() {
        val today = LocalDate.of(2030, 3, 10)

        assertTrue(today.isNewOn(today))
        assertTrue(today.minusDays(2).isNewOn(today))
        assertFalse(today.minusDays(3).isNewOn(today))
        assertFalse(null.isNewOn(today))
    }
}
