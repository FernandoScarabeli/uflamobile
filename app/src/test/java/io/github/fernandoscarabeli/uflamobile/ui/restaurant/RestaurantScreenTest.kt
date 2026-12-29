package io.github.fernandoscarabeli.uflamobile.ui.restaurant

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isSelectable
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import io.github.fernandoscarabeli.uflamobile.data.SourceError
import io.github.fernandoscarabeli.uflamobile.data.StudentData
import io.github.fernandoscarabeli.uflamobile.domain.MealKind
import io.github.fernandoscarabeli.uflamobile.ui.NewStudent
import io.github.fernandoscarabeli.uflamobile.ui.SampleNow
import io.github.fernandoscarabeli.uflamobile.ui.SampleStudent
import io.github.fernandoscarabeli.uflamobile.ui.UpdateState
import io.github.fernandoscarabeli.uflamobile.ui.components.AppTab
import io.github.fernandoscarabeli.uflamobile.ui.saveImage
import io.github.fernandoscarabeli.uflamobile.ui.showInApp
import java.time.LocalDate
import java.time.LocalDateTime
import org.junit.Assert.assertEquals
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
class RestaurantScreenTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val events = mutableListOf<String>()
    private val today: LocalDate = SampleNow.toLocalDate()
    private val morning = today.atTime(10, 0)

    private fun show(
        student: StudentData = SampleStudent,
        update: UpdateState = UpdateState(),
        now: LocalDateTime = morning,
        day: LocalDate? = null,
        kind: MealKind? = null,
        isDark: Boolean = false,
        fontScale: Float = 1f
    ) = composeRule.showInApp(AppTab.RESTAURANT, isDark, fontScale) {
        var chosenDay by remember { mutableStateOf(day) }
        var chosenKind by remember { mutableStateOf(kind) }
        val actions = RestaurantActions(
            onRefresh = { events += "atualizar" },
            onDay = { chosenDay = it },
            onMeal = { chosenKind = it },
            onShowWeek = { events += "semana $it" },
            onBuyCredits = { events += "comprar" }
        )
        RestaurantScreen(student, update, now, chosenDay, chosenKind, actions)
    }

    private fun option(name: String) = composeRule.onNode(isSelectable() and hasText(name))

    @Test
    fun `opens on the next meal and changes to the other`() {
        show(now = SampleNow)
        option("Jantar").assertIsSelected()
        composeRule.onNodeWithText("Polenta cremosa", substring = true).assertExists()

        option("Almoço").performClick()
        composeRule.onNodeWithText("Purê de abóbora", substring = true).assertExists()
        composeRule.onNodeWithText("Vegetariano e vegano", substring = true).assertExists()
        assertEquals(emptyList<String>(), events)
    }

    @Test
    fun `opens on the meal of the notification`() {
        show(day = today, kind = MealKind.DINNER)

        option("Jantar").assertIsSelected()
    }

    @Test
    fun `asks for another week and buys in the browser`() {
        show()
        composeRule.onNodeWithContentDescription("Próxima semana").performClick()
        composeRule.onNodeWithText("Comprar").performClick()

        assertEquals(listOf("semana ${today.plusWeeks(1)}", "comprar"), events)
    }

    @Test
    fun lunch() {
        show()
        composeRule.saveImage("restaurant-lunch")
    }

    @Test
    fun dinnerDark() {
        show(now = SampleNow, isDark = true)
        composeRule.saveImage("restaurant-dinner-dark")
    }

    @Test
    fun onlyLunch() {
        show(day = today.plusDays(1))
        composeRule.saveImage("restaurant-only-lunch")
    }

    @Test
    fun empty() {
        show(day = today.plusDays(2))
        composeRule.onNodeWithText("Sem cardápio neste dia").assertExists()
        composeRule.saveImage("restaurant-empty")
    }

    @Test
    fun offline() {
        show(update = UpdateState(sigError = SourceError.OFFLINE, restaurantError = SourceError.OFFLINE))
        composeRule.onNodeWithText("Tentar de novo").performClick()
        assertEquals(listOf("atualizar"), events)
        composeRule.saveImage("restaurant-offline")
    }

    @Test
    fun loading() {
        show(NewStudent, UpdateState(isUpdating = true))
        composeRule.saveImage("restaurant-loading")
    }

    @Test
    @Config(qualifiers = "w360dp-h1300dp-xhdpi")
    fun narrowWithLargeText() {
        show(now = SampleNow, fontScale = 1.5f)
        composeRule.saveImage("restaurant-narrow-large-text")
    }
}
