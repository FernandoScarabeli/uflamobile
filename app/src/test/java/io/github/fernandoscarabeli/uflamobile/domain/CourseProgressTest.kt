package io.github.fernandoscarabeli.uflamobile.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class CourseProgressTest {
    private val progress = CourseProgress(
        studentName = "ANA",
        enrollmentNumber = "1",
        course = "Curso",
        period = null,
        percentDone = 40.0,
        mandatory = Requirement("", 800, 200, 2000),
        electives = Requirement("", 150, 100, 300),
        electiveGroups = listOf(Requirement("Exatas", 150, 0, 100), Requirement("Humanas", 0, 100, 200))
    )

    private fun Requirement.parts() = listOf(counted, countedOngoing, missing)

    @Test
    fun `extra hours in one group do not cover another`() {
        assertEquals(listOf(900, 300, 1100), progress.hours.parts())
        assertEquals(listOf("Exatas", "Humanas"), progress.electivesToShow.map { it.name })
    }

    @Test
    fun `without groups that add up, the total of electives counts`() {
        val partial = progress.copy(electiveGroups = progress.electiveGroups.take(1))

        assertEquals(listOf(950, 300, 1050), partial.hours.parts())
        assertEquals(listOf("", "Exatas"), partial.electivesToShow.map { it.name })
    }

    @Test
    fun `ongoing hours beyond the requirement do not count`() {
        val group = Requirement("Computação", 0, 204, 136)

        assertEquals(listOf(0, 136, 0), group.parts())
        assertEquals(false, group.isDone)
    }
}
