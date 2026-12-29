package io.github.fernandoscarabeli.uflamobile.ui.profile

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.github.takahirom.roborazzi.ExperimentalRoborazziApi
import com.github.takahirom.roborazzi.captureScreenRoboImage
import io.github.fernandoscarabeli.uflamobile.data.SourceError
import io.github.fernandoscarabeli.uflamobile.data.StudentData
import io.github.fernandoscarabeli.uflamobile.data.local.ThemeChoice
import io.github.fernandoscarabeli.uflamobile.domain.Requirement
import io.github.fernandoscarabeli.uflamobile.notifications.NotificationKind
import io.github.fernandoscarabeli.uflamobile.ui.AppSettings
import io.github.fernandoscarabeli.uflamobile.ui.NewStudent
import io.github.fernandoscarabeli.uflamobile.ui.SampleNow
import io.github.fernandoscarabeli.uflamobile.ui.SampleStudent
import io.github.fernandoscarabeli.uflamobile.ui.UpdateState
import io.github.fernandoscarabeli.uflamobile.ui.components.AppTab
import io.github.fernandoscarabeli.uflamobile.ui.saveImage
import io.github.fernandoscarabeli.uflamobile.ui.showInApp
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w412dp-h1330dp-xhdpi")
class ProfileScreenTest {
    @get:Rule
    val composeRule = createComposeRule()

    private var signOuts = 0
    private var notifications by mutableStateOf(setOf(NotificationKind.NEWS))
    private var theme by mutableStateOf(ThemeChoice.SYSTEM)

    private fun show(
        student: StudentData = SampleStudent,
        update: UpdateState = UpdateState(),
        isDark: Boolean = false,
        fontScale: Float = 1f
    ) = composeRule.showInApp(AppTab.HOME, isDark, fontScale) {
        ProfileScreen(
            student,
            update,
            SampleNow.toLocalDate(),
            AppSettings(theme, notifications),
            ProfileActions(
                onBack = {},
                onRefresh = {},
                onTheme = { theme = it },
                onSetNotification = { kind, isOn ->
                    notifications = if (isOn) notifications + kind else notifications - kind
                },
                onSignOut = { signOuts++ }
            )
        )
    }

    private fun assertShows(vararg texts: String) =
        texts.forEach { composeRule.onNode(hasText(it, substring = true), useUnmergedTree = true).assertExists(it) }

    @Test
    fun `shows the student, the course and what is left`() {
        show()

        assertShows("Ana de Exemplo", "6º período", "Matrícula 203010001", "57%", "1.768 h", "340 h", "952 h", "2032/2")
        assertShows("816 h", "136 h", "de 7", "78,0", "74,3")
        composeRule.saveImage("profile-light")
    }

    @Test
    fun dark() {
        show(isDark = true)
        composeRule.saveImage("profile-dark")
    }

    @Test
    fun `everything left is already in progress`() {
        val progress = SampleStudent.progress!!.copy(electiveGroups = listOf(Requirement("Computação", 0, 408, 340)))
        show(SampleStudent.copy(progress = progress))

        composeRule.onNodeWithText("Computação").assertExists()
        // Na legenda do curso e na linha da eletiva.
        composeRule.onAllNodesWithText("Cursando", useUnmergedTree = true).fetchSemanticsNodes().let {
            assertEquals(2, it.size)
        }
    }

    @Test
    fun `theme follows the phone until the student chooses`() {
        show()
        composeRule.onNodeWithText("Auto").assertIsSelected()

        composeRule.onNodeWithText("Escuro").performScrollTo().performClick()

        composeRule.onNodeWithText("Escuro").assertIsSelected()
        assertEquals(ThemeChoice.DARK, theme)
    }

    @Test
    fun `turns each notification on and off`() {
        show()

        composeRule.onNodeWithText("Novidades").performScrollTo().assertIsOn().performClick().assertIsOff()
        composeRule.onNodeWithText("Lembretes").performScrollTo().assertIsOff().performClick().assertIsOn()

        assertEquals(setOf(NotificationKind.REMINDERS), notifications)
    }

    @Test
    fun loading() {
        show(NewStudent, UpdateState(isUpdating = true))
        assertShows("Meu perfil", "Atualizando…", "Sair")
        composeRule.saveImage("profile-loading")
    }

    @Test
    fun `offline keeps the saved data`() {
        show(update = UpdateState(sigError = SourceError.OFFLINE, moodleError = SourceError.OFFLINE))
        assertShows("Sem conexão com o SIG", "Ana de Exemplo")
        composeRule.saveImage("profile-offline")
    }

    @Test
    fun `without course data it still lets the student sign out`() {
        show(SampleStudent.copy(progress = null))
        assertShows("Sem dados do curso ainda", "Sair")
    }

    @Test
    @Config(qualifiers = "w360dp-h1900dp-xhdpi")
    fun narrowWithLargeText() {
        show(fontScale = 1.5f)
        composeRule.saveImage("profile-narrow-large-text")
    }

    @OptIn(ExperimentalRoborazziApi::class)
    @Test
    @Config(qualifiers = "w412dp-h926dp-xhdpi")
    fun `sign out asks first`() {
        show()

        composeRule.onNodeWithText("Sair").performScrollTo().performClick()
        composeRule.waitForIdle()
        captureScreenRoboImage("build/screen-images/profile-sign-out.png")
        composeRule.onNodeWithText("Cancelar").performClick()
        composeRule.onNodeWithText("Sair do app?").assertDoesNotExist()
        assertEquals(0, signOuts)

        composeRule.onNodeWithText("Sair").performClick()
        composeRule.onAllNodesWithText("Sair")[1].performClick()
        assertEquals(1, signOuts)
        composeRule.onNodeWithText("Sair do app?").assertDoesNotExist()
    }
}
