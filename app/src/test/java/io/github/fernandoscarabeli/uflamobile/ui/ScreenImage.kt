package io.github.fernandoscarabeli.uflamobile.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.Density
import com.github.takahirom.roborazzi.captureRoboImage
import io.github.fernandoscarabeli.uflamobile.ui.components.AppNavigationBar
import io.github.fernandoscarabeli.uflamobile.ui.components.AppTab
import io.github.fernandoscarabeli.uflamobile.ui.theme.AppTheme

/** Mostra a tela com a barra de baixo, como no app. */
fun ComposeContentTestRule.showInApp(
    tab: AppTab,
    isDark: Boolean = false,
    fontScale: Float = 1f,
    screen: @Composable () -> Unit
) = setContent {
    CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density, fontScale)) {
        AppTheme(isDark) {
            Column(Modifier.background(AppTheme.colors.background)) {
                Column(Modifier.weight(1f).fillMaxWidth()) { screen() }
                AppNavigationBar(tab, {})
            }
        }
    }
}

/** Sai em `app/build/screen-images` com `./gradlew recordRoborazziDebug`. */
fun ComposeContentTestRule.saveImage(name: String) = onRoot().captureRoboImage("build/screen-images/$name.png")
