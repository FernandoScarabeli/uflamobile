package io.github.fernandoscarabeli.uflamobile.ui.login

import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performImeAction
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.unit.dp
import io.github.fernandoscarabeli.uflamobile.ui.theme.AppTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w412dp-h926dp")
class LoginScreenTest {
    @get:Rule
    val composeRule = createComposeRule()

    private var attempts = 0

    private fun show(state: LoginState = LoginState(), username: String = "", password: String = "") =
        composeRule.setContent {
            AppTheme { LoginContent(state, TextFieldState(username), TextFieldState(password), { attempts++ }) }
        }

    @Test
    fun `enter unlocks when both fields are filled`() {
        show()
        composeRule.onNodeWithText("Entrar").assertIsNotEnabled()

        composeRule.onNodeWithContentDescription("Usuário").performTextInput("ana.exemplo")
        composeRule.onNodeWithText("Entrar").assertIsNotEnabled()
        composeRule.onNodeWithContentDescription("Senha").performTextInput("exemplo")

        composeRule.onNodeWithText("Entrar").assertIsEnabled().performClick()
        composeRule.onNodeWithContentDescription("Senha").performImeAction()
        assertEquals(2, attempts)
    }

    @Test
    fun `password can be shown and hidden`() {
        show(password = "exemplo")

        composeRule.onNodeWithContentDescription("Mostrar senha").assertHeightIsAtLeast(48.dp).performClick()
        composeRule.onNodeWithContentDescription("Esconder senha").performClick()

        composeRule.onNodeWithContentDescription("Mostrar senha").assertIsDisplayed()
    }

    @Test
    fun `nothing can be touched while signing in`() {
        show(LoginState(isSigningIn = true), "ana.exemplo", "exemplo")

        composeRule.onNodeWithText("Entrando…").assertIsNotEnabled()
        composeRule.onNodeWithContentDescription("Usuário").assertIsNotEnabled()
        composeRule.onNodeWithContentDescription("Senha").assertIsNotEnabled()
        composeRule.onNodeWithText("É o login da UFLA?").assertIsNotEnabled()
    }

    @Test
    fun `site down can be retried without blaming the password`() {
        show(LoginState(problem = LoginProblem.UNAVAILABLE), "ana.exemplo", "exemplo")

        composeRule.onNodeWithText("Usuário ou senha incorretos").assertDoesNotExist()
        composeRule.onNodeWithText("SIG fora do ar").assertIsDisplayed()
        composeRule.onNodeWithText("Tentar de novo").performClick()

        assertEquals(1, attempts)
    }

    @Test
    fun `expired session goes straight to the password`() {
        show(LoginState(isSessionExpired = true), "ana.exemplo")

        composeRule.onNodeWithText("Sessão expirada").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Senha").assertIsFocused()
    }

    @Test
    fun `help opens the privacy summary and closes it`() {
        show()

        composeRule.onNodeWithText("É o login da UFLA?").assertHeightIsAtLeast(48.dp).performClick()
        composeRule.onNodeWithText("Sua senha fica no seu celular").assertExists()
        composeRule.onNodeWithText("Entendi").performClick()

        composeRule.onNodeWithText("Sim, o mesmo do SIG").assertDoesNotExist()
    }
}
