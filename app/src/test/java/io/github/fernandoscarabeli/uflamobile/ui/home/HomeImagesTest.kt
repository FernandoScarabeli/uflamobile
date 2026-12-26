package io.github.fernandoscarabeli.uflamobile.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.Density
import com.github.takahirom.roborazzi.ExperimentalRoborazziApi
import com.github.takahirom.roborazzi.captureRoboImage
import com.github.takahirom.roborazzi.captureScreenRoboImage
import io.github.fernandoscarabeli.uflamobile.data.SourceError
import io.github.fernandoscarabeli.uflamobile.data.StudentData
import io.github.fernandoscarabeli.uflamobile.ui.NewStudent
import io.github.fernandoscarabeli.uflamobile.ui.SampleNow
import io.github.fernandoscarabeli.uflamobile.ui.SampleStudent
import io.github.fernandoscarabeli.uflamobile.ui.UpdateState
import io.github.fernandoscarabeli.uflamobile.ui.components.AppNavigationBar
import io.github.fernandoscarabeli.uflamobile.ui.components.AppTab
import io.github.fernandoscarabeli.uflamobile.ui.theme.AppTheme
import java.time.LocalDateTime
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** As imagens saem em `app/build/screen-images` com `./gradlew recordRoborazziDebug`. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w412dp-h1060dp-xhdpi")
class HomeImagesTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun light() = capture("light")

    @Test
    fun dark() = capture("dark", isDark = true)

    @Test
    fun loading() = capture("loading", NewStudent, UpdateState(isUpdating = true))

    @Test
    fun offline() = capture(
        "offline",
        update = UpdateState(sigError = SourceError.OFFLINE),
        now = SampleNow.plusHours(1)
    )

    @Test
    fun classNow() = capture("class-now", now = LocalDateTime.parse("2030-03-06T18:05"))

    @Test
    fun empty() = capture("empty", NewStudent.copy(sigUpdatedAt = SampleStudent.sigUpdatedAt))

    @Test
    @Config(qualifiers = "w360dp-h1300dp-xhdpi")
    fun narrowWithLargeText() = capture("narrow-large-text", fontScale = 1.5f)

    @OptIn(ExperimentalRoborazziApi::class)
    @Test
    fun signOut() {
        show(SampleStudent, UpdateState(), SampleNow)
        composeRule.onNodeWithContentDescription("Sair").performClick()
        composeRule.waitForIdle()
        captureScreenRoboImage("build/screen-images/home-sign-out.png")
    }

    private fun show(
        student: StudentData,
        update: UpdateState,
        now: LocalDateTime,
        isDark: Boolean = false,
        fontScale: Float = 1f
    ) = composeRule.setContent {
        CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density, fontScale)) {
            AppTheme(isDark) {
                Column(Modifier.background(AppTheme.colors.background)) {
                    Column(Modifier.weight(1f).fillMaxWidth()) {
                        HomeScreen(student, update, now, recordingActions(mutableListOf()))
                    }
                    AppNavigationBar(AppTab.HOME, {})
                }
            }
        }
    }

    private fun capture(
        name: String,
        student: StudentData = SampleStudent,
        update: UpdateState = UpdateState(),
        now: LocalDateTime = SampleNow,
        isDark: Boolean = false,
        fontScale: Float = 1f
    ) {
        show(student, update, now, isDark, fontScale)
        composeRule.onRoot().captureRoboImage("build/screen-images/home-$name.png")
    }
}
