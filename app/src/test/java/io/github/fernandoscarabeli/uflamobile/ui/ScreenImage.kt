package io.github.fernandoscarabeli.uflamobile.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.onRoot
import com.github.takahirom.roborazzi.captureRoboImage
import io.github.fernandoscarabeli.uflamobile.ui.components.AppNavigationBar
import io.github.fernandoscarabeli.uflamobile.ui.components.AppTab
import io.github.fernandoscarabeli.uflamobile.ui.theme.AppTheme
import org.robolectric.RuntimeEnvironment

/** Mostra a tela com a barra de baixo, como no app. */
fun ComposeContentTestRule.showInApp(
    tab: AppTab,
    isDark: Boolean = false,
    fontScale: Float = 1f,
    screen: @Composable () -> Unit
) {
    useFontScale(fontScale)
    setContent {
        AppTheme(isDark) {
            Column(Modifier.background(AppTheme.colors.background)) {
                Column(Modifier.weight(1f).fillMaxWidth()) { screen() }
                AppNavigationBar(tab, {})
            }
        }
    }
}

/** Muda a letra do aparelho, e não só a da tela, pra valer também nas folhas e nos diálogos. */
fun useFontScale(fontScale: Float) = RuntimeEnvironment.setFontScale(fontScale)

/** Sai em `app/build/screen-images` com `./gradlew recordRoborazziDebug`. */
fun ComposeContentTestRule.saveImage(name: String) = onRoot().captureRoboImage("build/screen-images/$name.png")
