package io.github.fernandoscarabeli.uflamobile.ui.login

import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.Density
import com.github.takahirom.roborazzi.captureRoboImage
import io.github.fernandoscarabeli.uflamobile.ui.theme.AppTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** As imagens saem em `app/build/screen-images` com `./gradlew recordRoborazziDebug`. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w412dp-h926dp-xhdpi")
class LoginImagesTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun empty() = capture("empty", LoginState(), username = "", password = "")

    @Test
    fun signingIn() = capture("signing-in", LoginState(isSigningIn = true))

    @Test
    fun rejected() = capture("rejected", LoginState(problem = LoginProblem.REJECTED))

    @Test
    fun offline() = capture("offline", LoginState(problem = LoginProblem.OFFLINE))

    @Test
    fun expired() = capture("expired", LoginState(isSessionExpired = true), password = "")

    @Test
    fun dark() = capture("dark", LoginState(problem = LoginProblem.UNAVAILABLE), isDark = true)

    @Test
    @Config(qualifiers = "w360dp-h640dp-xhdpi")
    fun smallWithLargeText() =
        capture("small-large-text", LoginState(problem = LoginProblem.REJECTED), fontScale = 1.5f)

    @Test
    @Config(qualifiers = "w800dp-h1280dp-mdpi")
    fun tablet() = capture("tablet", LoginState())

    @Test
    @Config(qualifiers = "w800dp-h360dp-land-xhdpi")
    fun landscape() = capture("landscape", LoginState())

    @Test
    @Config(qualifiers = "w380dp-h340dp-xhdpi")
    fun privacy() {
        composeRule.setContent { AppTheme { PrivacyCard(onClose = {}) } }
        composeRule.onRoot().captureRoboImage("build/screen-images/login-privacy.png")
    }

    private fun capture(
        name: String,
        state: LoginState,
        username: String = "ana.exemplo",
        password: String = "exemplo",
        isDark: Boolean = false,
        fontScale: Float = 1f
    ) {
        composeRule.setContent {
            CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density, fontScale)) {
                AppTheme(isDark) { LoginContent(state, TextFieldState(username), TextFieldState(password), {}) }
            }
        }
        composeRule.onRoot().captureRoboImage("build/screen-images/login-$name.png")
    }
}
