package io.github.fernandoscarabeli.uflamobile.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf

private val LocalColors = staticCompositionLocalOf { LightColors }

object AppTheme {
    val colors: AppColors
        @Composable @ReadOnlyComposable
        get() = LocalColors.current
}

@Composable
fun AppTheme(darkTheme: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit) {
    val colors = if (darkTheme) DarkColors else LightColors
    CompositionLocalProvider(LocalColors provides colors) {
        MaterialTheme(colorScheme = colors.toMaterial(darkTheme), content = content)
    }
}

/** Pros componentes prontos do Material, como painel e seletor de data, seguirem as mesmas cores. */
private fun AppColors.toMaterial(darkTheme: Boolean) = (if (darkTheme) darkColorScheme() else lightColorScheme()).copy(
    primary = accent,
    onPrimary = if (darkTheme) inverseAccent else onSign,
    primaryContainer = pill,
    onPrimaryContainer = onPill,
    secondaryContainer = pill,
    onSecondaryContainer = onPill,
    background = background,
    onBackground = text,
    surface = surface,
    // Sem isso, os diálogos ganham um tom lilás por cima da cor.
    surfaceTint = surface,
    onSurface = text,
    onSurfaceVariant = secondaryText,
    surfaceContainerLow = surface,
    surfaceContainer = surface,
    surfaceContainerHigh = surface,
    surfaceContainerHighest = background,
    outline = strongBorder,
    outlineVariant = border,
    error = error,
    errorContainer = errorBackground,
    onErrorContainer = error,
    inverseSurface = inverse,
    inverseOnSurface = onInverse,
    inversePrimary = inverseAccent
)
