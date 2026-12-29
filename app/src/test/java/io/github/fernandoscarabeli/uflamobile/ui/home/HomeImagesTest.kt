package io.github.fernandoscarabeli.uflamobile.ui.home

import androidx.compose.ui.test.junit4.v2.createComposeRule
import io.github.fernandoscarabeli.uflamobile.data.SourceError
import io.github.fernandoscarabeli.uflamobile.data.StudentData
import io.github.fernandoscarabeli.uflamobile.ui.NewStudent
import io.github.fernandoscarabeli.uflamobile.ui.SampleNow
import io.github.fernandoscarabeli.uflamobile.ui.SampleStudent
import io.github.fernandoscarabeli.uflamobile.ui.UpdateState
import io.github.fernandoscarabeli.uflamobile.ui.components.AppTab
import io.github.fernandoscarabeli.uflamobile.ui.saveImage
import io.github.fernandoscarabeli.uflamobile.ui.showInApp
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
    fun noClasses() = capture("no-classes", SampleStudent.copy(classes = emptyList()))

    @Test
    fun noClassesDark() = capture("no-classes-dark", SampleStudent.copy(classes = emptyList()), isDark = true)

    @Test
    fun longName() = capture("long-name", now = LocalDateTime.parse("2030-03-07T15:20"))

    @Test
    fun empty() = capture("empty", NewStudent.copy(sigUpdatedAt = SampleStudent.sigUpdatedAt))

    @Test
    @Config(qualifiers = "w360dp-h1300dp-xhdpi")
    fun narrowWithLargeText() = capture("narrow-large-text", fontScale = 1.5f)

    private fun show(
        student: StudentData,
        update: UpdateState,
        now: LocalDateTime,
        isDark: Boolean = false,
        fontScale: Float = 1f
    ) = composeRule.showInApp(AppTab.HOME, isDark, fontScale) {
        HomeScreen(student, update, now, recordingActions(mutableListOf()))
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
        composeRule.saveImage("home-$name")
    }
}
