package io.github.fernandoscarabeli.uflamobile.data.local

import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment

@RunWith(RobolectricTestRunner::class)
class ThemeSettingTest {
    @Test
    fun `follows the phone at first and remembers the choice`() {
        val context = RuntimeEnvironment.getApplication()
        assertEquals(ThemeChoice.SYSTEM, ThemeSetting(context).choice.value)

        ThemeSetting(context).choose(ThemeChoice.DARK)

        assertEquals(ThemeChoice.DARK, ThemeSetting(context).choice.value)
    }
}
