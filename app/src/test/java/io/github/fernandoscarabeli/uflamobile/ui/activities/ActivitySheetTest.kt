package io.github.fernandoscarabeli.uflamobile.ui.activities

import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.github.takahirom.roborazzi.ExperimentalRoborazziApi
import com.github.takahirom.roborazzi.captureScreenRoboImage
import io.github.fernandoscarabeli.uflamobile.domain.Activity
import io.github.fernandoscarabeli.uflamobile.domain.DueDate
import io.github.fernandoscarabeli.uflamobile.ui.SampleNow
import io.github.fernandoscarabeli.uflamobile.ui.UpdateState
import io.github.fernandoscarabeli.uflamobile.ui.components.AppTab
import io.github.fernandoscarabeli.uflamobile.ui.showInApp
import java.time.LocalTime
import org.junit.Assert.assertEquals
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
class ActivitySheetTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val today = SampleNow.toLocalDate()
    private val events = mutableListOf<String>()
    private val actions = ActivitySheetActions(
        onEdit = { events += "editar" },
        onDelete = { events += "apagar" },
        onSetHandedIn = { events += "entregue $it" },
        onResolveChangedDue = { events += if (it) "usar" else "manter" },
        onOpenUrl = { events += it }
    )

    private fun show(name: String, activity: Activity, isDark: Boolean = false, fontScale: Float = 1f) {
        composeRule.showInApp(AppTab.ACTIVITIES, isDark, fontScale) {
            ActivitiesScreen(BusyStudent, UpdateState(), SampleNow, ActivitiesActions({}, {}, {}, {}, {}, {}, {}))
            ActivitySheet(activity, "Cálculo Numérico", SampleNow, actions, {})
        }
        composeRule.waitForIdle()
        captureScreenRoboImage("build/screen-images/activity-$name.png")
    }

    private fun click(text: String) = composeRule.onNode(hasText(text) and hasClickAction()).performClick()

    private fun assertShows(vararg texts: String) =
        texts.forEach { composeRule.onNodeWithText(it, useUnmergedTree = true).assertExists() }

    @Test
    fun `an exam says when, how much and where it came from`() {
        show("exam-light", activity("exam"))

        assertShows("Quando", "Vale", "De onde veio", "Plano de ensino")
        composeRule.onNodeWithText("Abrir no Campus Virtual").assertDoesNotExist()
        composeRule.onNodeWithText("Já entreguei").assertDoesNotExist()
        click("Apagar")
        assertEquals(listOf("apagar"), events)
    }

    @Test
    fun `a delivery says if it was sent and opens the site`() {
        show("delivery-dark", activity("work"), isDark = true)

        assertShows("Prazo", "Envio", "Não enviado")
        click("Abrir no Campus Virtual")
        click("Editar")
        assertEquals(listOf("https://exemplo.invalid/late", "editar"), events)
    }

    @Test
    fun `a missed delivery can be marked as handed in`() {
        show("missed-light", activity("missed"))

        assertShows("Não enviado")
        click("Já entreguei")
        assertEquals(listOf("entregue true"), events)
    }

    @Test
    fun `a handed in delivery can be unmarked`() {
        show("handed-in-light", activity("handed-in"))

        assertShows("Você marcou como entregue")
        click("Desmarcar entrega")
        assertEquals(listOf("entregue false"), events)
    }

    @Test
    fun `large text`() = show("late-large-text", activity("late"), fontScale = 1.6f)

    @Test
    fun `a graded exam shows the grade`() {
        show("graded", activity("graded"))

        assertShows("Nota", "85")
    }

    @Test
    fun `asks which date to keep when the source changes`() {
        show("changed-light", activity("exam").copy(changedDue = DueDate(today.plusDays(7))))

        assertShows("No plano agora: Seg 11/03", "Você pôs: Hoje")
        composeRule.onNodeWithText("Apagar").assertDoesNotExist()
        click("Usar 11/03")
        assertEquals(listOf("usar"), events)
    }

    @Test
    fun `a change of hour on the same day shows the hours`() {
        val work = activity("work")
        show("changed-hour", work.copy(changedDue = DueDate(work.due!!.date, LocalTime.of(18, 0))))

        assertShows("No Campus Virtual agora: Amanhã 18:00", "Usar 05/03 18:00")
        click("Manter 05/03 23:59")
        assertEquals(listOf("manter"), events)
    }
}
