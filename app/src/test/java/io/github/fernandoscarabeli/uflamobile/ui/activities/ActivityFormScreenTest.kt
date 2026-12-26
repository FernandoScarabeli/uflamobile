package io.github.fernandoscarabeli.uflamobile.ui.activities

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isSelectable
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import com.github.takahirom.roborazzi.ExperimentalRoborazziApi
import com.github.takahirom.roborazzi.captureScreenRoboImage
import io.github.fernandoscarabeli.uflamobile.domain.Activity
import io.github.fernandoscarabeli.uflamobile.domain.ActivityKind
import io.github.fernandoscarabeli.uflamobile.domain.DueDate
import io.github.fernandoscarabeli.uflamobile.ui.SampleNow
import io.github.fernandoscarabeli.uflamobile.ui.theme.AppTheme
import io.github.fernandoscarabeli.uflamobile.ui.useFontScale
import java.time.LocalDate
import java.time.LocalTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@OptIn(ExperimentalRoborazziApi::class)
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w412dp-h926dp-xhdpi")
class ActivityFormScreenTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val today = SampleNow.toLocalDate()
    private val saved = mutableListOf<Activity>()
    private var deletions = 0

    private fun show(activity: Activity?, isDark: Boolean = false, fontScale: Float = 1f) {
        val onDelete: () -> Unit = { deletions++ }
        useFontScale(fontScale)
        composeRule.setContent {
            AppTheme(isDark) {
                Box(Modifier.background(AppTheme.colors.background)) {
                    ActivityFormScreen(
                        activity,
                        BusyStudent.subjects,
                        today,
                        { saved += it },
                        {},
                        onDelete.takeIf { activity != null && activity.due == null }
                    )
                }
            }
        }
    }

    private fun save(name: String) {
        composeRule.waitForIdle()
        captureScreenRoboImage("build/screen-images/activity-form-$name.png")
    }

    private fun click(text: String) = composeRule.onNode(hasText(text) and hasClickAction()).performClick()

    private fun field(label: String) = composeRule.onNode(hasContentDescription(label) and hasSetTextAction())

    private fun picker(label: String) =
        composeRule.onNode(hasContentDescription("$label: ", substring = true) and hasClickAction())

    private fun hasError(message: String) = SemanticsMatcher.expectValue(SemanticsProperties.Error, message)

    @Test
    fun `puts one of the suggested dates`() {
        val undated = activity("undated")
        show(undated)
        save("undated-light")
        picker("Hora").assertIsNotEnabled()
        composeRule.onNodeWithText("Vale").assertDoesNotExist()

        composeRule.onNode(isSelectable() and hasText("Ter 19/03")).performClick()
        click("Salvar")

        assertEquals(listOf(undated.copy(due = DueDate(LocalDate.of(2030, 3, 19)))), saved)
    }

    @Test
    fun `an undated one can be deleted here`() {
        show(activity("undated"), isDark = true)
        save("undated-dark")

        click("Apagar")

        assertEquals(1, deletions)
    }

    @Test
    fun `creates an activity`() {
        show(null)
        save("add-light")
        composeRule.onNode(isSelectable() and hasText("Entrega")).performClick()
        field("Nome").performTextInput(" Resumo ")
        picker("Matéria").performClick()
        save("subjects")
        composeRule.onNode(isSelectable() and hasText("Física Geral")).performClick()
        composeRule.waitForIdle()
        picker("Data").performClick()
        composeRule.onNodeWithText("Sexta-feira, 8 de março", substring = true).performClick()
        click("Escolher")
        picker("Hora").performClick()
        save("time")
        click("Escolher")
        field("Vale").performScrollTo().performTextInput("7,5")
        save("add-filled")
        click("Salvar")

        val due = DueDate(LocalDate.of(2030, 3, 8), LocalTime.of(23, 59))
        assertEquals(
            listOf(Activity("", ActivityKind.DELIVERY, "Resumo", "ABC103", due, weightPercent = 7.5)),
            saved
        )
    }

    @Test
    fun `explains what is wrong instead of saving`() {
        show(null)
        field("Vale").performTextInput("120")
        composeRule.onNode(hasError("Falta o nome")).assertDoesNotExist()

        click("Salvar")

        composeRule.onNode(hasError("Falta o nome")).assertExists()
        composeRule.onNode(hasError("Use um número de 0 a 100")).assertExists()
        save("errors")
        assertTrue(saved.isEmpty())

        field("Nome").performTextInput("Prova")
        field("Vale").performTextReplacement("")
        click("Salvar")
        assertEquals(null, saved.single().weightPercent)
    }

    @Test
    fun `large text in the pickers`() {
        show(activity("work"), fontScale = 1.6f)
        picker("Matéria").performClick()
        save("subjects-large-text")
        composeRule.onNode(isSelectable() and hasText("Sem matéria")).performScrollTo().performClick()
        composeRule.waitForIdle()
        picker("Hora").performScrollTo().performClick()
        save("time-large-text")
        click("Escolher")
    }

    @Test
    fun `taking the date off also takes the hour`() {
        show(activity("work"), fontScale = 1.6f)
        save("edit-large-text")

        composeRule.onNodeWithContentDescription("Tirar a data").performScrollTo().performClick()
        click("Salvar")

        assertEquals(null, saved.single().due)
        assertEquals(35.0, saved.single().weightPercent)
    }
}
