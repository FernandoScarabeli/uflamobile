package io.github.fernandoscarabeli.uflamobile.ui.schedule

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isHeading
import androidx.compose.ui.test.isSelectable
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import io.github.fernandoscarabeli.uflamobile.data.SourceError
import io.github.fernandoscarabeli.uflamobile.data.StudentData
import io.github.fernandoscarabeli.uflamobile.ui.NewStudent
import io.github.fernandoscarabeli.uflamobile.ui.SampleNow
import io.github.fernandoscarabeli.uflamobile.ui.SampleStudent
import io.github.fernandoscarabeli.uflamobile.ui.UpdateState
import io.github.fernandoscarabeli.uflamobile.ui.asWeekRange
import io.github.fernandoscarabeli.uflamobile.ui.components.AppTab
import io.github.fernandoscarabeli.uflamobile.ui.components.ClassMoment
import io.github.fernandoscarabeli.uflamobile.ui.saveImage
import io.github.fernandoscarabeli.uflamobile.ui.showInApp
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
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
class ScheduleScreenTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val today = SampleNow.toLocalDate()
    private val calculus = SampleStudent.classes[0].copy(dayOfWeek = DayOfWeek.MONDAY)
    private val programming = SampleStudent.classes[1]

    /** Segunda com três aulas, terça vazia e sábado só online. */
    private val student = SampleStudent.copy(
        classes = SampleStudent.classes + listOf(
            programming.copy(dayOfWeek = DayOfWeek.MONDAY),
            calculus,
            calculus.copy(
                subjectName = "Física Geral",
                start = LocalTime.of(13, 0),
                end = LocalTime.of(14, 40),
                room = "PV4-02",
                roomDescription = "Anfiteatro 02 do Pavilhão 4"
            ),
            programming.copy(dayOfWeek = DayOfWeek.SATURDAY, room = "ANP-001")
        )
    )

    private fun show(
        name: String,
        student: StudentData = this.student,
        time: String = "18:05",
        day: LocalDate? = null,
        update: UpdateState = UpdateState(),
        isDark: Boolean = false,
        fontScale: Float = 1f
    ) {
        composeRule.showInApp(AppTab.SCHEDULE, isDark, fontScale) {
            var selected by remember { mutableStateOf(day) }
            ScheduleScreen(student, update, today.atTime(LocalTime.parse(time)), selected, { selected = it }, {})
        }
        composeRule.saveImage("schedule-$name")
    }

    private fun heading(text: String) = composeRule.onNode(isHeading() and hasText(text))

    @Test
    fun `today shows the class in progress`() {
        show("light")

        heading("Hoje").assertExists()
        composeRule.onNodeWithText("4 – 10 mar").assertExists()
        composeRule.onNodeWithText("3 aulas").assertExists()
        composeRule.onNodeWithText("agora", substring = true).assertExists()
        composeRule.onNodeWithText("Acaba em 35 min", substring = true).assertExists()
    }

    @Test
    fun `another day has a way back to today`() {
        show("other-day", day = today.plusDays(2))
        heading("Quarta, 06/03").assertExists()
        composeRule.onNodeWithText("agora", substring = true).assertDoesNotExist()

        composeRule.onNode(hasText("Hoje") and hasClickAction()).performClick()

        composeRule.onNode(isSelectable() and hasText("4")).assertIsSelected()
        composeRule.onNode(hasText("Hoje") and hasClickAction()).assertDoesNotExist()
    }

    @Test
    fun `day without class says so`() {
        show("light")

        composeRule.onNode(isSelectable() and hasText("5")).performClick()

        heading("Terça, 05/03").assertExists()
        composeRule.onNodeWithText("Sem aula").assertExists()
    }

    @Test
    fun `next week shows its own dates`() {
        show("next-week", day = today.plusDays(7))

        composeRule.onNodeWithText("11 – 17 mar").assertExists()
        heading("Segunda, 11/03").assertExists()
    }

    @Test
    fun `empty schedule is explained`() {
        show("empty", student.copy(classes = emptyList()))

        composeRule.onNodeWithText("Nenhuma aula no seu horário").assertExists()
    }

    @Test
    fun `offline keeps the saved classes`() {
        show("offline", update = UpdateState(sigError = SourceError.OFFLINE))

        composeRule.onNodeWithText("Tentar de novo", substring = true).assertExists()
        composeRule.onNodeWithText("3 aulas").assertExists()
    }

    @Test
    fun dark() = show("dark", isDark = true)

    @Test
    fun loading() = show("loading", NewStudent, update = UpdateState(isUpdating = true))

    @Test
    fun online() = show("online", day = today.plusDays(5))

    @Test
    @Config(qualifiers = "w360dp-h926dp-xhdpi")
    fun narrowWithLargeText() = show("narrow-large-text", day = null, fontScale = 1.5f)

    @Test
    fun `moment follows the clock only today`() {
        fun at(time: String, day: LocalDate = today) =
            calculus.momentOn(day, LocalDateTime.of(today, LocalTime.parse(time)))

        assertEquals(ClassMoment.Later, at("16:00"))
        assertEquals(ClassMoment.Soon(59), at("16:01"))
        assertEquals(ClassMoment.Now(0f, 100), at("17:00"))
        assertEquals(ClassMoment.Now(0.65f, 35), at("18:05"))
        assertEquals(ClassMoment.Past, at("18:40"))
        assertEquals(ClassMoment.Later, at("18:05", today.plusDays(7)))
        assertEquals(ClassMoment.Later, calculus.copy(room = "ANP-001").momentOn(today, today.atTime(18, 5)))
    }

    @Test
    fun `week range names both months when it crosses them`() {
        assertEquals("25 fev – 3 mar", LocalDate.of(2030, 2, 25).asWeekRange())
    }
}
