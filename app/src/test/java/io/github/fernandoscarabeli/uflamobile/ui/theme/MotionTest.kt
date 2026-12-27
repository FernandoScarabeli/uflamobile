package io.github.fernandoscarabeli.uflamobile.ui.theme

import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.v2.createComposeRule
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class MotionTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `bars fill only the first time a screen opens`() {
        var fill = { -1f }
        val restoration = StateRestorationTester(composeRule)
        composeRule.mainClock.autoAdvance = false
        restoration.setContent { fill = rememberFirstFill() }

        composeRule.mainClock.advanceTimeBy(AppMotion.GRADE_BAR_MILLIS / 4L)
        assertTrue("A barra devia estar enchendo: ${fill()}", fill() > 0f && fill() < 1f)
        composeRule.mainClock.autoAdvance = true
        composeRule.waitForIdle()
        assertEquals(1f, fill())

        composeRule.mainClock.autoAdvance = false
        restoration.emulateSavedInstanceStateRestore()
        assertEquals(1f, fill())
    }
}
