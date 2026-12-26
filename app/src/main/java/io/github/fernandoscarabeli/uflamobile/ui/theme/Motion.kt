package io.github.fernandoscarabeli.uflamobile.ui.theme

import android.animation.ValueAnimator
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.graphicsLayer

/** Com "remover animações" ligado no Android, o Compose já pula direto pro fim. */
object AppMotion {
    val enter = CubicBezierEasing(0.23f, 1f, 0.32f, 1f)
    val move = CubicBezierEasing(0.77f, 0f, 0.175f, 1f)

    const val PRESS_MILLIS = 160
    const val RELEASE_MILLIS = 200
    const val TAB_MILLIS = 250
    const val GRADE_BAR_MILLIS = 450
}

private const val PRESSED_SCALE = 0.97f

/** Encolhe um pouco enquanto o dedo está em cima. */
fun Modifier.pressScale(interactionSource: InteractionSource) = composed {
    val isPressed by interactionSource.collectIsPressedAsState()
    val shrinks = isPressed && ValueAnimator.areAnimatorsEnabled()
    val scale by animateFloatAsState(
        targetValue = if (shrinks) PRESSED_SCALE else 1f,
        animationSpec = tween(if (shrinks) AppMotion.PRESS_MILLIS else AppMotion.RELEASE_MILLIS, 0, AppMotion.enter),
        label = "pressScale"
    )
    graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}
