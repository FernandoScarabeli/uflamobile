package io.github.fernandoscarabeli.uflamobile.ui.home

import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.dp
import io.github.fernandoscarabeli.uflamobile.data.SourceError
import io.github.fernandoscarabeli.uflamobile.data.StudentData
import io.github.fernandoscarabeli.uflamobile.ui.NewStudent
import io.github.fernandoscarabeli.uflamobile.ui.SampleNow
import io.github.fernandoscarabeli.uflamobile.ui.SampleStudent
import io.github.fernandoscarabeli.uflamobile.ui.UpdateState
import io.github.fernandoscarabeli.uflamobile.ui.theme.AppTheme
import java.time.LocalDateTime
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w412dp-h926dp")
class HomeScreenTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val events = mutableListOf<String>()

    private fun show(
        student: StudentData = SampleStudent,
        update: UpdateState = UpdateState(),
        now: LocalDateTime = SampleNow
    ) = composeRule.setContent { AppTheme { HomeScreen(student, update, now, recordingActions(events)) } }

    private fun assertShows(vararg texts: String) = texts.forEach { composeRule.onNodeWithText(it).assertExists() }

    @Test
    fun `sign out asks first`() {
        show()

        composeRule.onNodeWithContentDescription("Sair").performClick()
        composeRule.onNodeWithText("Cancelar").performClick()
        assertEquals(emptyList<String>(), events)

        composeRule.onNodeWithContentDescription("Sair").performClick()
        composeRule.onNodeWithText("Sair").performClick()
        assertEquals(listOf("sair"), events)
        composeRule.onNodeWithText("Sair do app?").assertDoesNotExist()
    }

    @Test
    fun `sign tells how long until the class`() {
        val times = mapOf(
            "2030-03-04T15:20" to "Em 2 dias",
            "2030-03-05T15:20" to "Amanhã",
            "2030-03-06T15:20" to "Hoje",
            "2030-03-06T16:45" to "Em 15 min",
            "2030-03-06T18:05" to "Acaba em 35 min"
        )
        val shown = mutableStateOf(SampleNow)
        composeRule.setContent {
            AppTheme {
                HomeScreen(SampleStudent.withoutActivities(), UpdateState(), shown.value, recordingActions(events))
            }
        }

        for ((time, text) in times) {
            shown.value = LocalDateTime.parse(time)
            assertShows(text)
        }
    }

    @Test
    fun `everything leads to its screen`() {
        show()

        composeRule.onNodeWithText("PV2-107").performClick()
        composeRule.onNodeWithText("Notas").performClick()
        composeRule.onNodeWithText("Faltas").performClick()
        composeRule.onNodeWithText("ABC102").performScrollTo().performClick()
        composeRule.onNodeWithText("Ver todas").assertHeightIsAtLeast(48.dp).performScrollTo().performClick()

        assertEquals(listOf("aulas 2030-03-06", "notas", "faltas", "ABC102", "atividades"), events)
    }

    @Test
    fun `offline keeps the saved data and offers a retry`() {
        show(update = UpdateState(sigError = SourceError.OFFLINE, moodleError = SourceError.OFFLINE))

        assertShows("PV2-107", "Sem conexão com o SIG e o Campus Virtual")
        composeRule.onNodeWithText("Tentar de novo").performClick()

        assertEquals(listOf("atualizar"), events)
    }

    @Test
    fun `each site shows its own problem`() {
        show(update = UpdateState(sigError = SourceError.UNAVAILABLE, moodleError = SourceError.REJECTED))

        assertShows("SIG fora do ar", "Campus Virtual recusou o login")
    }

    @Test
    fun `first update shows only the frame of the screen`() {
        show(NewStudent, UpdateState(isUpdating = true))

        assertShows("Oi, Ana", "Seg, 4 mar · Atualizando…")
        composeRule.onNodeWithContentDescription("Atualizar").assertIsNotEnabled()
        composeRule.onNodeWithText("Atividades").assertDoesNotExist()
    }

    @Test
    fun `student without subjects sees why the screen is empty`() {
        show(NewStudent.copy(sigUpdatedAt = SampleStudent.sigUpdatedAt))

        assertShows("Nenhuma matéria neste período")
    }
}

private fun StudentData.withoutActivities() = copy(activities = activities.copy(active = emptyList()))

fun recordingActions(events: MutableList<String>) = HomeActions(
    onRefresh = { events += "atualizar" },
    onSignOut = { events += "sair" },
    onGrades = { events += "notas" },
    onSchedule = { events += "aulas ${it ?: "hoje"}" },
    onActivities = { events += "atividades" },
    onActivity = { events += it.title },
    onAbsences = { events += "faltas" },
    onSubject = { events += it }
)
