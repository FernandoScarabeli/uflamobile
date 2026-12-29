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
    fun `sign tells how long until the class`() {
        val times = mapOf(
            "2030-03-04T15:20" to "em 2 dias",
            "2030-03-05T15:20" to "amanhã",
            "2030-03-06T15:20" to "hoje",
            "2030-03-06T16:45" to "em 15 min",
            "2030-03-06T18:05" to "35 min"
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
        assertShows("Sua aula agora", "Até 18:40")
    }

    @Test
    fun `sign has the code, the class group, the place and when it ends`() {
        show()

        assertShows("ABC101", "Turma 10A", "Pavilhão 2, 1º andar", "17:00", "Qua, até 18:40")
        composeRule.onNodeWithText("Sem aulas à vista").assertDoesNotExist()
    }

    @Test
    fun `without classes the beach takes the place of the sign`() {
        show(SampleStudent.copy(classes = emptyList()))

        assertShows("Sem aulas à vista", "Aproveite o descanso")
        composeRule.onNodeWithText("Sua próxima aula").assertDoesNotExist()
    }

    @Test
    fun `schedule that was never read does not mean there are no classes`() {
        show(NewStudent, UpdateState(sigError = SourceError.OFFLINE))

        composeRule.onNodeWithText("Sem aulas à vista").assertDoesNotExist()
    }

    @Test
    fun `everything leads to its screen`() {
        show()

        composeRule.onNodeWithContentDescription("Meu perfil").performClick()
        composeRule.onNodeWithText("PV2-107").performClick()
        composeRule.onNodeWithText("Marcar falta").performClick()
        composeRule.onNodeWithText("Nova atividade").performClick()
        composeRule.onNodeWithText("Ver todas").assertHeightIsAtLeast(48.dp).performScrollTo().performClick()

        assertEquals(listOf("perfil", "aulas 2030-03-06", "marcar falta", "nova atividade", "atividades"), events)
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

        assertShows("Oi, Ana", "Atualizando…")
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
    onSchedule = { events += "aulas $it" },
    onActivities = { events += "atividades" },
    onActivity = { events += it.title },
    onRestaurant = { events += "ru" },
    onMarkAbsence = { events += "marcar falta" },
    onAddActivity = { events += "nova atividade" },
    onProfile = { events += "perfil" }
)
