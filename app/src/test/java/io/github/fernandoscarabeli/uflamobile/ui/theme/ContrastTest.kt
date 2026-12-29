package io.github.fernandoscarabeli.uflamobile.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import org.junit.Assert.assertTrue
import org.junit.Test

private const val MIN_TEXT_CONTRAST = 4.5f

class ContrastTest {
    @Test
    fun `light theme text is readable`() = assertReadable(LightColors)

    @Test
    fun `dark theme text is readable`() = assertReadable(DarkColors)

    private fun assertReadable(colors: AppColors) = with(colors) {
        val pairs = mapOf(
            "text" to (text to background),
            "text on surface" to (text to surface),
            "secondary" to (secondaryText to background),
            "secondary on surface" to (secondaryText to surface),
            "secondary on current class" to (secondaryText to current),
            "secondary on navigation" to (secondaryText to navigation),
            "tertiary" to (tertiaryText to background),
            "tertiary on surface" to (tertiaryText to surface),
            "sign" to (onSign to sign),
            "sign secondary" to (onSignSecondary to sign),
            "accent" to (accent to background),
            "accent on surface" to (accent to surface),
            "accent on current class" to (accent to current),
            "pill" to (onPill to pill),
            "warning on surface" to (warning to surface),
            "warning background" to (warning to warningBackground),
            "error on surface" to (error to surface),
            "error on background" to (error to background),
            "error background" to (error to errorBackground),
            "text on error background" to (text to errorBackground),
            "secondary on error background" to (secondaryText to errorBackground),
            "inverse" to (onInverse to inverse),
            "inverse accent" to (inverseAccent to inverse)
        )
        val unreadable = pairs.mapValues { (_, pair) -> contrast(pair.first, pair.second) }
            .filterValues { it < MIN_TEXT_CONTRAST }
        assertTrue("Contraste baixo: $unreadable", unreadable.isEmpty())
    }

    private fun contrast(first: Color, second: Color): Float {
        val (dark, light) = listOf(first.luminance(), second.luminance()).sorted()
        return (light + 0.05f) / (dark + 0.05f)
    }
}
