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
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w412dp-h926dp")
class StudentAppTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Before
    fun setUp() = composeRule.setContent { AppTheme { StudentApp(SampleStudent, UpdateState(), {}, {}) } }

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
}
