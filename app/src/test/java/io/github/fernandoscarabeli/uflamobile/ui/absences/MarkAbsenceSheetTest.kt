package io.github.fernandoscarabeli.uflamobile.ui.absences

import androidx.compose.runtime.Composable
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isSelectable
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.github.takahirom.roborazzi.ExperimentalRoborazziApi
import com.github.takahirom.roborazzi.captureScreenRoboImage
import io.github.fernandoscarabeli.uflamobile.data.StudentData
import io.github.fernandoscarabeli.uflamobile.ui.NewStudent
import io.github.fernandoscarabeli.uflamobile.ui.SampleNow
import io.github.fernandoscarabeli.uflamobile.ui.SampleStudent
import io.github.fernandoscarabeli.uflamobile.ui.UpdateState
import io.github.fernandoscarabeli.uflamobile.ui.components.AppTab
import io.github.fernandoscarabeli.uflamobile.ui.home.HomeActions
import io.github.fernandoscarabeli.uflamobile.ui.home.HomeScreen
import io.github.fernandoscarabeli.uflamobile.ui.showInApp
import java.time.DayOfWeek
import java.time.LocalDate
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
class MarkAbsenceSheetTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val today = SampleNow.toLocalDate()
    private val marked = mutableListOf<Pair<String, LocalDate>>()

    /** Com aula hoje de duas matérias, uma online. */
    private val student = SampleStudent.copy(
        classes = SampleStudent.classes + listOf(
            SampleStudent.classes[0].copy(dayOfWeek = DayOfWeek.MONDAY),
            SampleStudent.classes[1].copy(dayOfWeek = DayOfWeek.MONDAY, room = "ANP-01")
        )
    )

    private fun show(
        student: StudentData = this.student,
        id: String? = null,
        isDark: Boolean = false,
        fontScale: Float = 1f
    ) = composeRule.showInApp(AppTab.HOME, isDark, fontScale) { Screen(student, id) }

    @Composable
    private fun Screen(student: StudentData, id: String?) {
        HomeScreen(student, UpdateState(), SampleNow, HomeActions({}, {}, {}, {}, {}, {}, {}, {}))
        MarkAbsenceSheet(student, today, id, { subject, day -> marked += subject to day }, {})
    }

    private fun save(name: String) {
        composeRule.waitForIdle()
        captureScreenRoboImage("build/screen-images/absence-$name.png")
    }

    private fun click(text: String) = composeRule.onNode(hasText(text) and hasClickAction()).performClick()

    @Test
    fun `starts on the first class of today`() {
        show()
        composeRule.onNode(isSelectable() and hasText("17:00 · PV2-107")).assertIsSelected()
        composeRule.onNodeWithText("19:00 · Online").assertExists()
        save("subject-light")
    }

    @Test
    fun dark() {
        show(isDark = true)
        save("subject-dark")
        click("Continuar")
        save("day-dark")
    }

    @Test
    fun `day already marked is not offered again`() {
        show(id = "ABC101")

        composeRule.onNodeWithText("Hoje, segunda 04/03").assertDoesNotExist()
        composeRule.onNode(isSelectable() and hasText("Quarta, 27/02")).assertIsSelected()
        save("day-light")

        click("Marcar falta")
        assertEquals(listOf("ABC101" to LocalDate.of(2030, 2, 27)), marked)
    }

    @Test
    fun `other day comes from the calendar`() {
        show(id = "ABC102")
        click("Outro dia")
        composeRule.onNode(hasText("Escolher") and hasClickAction()).assertIsNotEnabled()
        save("calendar")

        composeRule.onNodeWithText("Sexta-feira, 1 de março", substring = true).performClick()
        click("Escolher")

        composeRule.onNode(isSelectable() and hasText("Sexta, 01/03")).assertIsSelected()
        click("Marcar falta")
        assertEquals(listOf("ABC102" to LocalDate.of(2030, 3, 1)), marked)
    }

    @Test
    fun `subject without schedule still accepts another day`() {
        show(id = "ABC104")

        composeRule.onNode(hasText("Marcar falta") and hasClickAction()).assertIsNotEnabled()
        composeRule.onNodeWithText("Outro dia").assertExists()
    }

    @Test
    fun `without subjects there is nothing to continue`() {
        show(NewStudent)

        composeRule.onNode(hasText("Continuar") and hasClickAction()).assertIsNotEnabled()
    }

    @Test
    @Config(qualifiers = "w360dp-h640dp-xhdpi")
    fun narrowWithLargeText() {
        show(fontScale = 1.5f)
        composeRule.onNodeWithText("Continuar").assertExists()
        save("narrow-large-text")
    }
}
