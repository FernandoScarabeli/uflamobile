package io.github.fernandoscarabeli.uflamobile.ui.subject

import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import io.github.fernandoscarabeli.uflamobile.domain.Assessment
import io.github.fernandoscarabeli.uflamobile.domain.MakeUpExam
import io.github.fernandoscarabeli.uflamobile.domain.Subject
import io.github.fernandoscarabeli.uflamobile.domain.Syllabus
import io.github.fernandoscarabeli.uflamobile.domain.SyllabusAssessment
import io.github.fernandoscarabeli.uflamobile.domain.buildActivities
import io.github.fernandoscarabeli.uflamobile.ui.SampleNow
import io.github.fernandoscarabeli.uflamobile.ui.SampleStudent
import io.github.fernandoscarabeli.uflamobile.ui.theme.AppTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w412dp-h926dp")
class SubjectScreenTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val events = mutableListOf<String>()
    private val today = SampleNow.toLocalDate()

    private fun subject(vararg weightToGrade: Pair<Double, Double?>) = Subject(
        "1",
        "ABC101",
        "Cálculo Numérico",
        "10A",
        assessments = weightToGrade.mapIndexed { i, (weight, grade) -> Assessment("Prova ${i + 1}", weight, grade) },
        syllabus = Syllabus(
            listOf(SyllabusAssessment("Prova 3", 35.0, today.plusDays(3), emptyList())),
            listOf(MakeUpExam("Avaliação adicional", today.plusDays(10)))
        )
    )

    private fun show(subject: Subject) {
        val student = SampleStudent.copy(
            subjects = listOf(subject),
            markedAbsences = mapOf(subject.enrollmentId to setOf(today)),
            activities = buildActivities(listOf(subject), emptyList(), emptyList())
        )
        val actions = SubjectActions(
            onBack = { events += "voltar" },
            onMaterials = { events += "materiais" },
            onMarkAbsence = { events += "falta" },
            onUnmarkAbsence = { events += "tirar $it" }
        )
        composeRule.setContent { AppTheme { SubjectScreen(student, subject, SampleNow, actions) } }
    }

    private fun assertShows(vararg texts: String) = texts.forEach {
        composeRule.onNodeWithText(it, substring = true).assertExists()
    }

    @Test
    fun `tells the grade to get in the only one left, with its date`() {
        show(subject(30.0 to 10.0, 35.0 to 85.0, 35.0 to null))

        assertShows("Tirar 76,5 em Prova 3", "+29,75 pts", "67,75")
        composeRule.onNode(hasText("vale 35 pts") and hasText("Qui 07/03")).assertExists()
    }

    @Test
    fun `more than one left becomes an average`() {
        show(subject(30.0 to 50.0, 35.0 to null, 35.0 to null))

        assertShows("Tirar 63,6 em média no que falta")
        composeRule.onNodeWithText("tirar 63,6", substring = true).assertDoesNotExist()
    }

    @Test
    fun `weight not registered yet does not fall on the only assessment left`() {
        show(subject(30.0 to 50.0, 35.0 to null))

        assertShows("Tirar 63,6 em média no que falta")
    }

    @Test
    fun `out of reach points to the make-up exam`() {
        show(subject(80.0 to 10.0, 20.0 to null))

        assertShows("Não chega a 60 com o que falta", "Avaliação adicional: Qui 14/03")
    }

    @Test
    fun `passed subject has no warning`() {
        show(subject(70.0 to 90.0, 30.0 to null))

        assertShows("Passou")
        composeRule.onNodeWithText("Tirar", substring = true).assertDoesNotExist()
    }

    @Test
    fun `subject without grades shows what the syllabus plans`() {
        show(subject())

        assertShows("Prova 3", "sem nota")
        composeRule.onNodeWithText("Você tem").assertDoesNotExist()
    }

    @Test
    fun `marked day can be removed later`() {
        show(subject(30.0 to 10.0))

        composeRule.onNodeWithText("Seg 04/03").performScrollTo().performClick()

        assertEquals(listOf("tirar 2030-03-04"), events)
    }

    @Test
    fun `buttons lead to their screens`() {
        show(subject(30.0 to 10.0))

        listOf("Voltar", "Materiais", "Marcar falta").forEach {
            composeRule.onNodeWithText(it).performScrollTo().performClick()
        }

        assertEquals(listOf("voltar", "materiais", "falta"), events)
    }
}
