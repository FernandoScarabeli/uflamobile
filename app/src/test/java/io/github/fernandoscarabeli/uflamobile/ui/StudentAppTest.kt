package io.github.fernandoscarabeli.uflamobile.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isHeading
import androidx.compose.ui.test.isSelectable
import androidx.compose.ui.test.isToggleable
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextReplacement
import io.github.fernandoscarabeli.uflamobile.domain.MealKind
import io.github.fernandoscarabeli.uflamobile.notifications.NotificationTarget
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
            val actions = StudentActions(
                onRefresh = {},
                onShowMenuWeek = {},
                onTheme = {},
                onSetNotification = { _, _ -> },
                onSignOut = {},
                onSetAbsence = { id, day, isAbsent -> absences += Triple(id, day, isAbsent) },
                onSaveActivity = { original, edited -> changes += "${original?.title} virou ${edited.title}" },
                onSetActivityDeleted = { activity, isDeleted -> changes += "${activity.title} $isDeleted" },
                onSetHandedIn = { activity, isHandedIn -> changes += "${activity.title} entregue $isHandedIn" },
                onResolveChangedDue = { _, _ -> }
            )
            StudentApp(SampleStudent, UpdateState(), AppSettings(), actions, target, { target = null })
        }
    }

    private var target by mutableStateOf<NotificationTarget?>(null)
    private val changes = mutableListOf<String>()
    private val absences = mutableListOf<Triple<String, LocalDate, Boolean>>()

    private fun tab(name: String) = composeRule.onNode(isSelectable() and hasText(name))

    private fun openSubject() {
        tab("Notas").performClick()
        composeRule.onNode(hasText("ABC102") and hasClickAction()).performScrollTo().performClick()
    }

    private fun openAbsences() = tab("Faltas").performClick()

    private fun assertSubjectIsOpen() {
        // A placa do Início também mostra a turma.
        composeRule.onNodeWithText("Oi, Ana").assertDoesNotExist()
        composeRule.onNodeWithText("Turma 10A").assertExists()
    }

    private fun assertGradesListIsOpen() = composeRule.onNode(isHeading() and hasText("Notas")).assertExists()

    private fun hasError(message: String) = SemanticsMatcher.expectValue(SemanticsProperties.Error, message)

    @Test
    fun `a tapped notification opens its screen`() {
        target = NotificationTarget.SubjectGrades("ABC102")
        composeRule.waitForIdle()
        assertSubjectIsOpen()
        tab("Notas").assertIsSelected()
        assertEquals(null, target)

        target = NotificationTarget.Activities
        composeRule.waitForIdle()
        tab("Atividades").assertIsSelected()

        target = NotificationTarget.Menu(SampleNow.toLocalDate(), MealKind.DINNER)
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Polenta cremosa", substring = true).assertExists()
        tab("RU").assertIsSelected()
    }

    @Test
    fun `menu notification wins over the day left open in the tab`() {
        tab("RU").performClick()
        composeRule.onNodeWithContentDescription("Próxima semana").performClick()
        tab("Notas").performClick()

        target = NotificationTarget.Menu(SampleNow.toLocalDate(), MealKind.DINNER)
        composeRule.waitForIdle()

        composeRule.onNodeWithText("Polenta cremosa", substring = true).assertExists()
    }

    @Test
    fun `back returns to where the subject was opened`() {
        openSubject()
        assertSubjectIsOpen()
        tab("Notas").assertIsSelected()

        composeRule.onNodeWithText("Voltar").performClick()

        assertGradesListIsOpen()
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

    @Test
    fun `bottom bar hides in the form and comes back on the same tab`() {
        tab("Atividades").performClick()
        composeRule.onNode(hasText("Adicionar") and hasClickAction()).performClick()
        tab("Atividades").assertDoesNotExist()

        composeRule.onNodeWithText("Voltar").performClick()

        tab("Atividades").assertIsSelected()
    }

    private fun click(text: String) = composeRule.onNode(hasText(text) and hasClickAction()).performClick()

    @Test
    fun `marks two absences and undoes both`() {
        openAbsences()
        click("Marcar falta")
        for (name in listOf("Cálculo Numérico", "Introdução à Programação Orientada a Objetos")) {
            composeRule.onNode(isToggleable() and hasText(name)).performScrollTo().performClick()
        }
        click("Continuar")
        click("Marcar 2 faltas")

        val marked = absences.toList()
        assertEquals(listOf("ABC101", "ABC102"), marked.map { it.first })
        composeRule.onNodeWithText("2 faltas marcadas").assertExists()

        click("Desfazer")
        assertEquals(marked.map { it.copy(third = false) }, absences.drop(2))
    }

    @Test
    fun `marks an absence from home and undoes it`() {
        openAbsences()
        click("Marcar falta")
        composeRule.onNode(isToggleable() and hasText("Cálculo Numérico")).performScrollTo().performClick()
        click("Continuar")
        composeRule.onNodeWithText("Passo 2 de 2").assertExists()
        // O primeiro é o da tela, atrás da folha.
        composeRule.onAllNodes(hasText("Marcar falta") and hasClickAction()).onLast().performClick()

        val (id, day, isAbsent) = absences.single()
        assertEquals("ABC101", id)
        assertTrue(isAbsent)
        composeRule.onNodeWithText("Em quais matérias você faltou?").assertDoesNotExist()
        composeRule.onNodeWithText("Falta marcada em", substring = true).assertExists()
        composeRule.saveImage("absence-marked")

        click("Desfazer")
        assertEquals(Triple(id, day, false), absences.last())
    }

    @Test
    fun `home marks an absence without leaving the screen`() {
        click("Marcar falta")

        composeRule.onNodeWithText("Em quais matérias você faltou?").assertExists()
        tab("Início").assertIsSelected()
    }

    @Test
    fun `home opens the form of a new activity and back returns to it`() {
        click("Nova atividade")
        composeRule.onNode(isHeading() and hasText("Adicionar")).assertExists()

        click("Voltar")

        composeRule.onNodeWithText("Oi, Ana").assertExists()
    }

    @Test
    fun `profile opens from home and back returns to it`() {
        composeRule.onNodeWithContentDescription("Meu perfil").performClick()
        composeRule.onNode(isHeading() and hasText("Meu perfil")).assertExists()
        tab("Início").assertIsSelected()

        click("Voltar")

        composeRule.onNodeWithText("Oi, Ana").assertExists()
    }

    @Test
    fun `unmarks a day from the absences list and undoes it`() {
        openAbsences()
        click("Cálculo Numérico")
        click("Seg 04/03")
        composeRule.onNodeWithText("Falta desmarcada em 04/03").assertExists()

        click("Desfazer")

        val day = LocalDate.of(2030, 3, 4)
        assertEquals(listOf(Triple("ABC101", day, false), Triple("ABC101", day, true)), absences)
    }

    @Test
    fun `from the subject it only asks the day`() {
        openSubject()
        composeRule.onNode(hasText("Marcar falta") and hasClickAction()).performScrollTo().performClick()

        composeRule.onNodeWithText("Em quais matérias você faltou?").assertDoesNotExist()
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

    private fun scrollAndClick(text: String) =
        composeRule.onNode(hasText(text) and hasClickAction()).performScrollTo().performClick()

    @Test
    fun `deletes an activity from home and undoes it`() {
        scrollAndClick("Trabalho 2")
        click("Apagar")
        composeRule.onNodeWithText("Trabalho 2 foi pra Apagadas").assertExists()

        click("Desfazer")

        assertEquals(listOf("Trabalho 2 true", "Trabalho 2 false"), changes)
    }

    @Test
    fun `marks a delivery as handed in and undoes it`() {
        scrollAndClick("Trabalho 2")
        click("Já entreguei")
        composeRule.onNodeWithText("Marcada como entregue").assertExists()

        click("Desfazer")

        assertEquals(listOf("Trabalho 2 entregue true", "Trabalho 2 entregue false"), changes)
    }

    @Test
    fun `edits an activity and comes back`() {
        tab("Atividades").performClick()
        scrollAndClick("Relatório")
        click("Editar")
        composeRule.onNode(isSelectable() and hasText("Início")).assertDoesNotExist()

        composeRule.onNode(hasSetTextAction() and hasText("Relatório")).performTextReplacement("Relatório final")
        click("Salvar")

        assertEquals(listOf("Relatório virou Relatório final"), changes)
        tab("Atividades").assertIsSelected()
        composeRule.onNode(isSelectable() and hasText("Provas e entregas")).assertIsSelected()
    }

    @Test
    fun `saving without changing anything is not an edit`() {
        tab("Atividades").performClick()
        scrollAndClick("Relatório")
        click("Editar")

        click("Salvar")

        assertTrue(changes.isEmpty())
    }

    @Test
    fun `the notice does not cover the add button`() {
        tab("Atividades").performClick()
        scrollAndClick("Trabalho 2")
        click("Apagar")
        composeRule.waitForIdle()
        composeRule.saveImage("activity-deleted")

        click("Adicionar")
        click("Salvar")
        composeRule.onNode(hasError("Falta o nome")).assertExists()
    }

    @Test
    fun `an undated activity goes straight to the form`() {
        tab("Atividades").performClick()
        composeRule.onAllNodes(hasText("Pôr data") and hasClickAction())[0].performScrollTo().performClick()

        composeRule.onNode(hasText("Salvar") and hasClickAction()).assertExists()
    }

    @Test
    fun `subject opens its own materials`() {
        openSubject()
        scrollAndClick("Materiais")

        composeRule.onNodeWithText("Exemplos da aula").assertExists()
        tab("Atividades").assertIsSelected()
        click("Voltar")
        assertSubjectIsOpen()
    }
}
