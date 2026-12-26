package io.github.fernandoscarabeli.uflamobile.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

/** Cores do app por papel. Os componentes nunca usam cor solta. */
@Immutable
data class AppColors(
    val background: Color,
    val surface: Color,
    val navigation: Color,
    val skeleton: Color,
    val border: Color,
    val strongBorder: Color,
    val text: Color,
    val secondaryText: Color,
    val tertiaryText: Color,
    val sign: Color,
    val onSign: Color,
    val onSignSecondary: Color,
    /** Verde em texto, ícone e barra de quem passou. */
    val accent: Color,
    val pill: Color,
    val onPill: Color,
    /** Fundo da aula que está acontecendo. */
    val current: Color,
    val warning: Color,
    val warningBar: Color,
    /** Pontos que ainda dá pra ganhar. */
    val reachable: Color,
    val warningBackground: Color,
    val track: Color,
    val passingMark: Color,
    val error: Color,
    val errorBackground: Color,
    val inverse: Color,
    val onInverse: Color,
    val inverseAccent: Color
)

val LightColors = AppColors(
    background = Color(0xFFF3F3F0),
    surface = Color(0xFFFFFFFF),
    navigation = Color(0xFFFFFFFF),
    skeleton = Color(0xFFE7E8E3),
    border = Color(0xFFE2E3DE),
    strongBorder = Color(0xFFC9CBC4),
    text = Color(0xFF121412),
    secondaryText = Color(0xFF5C605B),
    tertiaryText = Color(0xFF6B6F69),
    sign = Color(0xFF0B6640),
    onSign = Color(0xFFFFFFFF),
    onSignSecondary = Color(0xFFCFE6D9),
    accent = Color(0xFF0B6640),
    pill = Color(0xFFD6EADD),
    onPill = Color(0xFF0B6640),
    current = Color(0xFFE3F0E8),
    warning = Color(0xFF9A5300),
    warningBar = Color(0xFFC26A00),
    reachable = Color(0xFFF3D9B6),
    warningBackground = Color(0xFFFBEEDC),
    track = Color(0xFFECEDE8),
    passingMark = Color(0xFF121412),
    error = Color(0xFFB3261E),
    errorBackground = Color(0xFFFBE4E1),
    inverse = Color(0xFF121412),
    onInverse = Color(0xFFFFFFFF),
    inverseAccent = Color(0xFF7FD9A8)
)

val DarkColors = AppColors(
    background = Color(0xFF1C1C1D),
    surface = Color(0xFF262627),
    navigation = Color(0xFF222223),
    skeleton = Color(0xFF343436),
    border = Color(0xFF343436),
    strongBorder = Color(0xFF4A4A4D),
    text = Color(0xFFEDEDED),
    secondaryText = Color(0xFFA6A6A8),
    tertiaryText = Color(0xFF8D8D90),
    sign = Color(0xFF11724A),
    onSign = Color(0xFFFFFFFF),
    onSignSecondary = Color(0xFFC7EAD6),
    accent = Color(0xFF7FD9A8),
    pill = Color(0xFF2B3F34),
    onPill = Color(0xFF8FE0B4),
    current = Color(0xFF233A2E),
    warning = Color(0xFFF0B35A),
    warningBar = Color(0xFFF0B35A),
    reachable = Color(0xFF5A4A33),
    warningBackground = Color(0xFF3A3122),
    track = Color(0xFF343436),
    passingMark = Color(0xFFEDEDED),
    error = Color(0xFFF2B8B5),
    errorBackground = Color(0xFF3A1F1D),
    inverse = Color(0xFFFFFFFF),
    onInverse = Color(0xFF121412),
    inverseAccent = Color(0xFF0B6640)
)
