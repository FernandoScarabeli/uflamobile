package io.github.fernandoscarabeli.uflamobile.ui.components

import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.runtime.Composable
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.unit.dp
import io.github.fernandoscarabeli.uflamobile.R
import io.github.fernandoscarabeli.uflamobile.domain.AbsenceCount
import io.github.fernandoscarabeli.uflamobile.ui.theme.AppTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class ComponentsTest {
    @get:Rule
    val composeRule = createComposeRule()

    private var clicks = 0

    private fun show(content: @Composable () -> Unit) = composeRule.setContent { AppTheme(content = content) }

    @Test
    fun `loading button ignores clicks`() {
        show { AppButton("Entrando…", { clicks++ }, isLoading = true) }

        composeRule.onNodeWithText("Entrando…").performClick()

        assertEquals(0, clicks)
    }

    @Test
    fun `selector tells which option was picked`() {
        var picked = 0
        show { SegmentedSelector(listOf("Todas", "Passou"), picked, { picked = it }) }

        composeRule.onNodeWithText("Todas").assertIsSelected().assertHeightIsAtLeast(48.dp)
        composeRule.onNodeWithText("Passou").performClick()

        assertEquals(1, picked)
    }

    @Test
    fun `failed refresh can be retried`() {
        show { RefreshStatus(RefreshState.Failed("Sem conexão com o SIG"), { clicks++ }) }

        composeRule.onNode(hasText("Tentar de novo")).assertHeightIsAtLeast(48.dp).performClick()

        assertEquals(1, clicks)
    }

    @Test
    fun `password field types into its state and is found by the label`() {
        val state = TextFieldState()
        show {
            AppTextField(state, "Senha", R.drawable.ic_alert, visibility = TextVisibility.SECRET_HIDDEN)
        }

        composeRule.onNodeWithContentDescription("Senha").performTextInput("exemplo")

        assertEquals("exemplo", state.text.toString())
    }

    @Test
    fun `absences without a known limit show only the total`() {
        show { AbsenceHeader(AbsenceCount(fromSig = 1, notInSig = 0, limit = null)) }

        composeRule.onNodeWithText("Faltas").assertTextContains("1").assertTextContains("dia")
    }
}
