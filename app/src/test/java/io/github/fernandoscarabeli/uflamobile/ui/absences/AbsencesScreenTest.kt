package io.github.fernandoscarabeli.uflamobile.ui.absences

import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.assertHasNoClickAction
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import io.github.fernandoscarabeli.uflamobile.data.SourceError
import io.github.fernandoscarabeli.uflamobile.data.StudentData
import io.github.fernandoscarabeli.uflamobile.domain.Assessment
import io.github.fernandoscarabeli.uflamobile.domain.Subject
import io.github.fernandoscarabeli.uflamobile.ui.NewStudent
import io.github.fernandoscarabeli.uflamobile.ui.SampleNow
import io.github.fernandoscarabeli.uflamobile.ui.SampleStudent
import io.github.fernandoscarabeli.uflamobile.ui.UpdateState
import io.github.fernandoscarabeli.uflamobile.ui.components.AppTab
import io.github.fernandoscarabeli.uflamobile.ui.saveImage
import io.github.fernandoscarabeli.uflamobile.ui.showInApp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w412dp-h1063dp-xhdpi")
class AbsencesScreenTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val events = mutableListOf<String>()
    private val today = SampleNow.toLocalDate()

    private fun subject(name: String, credits: Int?, daysInSig: Int) = Subject(
        name,
        name,
        name,
        "10A",
        credits,
        assessments = listOf(
            Assessment("Prova 1", 50.0, 80.0, absentClassHours = daysInSig * 2, sigDate = today.minusDays(30))
        )
    )

    /** Fora de ordem, pra conferir que as críticas sobem. */
    private val student = SampleStudent.copy(
        subjects = listOf(
            subject("Sistemas Distribuídos", 4, 0),
            subject("Grafos e suas Aplicações", 6, 5),
            subject("Manutenção de Software", 2, 1),
            subject("Práticas de Programação Orientada a Objetos", 4, 8),
            subject("Gestão de Projetos", 2, 5),
            subject("Optativa", null, 1)
        ),
        markedAbsences = mapOf("Manutenção de Software" to setOf(today, today.minusDays(7)))
    )

    private fun show(
        student: StudentData = this.student,
        isDark: Boolean = false,
        fontScale: Float = 1f,
        update: UpdateState = UpdateState()
    ) = composeRule.showInApp(AppTab.ABSENCES, isDark, fontScale) {
        AbsencesScreen(
            student,
            update,
            today,
            AbsencesActions(
                onRefresh = { events += "atualizar" },
                onMark = { events += "marcar" },
                onUnmark = { id, day -> events += "$id $day" }
            )
        )
    }

    private fun row(name: String) = composeRule.onNode(hasText(name))

    private fun assertRow(vararg texts: String) =
        composeRule.onNode(texts.map { hasText(it) }.reduce { all, text -> all and text }).assertExists()

    @Test
    fun `each subject has its own limit and warning`() {
        show()

        assertRow("Gestão de Projetos", "5", "/ 4 dias", "Passou do limite", "2 créditos")
        assertRow("Práticas de Programação Orientada a Objetos", "8", "/ 8 dias", "Não pode mais faltar")
        assertRow("Manutenção de Software", "3", "/ 4 dias", "Pode faltar mais 1 dia")
        assertRow("Grafos e suas Aplicações", "5", "/ 12 dias", "Pode faltar mais 7 dias", "6 créditos")
        assertRow("Optativa", "1", "dia", "Limite não encontrado no SIG")
        composeRule.saveImage("absences-light")
    }

    @Test
    fun `the most critical come first`() {
        show()

        val tops = listOf(
            "Gestão de Projetos",
            "Práticas de Programação Orientada a Objetos",
            "Manutenção de Software",
            "Sistemas Distribuídos",
            "Grafos e suas Aplicações"
        ).map { row(it).getUnclippedBoundsInRoot().top.value }
        assertTrue("$tops", tops == tops.sorted())
    }

    @Test
    fun `opens to show where the absences came from and unmarks a day`() {
        show(isDark = true)
        composeRule.onNodeWithText("No SIG: 1 dia").assertDoesNotExist()

        row("Manutenção de Software").performClick()
        composeRule.onNodeWithText("No SIG: 1 dia").assertExists()
        composeRule.saveImage("absences-open-dark")
        composeRule.onNodeWithText("Seg 25/02").performClick()
        assertEquals(listOf("Manutenção de Software 2030-02-25"), events)

        row("Manutenção de Software").performClick()
        composeRule.onNodeWithText("Seg 25/02").assertDoesNotExist()
    }

    @Test
    fun `subject without absences has nothing to open`() {
        show()

        row("Sistemas Distribuídos").assertHasNoClickAction()
        row("Grafos e suas Aplicações").assertHasClickAction()
    }

    @Test
    fun `buttons lead to their actions`() {
        show()

        composeRule.onNode(hasText("Marcar falta") and hasClickAction()).performClick()
        composeRule.onNodeWithContentDescription("Atualizar").performClick()

        assertEquals(listOf("marcar", "atualizar"), events)
    }

    @Test
    fun `without subjects it says why and has nothing to mark`() {
        show(NewStudent, update = UpdateState(sigError = SourceError.OFFLINE))

        composeRule.onNodeWithText("Sem dados do SIG ainda").assertExists()
        composeRule.onNodeWithText("Marcar falta").assertDoesNotExist()
    }

    @Test
    fun `first update shows only the frame of the screen`() {
        show(NewStudent, update = UpdateState(isUpdating = true))

        composeRule.onNodeWithText("Atualizando…").assertExists()
        composeRule.onNodeWithText("Sem dados do SIG ainda").assertDoesNotExist()
    }

    @Test
    @Config(qualifiers = "w360dp-h640dp-xhdpi")
    fun narrowWithLargeText() {
        show(fontScale = 1.5f)
        composeRule.saveImage("absences-narrow-large-text")
        row("Optativa").performScrollTo()
    }
}
