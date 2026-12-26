@file:OptIn(ExperimentalTextApi::class)

package io.github.fernandoscarabeli.uflamobile.ui.theme

import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp
import io.github.fernandoscarabeli.uflamobile.R

private fun overpass(weight: FontWeight) =
    Font(R.font.overpass, weight, variationSettings = FontVariation.Settings(FontVariation.weight(weight.weight)))

private val Overpass = FontFamily(
    listOf(FontWeight.Normal, FontWeight.Medium, FontWeight.SemiBold, FontWeight.Bold, FontWeight.Black)
        .map(::overpass)
)

private fun style(
    size: Int,
    weight: FontWeight,
    lineHeight: TextUnit = TextUnit.Unspecified,
    letterSpacing: Double = 0.0
) = TextStyle(
    fontFamily = Overpass,
    fontWeight = weight,
    fontSize = size.sp,
    lineHeight = lineHeight,
    lineHeightStyle = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.None),
    letterSpacing = letterSpacing.sp
)

/** Escala de texto do app, na fonte das placas de sinalização. */
object AppType {
    val numberHuge = style(60, FontWeight.Black, lineHeight = 64.sp, letterSpacing = -1.5)
    val numberLarge = style(52, FontWeight.Black, lineHeight = 56.sp, letterSpacing = -1.5)
    val numberMedium = style(24, FontWeight.Bold, letterSpacing = -0.5)
    val numberSmall = style(20, FontWeight.Bold, letterSpacing = -0.5)

    val titleScreen = style(40, FontWeight.Black, lineHeight = 44.sp, letterSpacing = -1.0)
    val titleLarge = style(28, FontWeight.Bold, letterSpacing = -0.4)
    val titleMedium = style(22, FontWeight.Bold, letterSpacing = -0.3)
    val titleSection = style(18, FontWeight.Bold)
    val titleCard = style(17, FontWeight.Bold)

    val bodyLarge = style(16, FontWeight.Medium)
    val bodyStrong = style(15, FontWeight.SemiBold)
    val bodyMedium = style(15, FontWeight.Medium)
    val body = style(14, FontWeight.Normal, lineHeight = 20.sp)

    val labelTime = style(14, FontWeight.Bold)
    val labelField = style(14, FontWeight.SemiBold)
    val labelStrong = style(13, FontWeight.SemiBold)
    val labelMedium = style(13, FontWeight.Medium)
    val label = style(13, FontWeight.Normal)

    val captionStrong = style(12, FontWeight.SemiBold)
    val caption = style(12, FontWeight.Medium)

    val dateNumber = style(22, FontWeight.Black, lineHeight = 24.sp)
    val dateDay = style(11, FontWeight.Bold, letterSpacing = 0.5)
    val plate = style(12, FontWeight.Bold, letterSpacing = 0.3)
    val tag = style(11, FontWeight.Bold, letterSpacing = 0.2)
}
