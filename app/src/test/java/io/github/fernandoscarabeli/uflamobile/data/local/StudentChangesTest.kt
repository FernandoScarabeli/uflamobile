package io.github.fernandoscarabeli.uflamobile.data.local

import io.github.fernandoscarabeli.uflamobile.domain.Activity
import io.github.fernandoscarabeli.uflamobile.domain.ActivityKind
import io.github.fernandoscarabeli.uflamobile.domain.DueDate
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Test

class StudentChangesTest {
    private fun due(day: Int) = DueDate(LocalDate.of(2030, 3, day))

    private val exam = Activity("sig:1:Prova", ActivityKind.EXAM, "Prova", "ABC123", due(12))

    @Test
    fun `marks one absence per day and undoes it`() {
        val day = LocalDate.of(2030, 3, 5)
        val marked = StudentChanges().markAbsence("1", day).markAbsence("1", day)

        assertEquals(mapOf("1" to setOf(day)), marked.absences)
        assertEquals(emptySet<LocalDate>(), marked.unmarkAbsence("1", day).absences["1"])
    }

    @Test
    fun `remembers the source date across edits`() {
        val once = StudentChanges().editActivity(exam, exam.copy(due = due(15)))
        val twice = once.editActivity(
            exam.copy(due = due(15)),
            exam.copy(title = "Provão", due = due(16), weightPercent = 30.0)
        )

        val saved = twice.activities.getValue(exam.id)
        assertEquals("Provão", saved.title)
        assertEquals(30.0, saved.weightPercent)
        assertEquals(due(16), saved.due)
        assertEquals(due(12), saved.sourceDue)
    }

    @Test
    fun `restoring forgets a plain deletion but keeps an edit`() {
        val edited = StudentChanges().editActivity(exam, exam.copy(due = due(15)))

        assertEquals(StudentChanges(), StudentChanges().deleteActivity(exam).restoreActivity(exam.id))
        assertEquals(edited, edited.deleteActivity(exam).restoreActivity(exam.id))
    }

    @Test
    fun `marks a delivery as handed in and undoes it`() {
        val marked = StudentChanges().setHandedIn("moodle:9", true)

        assertEquals(setOf("moodle:9"), marked.handedIn)
        assertEquals(marked, marked.deleteActivity(exam).restoreActivity(exam.id))
        assertEquals(StudentChanges(), marked.setHandedIn("moodle:9", false))
    }

    @Test
    fun `answers a changed date`() {
        val edited = StudentChanges().editActivity(exam, exam.copy(due = due(15)))
        val changed = exam.copy(due = due(15), changedDue = due(20))

        val new = edited.resolveChangedDue(changed, useNewDue = true).activities.getValue(exam.id)
        val kept = edited.resolveChangedDue(changed, useNewDue = false).activities.getValue(exam.id)

        assertEquals(due(20) to due(20), new.due to new.sourceDue)
        assertEquals(due(15) to due(20), kept.due to kept.sourceDue)
    }
}
