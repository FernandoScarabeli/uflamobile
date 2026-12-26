package io.github.fernandoscarabeli.uflamobile.ui.activities

import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isHeading
import androidx.compose.ui.test.isSelectable
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import io.github.fernandoscarabeli.uflamobile.data.SourceError
import io.github.fernandoscarabeli.uflamobile.data.StudentData
import io.github.fernandoscarabeli.uflamobile.domain.ActivityList
import io.github.fernandoscarabeli.uflamobile.ui.NewStudent
import io.github.fernandoscarabeli.uflamobile.ui.SampleNow
import io.github.fernandoscarabeli.uflamobile.ui.UpdateState
import io.github.fernandoscarabeli.uflamobile.ui.components.AppTab
import io.github.fernandoscarabeli.uflamobile.ui.saveImage
import io.github.fernandoscarabeli.uflamobile.ui.showInApp
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w412dp-h926dp-xhdpi")
class ActivitiesScreenTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val today = SampleNow.toLocalDate()
    private val events = mutableListOf<String>()
    private val actions = ActivitiesActions(
        onRefresh = { events += "atualizar" },
        onOpen = { events += it.id },
        onAdd = { events += "adicionar" },
        onDone = { events += "feitas" },
        onDeleted = { events += "apagadas" },
        onSubjectMaterials = { events += it },
        onOpenUrl = { events += it }
    )

    private fun show(
        name: String,
        student: StudentData = BusyStudent,
        update: UpdateState = UpdateState(),
        isDark: Boolean = false,
        fontScale: Float = 1f
    ) {
        composeRule.showInApp(AppTab.ACTIVITIES, isDark, fontScale) {
            ActivitiesScreen(student, update, SampleNow, actions)
        }
        composeRule.saveImage("activities-$name")
    }

    private fun click(text: String) =
        composeRule.onNode(hasText(text) and hasClickAction()).performScrollTo().performClick()

    private fun assertHeadings(vararg titles: String) =
        titles.forEach { composeRule.onNode(isHeading() and hasText(it)).assertExists() }

    @Test
    fun `lists what is pending by date`() {
        show("light")

        assertHeadings("Atrasadas", "Esta semana", "Semana que vem", "Depois", "Sem data")
        composeRule.onNodeWithText("Amanhã 23:59").assertExists()
        composeRule.onNodeWithText("Prova 2").assertDoesNotExist()
        click("Lista 3")
        click("Trabalho Prático")
        click("Feitas")
        composeRule.saveImage("activities-light-end")
        click("Apagadas")
        composeRule.onNode(hasText("Adicionar") and hasClickAction()).performClick()
        assertEquals(listOf("late", "undated", "feitas", "apagadas", "adicionar"), events)
    }

    @Test
    fun dark() {
        show("dark", isDark = true)
        composeRule.onNode(isSelectable() and hasText("Materiais")).performClick()
        composeRule.saveImage("materials-dark")
    }

    @Test
    fun `large text`() {
        show("large-text", fontScale = 1.6f)
        composeRule.onNode(isSelectable() and hasText("Materiais")).performClick()
        composeRule.saveImage("materials-large-text")
    }

    @Test
    fun `nothing pending`() {
        show("empty", BusyStudent.copy(activities = ActivityList(emptyList(), emptyList())))

        composeRule.onNodeWithText("Nada marcado").assertExists()
        composeRule.onNodeWithText("Feitas").assertDoesNotExist()
    }

    @Test
    fun `first update`() {
        show("loading", NewStudent, UpdateState(isUpdating = true))

        composeRule.onNodeWithText("Atualizando…").assertExists()
        composeRule.onNodeWithText("Nada marcado").assertDoesNotExist()
        composeRule.onNodeWithContentDescription("Atualizar").assertIsNotEnabled()
    }

    @Test
    fun `says which site failed`() {
        show("failed", update = UpdateState(moodleError = SourceError.UNAVAILABLE))

        composeRule.onNodeWithText("Campus Virtual fora do ar").assertExists()
        click("Tentar de novo")
        assertEquals(listOf("atualizar"), events)
    }

    @Test
    fun `materials show what is new and each subject`() {
        show("light")
        composeRule.onNode(isSelectable() and hasText("Materiais")).performClick()
        composeRule.saveImage("materials-light")

        assertHeadings("Novos", "Matérias")
        composeRule.onNodeWithText("Adicionar").assertDoesNotExist()
        click("Lista 1")
        click("ABC102")
        assertEquals(listOf("https://exemplo.invalid/1", "ABC102"), events)
    }

    @Test
    fun `no materials`() {
        show("light", BusyStudent.copy(materials = emptyList()))
        composeRule.onNode(isSelectable() and hasText("Materiais")).performClick()

        composeRule.onNodeWithText("Nenhum material").assertExists()
    }

    @Test
    fun `materials of a subject by section`() {
        composeRule.showInApp(AppTab.ACTIVITIES) {
            SubjectMaterialsScreen(BusyStudent, "ABC101", today, { events += "voltar" }, { events += it })
        }
        composeRule.saveImage("subject-materials-light")

        assertHeadings("Cálculo Numérico", "Semana 1")
        composeRule.onNodeWithText("1,2 MB").assertExists()
        composeRule.onNodeWithText("video.exemplo.invalid").assertExists()
        click("Aula gravada")
        click("Voltar")
        assertEquals(listOf("https://video.exemplo.invalid/2", "voltar"), events)
    }

    @Test
    fun `done by month`() {
        composeRule.showInApp(AppTab.ACTIVITIES) {
            DoneActivitiesScreen(BusyStudent, SampleNow, {}, { events += it.id })
        }
        composeRule.saveImage("activities-done-light")

        assertHeadings("Março", "Janeiro")
        composeRule.onNode(hasText("Lista 2") and hasText("Não enviada")).assertExists()
        composeRule.onNode(hasText("Relatório") and hasText("Entregue")).assertExists()
        click("Prova 1")
        assertEquals(listOf("graded"), events)
    }

    @Test
    fun `deleted can be restored`() {
        composeRule.showInApp(AppTab.ACTIVITIES, isDark = true) {
            DeletedActivitiesScreen(BusyStudent, {}, { events += it.id })
        }
        composeRule.saveImage("activities-deleted-dark")

        click("Restaurar")
        assertEquals(listOf("deleted"), events)
    }
}
