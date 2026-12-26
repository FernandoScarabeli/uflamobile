package io.github.fernandoscarabeli.uflamobile.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.Density
import com.github.takahirom.roborazzi.captureRoboImage
import io.github.fernandoscarabeli.uflamobile.ui.theme.AppTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.ParameterizedRobolectricTestRunner
import org.robolectric.ParameterizedRobolectricTestRunner.Parameters
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Desenha todos os componentes em claro, escuro e com letra grande.
 *
 * As imagens saem em `app/build/component-images` com `./gradlew recordRoborazziDebug`.
 */
@RunWith(ParameterizedRobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w412dp-h1700dp-xhdpi")
class ComponentImagesTest(private val variant: Variant) {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun grades() = capture("grades") { GradesGallery() }

    @Test
    fun agenda() = capture("agenda") { AgendaGallery() }

    @Test
    fun controls() = capture("controls") { ControlsGallery() }

    private fun capture(name: String, content: @Composable () -> Unit) {
        composeRule.setContent {
            val density = Density(LocalDensity.current.density, variant.fontScale)
            CompositionLocalProvider(LocalDensity provides density) {
                AppTheme(darkTheme = variant.isDark, content = content)
            }
        }
        composeRule.onRoot().captureRoboImage("build/component-images/$name-${variant.name.lowercase()}.png")
    }

    enum class Variant(val isDark: Boolean, val fontScale: Float) {
        LIGHT(false, 1f),
        DARK(true, 1f),
        LARGE_TEXT(false, 1.5f)
    }

    companion object {
        @JvmStatic
        @Parameters(name = "{0}")
        fun variants() = Variant.entries
    }
}
