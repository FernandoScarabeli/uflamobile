package io.github.fernandoscarabeli.uflamobile.ui.absences

import androidx.compose.runtime.Composable
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isSelectable
import androidx.compose.ui.test.isToggleable
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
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
        MarkAbsenceSheet(student, today, id, { marked += it.toList() }, {})
    }

    private fun save(name: String) {
        composeRule.waitForIdle()
        captureScreenRoboImage("build/screen-images/absence-$name.png")
    }

    /** O último é o do painel: o Início atrás dele também tem "Marcar falta". */
    private fun button(text: String) = composeRule.onAllNodes(hasText(text) and hasClickAction()).onLast()

    private fun click(text: String) = button(text).performClick()

    @Test
    fun `marks several subjects at once, each with its day`() {
        show()
        composeRule.onNode(hasText("Continuar") and hasClickAction()).assertIsNotEnabled()
        composeRule.onNode(isToggleable() and hasText("17:00 às 18:40")).performClick().assertIsOn()
        composeRule.onNode(isToggleable() and hasText("19:00 às 20:40")).performClick().assertIsOn()
        save("subject-light")

        click("Continuar")
        composeRule.onNodeWithText("Que dia foi cada falta?").assertExists()
        save("days-light")
        composeRule.onNode(isSelectable() and hasText("Quinta, 28/02")).performScrollTo().performClick()
        click("Marcar 2 faltas")

        val expected = listOf("ABC101" to LocalDate.of(2030, 2, 27), "ABC102" to LocalDate.of(2030, 2, 28))
        assertEquals(expected, marked)
    }

    @Test
    fun `going back keeps the chosen subjects and lets one go`() {
        show()
        composeRule.onNode(isToggleable() and hasText("Cálculo Numérico")).performClick()
        composeRule.onNode(isToggleable() and hasText("Física Geral")).performClick()
        click("Continuar")
        click("Voltar")

        composeRule.onNode(isToggleable() and hasText("Cálculo Numérico")).assertIsOn()
        composeRule.onNode(isToggleable() and hasText("Física Geral")).performClick().assertIsOff()
        click("Continuar")
        button("Marcar falta").assertExists()
    }

    @Test
    fun dark() {
        show(isDark = true)
        composeRule.onNode(isToggleable() and hasText("17:00 às 18:40")).performClick()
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

        button("Marcar falta").assertIsNotEnabled()
        composeRule.onNodeWithText("Escolher o dia").assertExists()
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
