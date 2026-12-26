package io.github.fernandoscarabeli.uflamobile.ui

import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isHeading
import androidx.compose.ui.test.isSelectable
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import io.github.fernandoscarabeli.uflamobile.ui.theme.AppTheme
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w412dp-h926dp-xhdpi")
class StudentAppTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Before
    fun setUp() = composeRule.setContent {
        AppTheme {
            StudentApp(SampleStudent, UpdateState(), {
            }, {}, { id, day, isAbsent -> absences += Triple(id, day, isAbsent) })
        }
    }

    private val absences = mutableListOf<Triple<String, LocalDate, Boolean>>()

    private fun tab(name: String) = composeRule.onNode(isSelectable() and hasText(name))

    private fun openSubject() =
        composeRule.onNode(hasText("ABC102") and hasClickAction()).performScrollTo().performClick()

    private fun assertSubjectIsOpen() = composeRule.onNodeWithText("Turma 10A").assertExists()

    private fun assertGradesListIsOpen() = composeRule.onNode(isHeading() and hasText("Notas")).assertExists()

    @Test
    fun `back returns to where the subject was opened`() {
        openSubject()
        assertSubjectIsOpen()
        tab("Notas").assertIsSelected()

        composeRule.onNodeWithText("Voltar").performClick()

        composeRule.onNodeWithText("Oi, Ana").assertExists()
    }

    @Test
    fun `tab remembers the open subject and goes back to the list when tapped again`() {
        tab("Notas").performClick()
        openSubject()

        tab("Aulas").performClick()
        tab("Notas").performClick()
        assertSubjectIsOpen()

        tab("Notas").performClick()
        assertGradesListIsOpen()
    }

    @Test
    fun `grades tab opens the list even when the subject came from home`() {
        openSubject()

        tab("Notas").performClick()

        assertGradesListIsOpen()
    }

    @Test
    fun `home tab always shows home`() {
        tab("Notas").performClick()
        openSubject()

        tab("Início").performClick()

        composeRule.onNodeWithText("Oi, Ana").assertExists()
    }

    private fun click(text: String) = composeRule.onNode(hasText(text) and hasClickAction()).performClick()

    @Test
    fun `marks an absence from home and undoes it`() {
        composeRule.onNode(hasText("Faltas") and hasClickAction()).performScrollTo().performClick()
        composeRule.onNode(isSelectable() and hasText("Cálculo Numérico")).performScrollTo().performClick()
        click("Continuar")
        composeRule.onNodeWithText("Passo 2 de 2 · Cálculo Numérico").assertExists()
        click("Marcar falta")

        val (id, day, isAbsent) = absences.single()
        assertEquals("ABC101", id)
        assertTrue(isAbsent)
        composeRule.onNodeWithText("Em qual matéria você faltou?").assertDoesNotExist()
        composeRule.onNodeWithText("Falta marcada em", substring = true).assertExists()
        composeRule.saveImage("absence-marked")

        click("Desfazer")
        assertEquals(Triple(id, day, false), absences.last())
    }

    @Test
    fun `from the subject it only asks the day`() {
        openSubject()
        composeRule.onNode(hasText("Marcar falta") and hasClickAction()).performScrollTo().performClick()

        composeRule.onNodeWithText("Em qual matéria você faltou?").assertDoesNotExist()
        click("Cancelar")

        composeRule.onNodeWithText("Outro dia").assertDoesNotExist()
        assertTrue(absences.isEmpty())
    }

    @Test
    fun `sign opens the day of the class and the tab goes back to today`() {
        composeRule.onNode(hasText("PV2-107") and hasClickAction()).performClick()
        composeRule.onNodeWithText("Hoje, ", substring = true).assertDoesNotExist()
        composeRule.onNode(isHeading() and hasText("Aulas")).assertExists()

        tab("Início").performClick()
        tab("Aulas").performClick()

        composeRule.onNode(isHeading() and hasText("Hoje")).assertExists()
    }
}
