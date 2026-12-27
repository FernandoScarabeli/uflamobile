package io.github.fernandoscarabeli.uflamobile.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.fernandoscarabeli.uflamobile.domain.GradeStanding
import io.github.fernandoscarabeli.uflamobile.domain.pointsOrNull
import io.github.fernandoscarabeli.uflamobile.ui.theme.AppMotion
import io.github.fernandoscarabeli.uflamobile.ui.theme.AppTheme

private const val MAX_POINTS = 100f

/** Onde fica a marca dos 60, de 0 a 1. */
internal const val PASSING_MARK = 0.6f

/** Pontos de agora, até onde ainda dá pra chegar e a marca dos 60. [fill] vai de 0 a 1 enquanto a barra enche. */
@Composable
fun GradeBar(standing: GradeStanding, modifier: Modifier = Modifier, thickness: Dp = 4.dp, fill: () -> Float = { 1f }) {
    val colors = AppTheme.colors
    val current by animatedFraction(standing.pointsOrNull ?: 0.0)
    val reachable by animatedFraction(standing.reachablePoints)
    val currentColor = if (standing is GradeStanding.Passed) colors.accent else colors.warningBar

    Canvas(modifier.fillMaxWidth().height(thickness + 8.dp)) {
        val barHeight = thickness.toPx()
        val top = 4.dp.toPx()

        fun bar(fraction: Float, color: Color) {
            if (fraction <= 0f) return
            drawRoundRect(
                color = color,
                topLeft = Offset(0f, top),
                size = Size((size.width * fraction).coerceAtLeast(barHeight), barHeight),
                cornerRadius = CornerRadius(barHeight / 2)
            )
        }
        bar(1f, colors.track)
        bar(reachable * fill(), colors.reachable)
        bar(current * fill(), currentColor)

        val markWidth = 2.dp.toPx()
        drawRoundRect(
            color = colors.passingMark,
            topLeft = Offset(size.width * PASSING_MARK - markWidth / 2, 0f),
            size = Size(markWidth, size.height),
            cornerRadius = CornerRadius(markWidth / 2)
        )
    }
}

/** Anima quando a nota muda. */
@Composable
private fun animatedFraction(points: Double) = animateFloatAsState(
    targetValue = (points.toFloat() / MAX_POINTS).coerceIn(0f, 1f),
    animationSpec = tween(AppMotion.GRADE_BAR_MILLIS, 0, AppMotion.enter),
    label = "gradeBar"
)

private val GradeStanding.reachablePoints: Double
    get() = when (this) {
        is GradeStanding.InProgress -> maxPoints
        is GradeStanding.OutOfReach -> maxPoints
        else -> 0.0
    }
