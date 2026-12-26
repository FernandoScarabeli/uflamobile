package io.github.fernandoscarabeli.uflamobile.ui.grades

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
import io.github.fernandoscarabeli.uflamobile.ui.subject.SubjectActions
import io.github.fernandoscarabeli.uflamobile.ui.subject.SubjectScreen
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w412dp-h926dp-xhdpi")
class GradesImagesTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun light() = grades("light")

    @Test
    fun dark() = grades("dark", isDark = true)

    @Test
    fun loading() = grades("loading", NewStudent, UpdateState(isUpdating = true))

    @Test
    fun offline() = grades("offline", update = UpdateState(sigError = SourceError.OFFLINE))

    @Test
    @Config(qualifiers = "w412dp-h1330dp-xhdpi")
    fun subjectLight() = subject("light", index = 0)

    @Test
    @Config(qualifiers = "w412dp-h1330dp-xhdpi")
    fun subjectDark() = subject("dark", index = 0, isDark = true)

    @Test
    @Config(qualifiers = "w412dp-h1330dp-xhdpi")
    fun subjectPassed() = subject("passed", index = 2)

    @Test
    @Config(qualifiers = "w360dp-h1700dp-xhdpi")
    fun subjectNarrowWithLargeText() = subject("narrow-large-text", index = 0, fontScale = 1.5f)

    private fun grades(
        name: String,
        student: StudentData = Student,
        update: UpdateState = UpdateState(),
        isDark: Boolean = false
    ) {
        composeRule.showInApp(AppTab.GRADES, isDark) { GradesScreen(student, update, Today, {}, {}) }
        composeRule.saveImage("grades-$name")
    }

    private fun subject(name: String, index: Int, isDark: Boolean = false, fontScale: Float = 1f) {
        composeRule.showInApp(AppTab.GRADES, isDark, fontScale) {
            SubjectScreen(Student, Student.subjects[index], SampleNow, SubjectActions({}, {}, {}, {}))
        }
        composeRule.saveImage("subject-$name")
    }

    private companion object {
        val Today = SampleNow.toLocalDate()

        /** Falta uma prova na primeira matéria, e a última nota dela acabou de sair. */
        val Student: StudentData = SampleStudent.copy(
            subjects = SampleStudent.subjects.mapIndexed { index, subject ->
                if (index > 0) return@mapIndexed subject
                val grades = listOf(70.0, 61.0, 42.0, null)
                subject.copy(
                    assessments = subject.assessments.zip(grades) { assessment, grade ->
                        assessment.copy(
                            grade = grade,
                            gradeReleasedOn = Today.takeIf { assessment.name == "Prova 3" }
                        )
                    }
                )
            }
        )
    }
}
