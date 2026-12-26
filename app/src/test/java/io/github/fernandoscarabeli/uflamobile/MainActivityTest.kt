package io.github.fernandoscarabeli.uflamobile

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class MainActivityTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @OptIn(ExperimentalTestApi::class)
    @Test
    fun `opens on the login when nobody has signed in`() {
        // Os dados salvos são lidos fora da linha principal.
        composeRule.waitUntilAtLeastOneExists(hasContentDescription("Usuário"), timeoutMillis = 10_000)
    }
}
