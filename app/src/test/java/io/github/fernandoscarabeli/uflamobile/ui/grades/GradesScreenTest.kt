package io.github.fernandoscarabeli.uflamobile.ui.grades

import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isSelectable
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import io.github.fernandoscarabeli.uflamobile.data.SourceError
import io.github.fernandoscarabeli.uflamobile.data.StudentData
import io.github.fernandoscarabeli.uflamobile.ui.NewStudent
import io.github.fernandoscarabeli.uflamobile.ui.SampleNow
import io.github.fernandoscarabeli.uflamobile.ui.SampleStudent
import io.github.fernandoscarabeli.uflamobile.ui.UpdateState
import io.github.fernandoscarabeli.uflamobile.ui.theme.AppTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w412dp-h926dp")
class GradesScreenTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val events = mutableListOf<String>()

    private fun show(student: StudentData = SampleStudent, update: UpdateState = UpdateState()) =
        composeRule.setContent {
            AppTheme {
                GradesScreen(student, update, SampleNow.toLocalDate(), { events += "atualizar" }, { events += it })
            }
        }

    private fun filter(name: String) = composeRule.onNode(isSelectable() and hasText(name))

    @Test
    fun `filter shows only its group`() {
        show()
        filter("Todas").assertIsSelected()

        filter("Passou").performClick()

        composeRule.onNodeWithText("ABC103").assertExists()
        composeRule.onNodeWithText("ABC101").assertDoesNotExist()
        composeRule.onNodeWithText("ABC104").assertDoesNotExist()
    }

    @Test
    fun `empty filter says so`() {
        show(SampleStudent.copy(subjects = SampleStudent.subjects.take(1)))

        filter("Sem nota").performClick()

        composeRule.onNodeWithText("Nenhuma matéria aqui").assertExists()
    }

    @Test
    fun `subject opens by its enrollment`() {
        show()

        composeRule.onNode(hasText("ABC104") and hasClickAction()).performScrollTo().performClick()

        assertEquals(listOf("ABC104"), events)
    }

    @Test
    fun `failed subject shows up in its own group`() {
        val failed = SampleStudent.subjects.first().copy(officialGrade = 41.0)
        show(SampleStudent.copy(subjects = listOf(failed)))

        composeRule.onNodeWithText("Não passou").assertExists()
    }

    @Test
    fun `first update without internet offers a retry`() {
        show(NewStudent, UpdateState(sigError = SourceError.OFFLINE))

        composeRule.onNodeWithText("Tentar de novo", substring = true).performClick()

        assertEquals(listOf("atualizar"), events)
    }
}
