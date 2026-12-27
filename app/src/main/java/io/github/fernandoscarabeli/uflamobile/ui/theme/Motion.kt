package io.github.fernandoscarabeli.uflamobile.ui.theme

import android.animation.ValueAnimator
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer

/** Com "remover animações" ligado no Android, o Compose já pula direto pro fim. */
object AppMotion {
    val enter = CubicBezierEasing(0.23f, 1f, 0.32f, 1f)
    val move = CubicBezierEasing(0.77f, 0f, 0.175f, 1f)

    const val PRESS_MILLIS = 160
    const val RELEASE_MILLIS = 200
    const val COLOR_MILLIS = 200
    const val TAB_MILLIS = 250
    const val SCREEN_MILLIS = 280
    const val GRADE_BAR_MILLIS = 450

    // O que sai some antes de o novo aparecer, pra não ficar um texto por cima do outro.
    private const val LEAVE_MILLIS = 90
    private const val ARRIVE_DELAY_MILLIS = 50
    private const val SLIDE_FRACTION = 12

    fun fadeIn() = fadeIn(tween(SCREEN_MILLIS - ARRIVE_DELAY_MILLIS, ARRIVE_DELAY_MILLIS, enter))

    fun fadeOut() = fadeOut(tween(LEAVE_MILLIS))

    /** Entra andando um pouco. [direction] 1 vem da direita, -1 da esquerda e 0 só aparece. */
    fun enterFrom(direction: Int) =
        fadeIn() + slideInHorizontally(tween(SCREEN_MILLIS, 0, enter)) { it / SLIDE_FRACTION * direction }

    /** Sai pro lado contrário de quem entra. */
    fun leaveTo(direction: Int) =
        fadeOut() + slideOutHorizontally(tween(SCREEN_MILLIS, 0, enter)) { -it / SLIDE_FRACTION * direction }

    /** O formulário sobe por cima da tela e desce ao fechar. */
    fun rise() = fadeIn() + slideInVertically(tween(SCREEN_MILLIS, 0, enter)) { it / SLIDE_FRACTION }

    fun sink() = fadeOut() +
        slideOutVertically(tween(SCREEN_MILLIS, 0, enter)) { it / SLIDE_FRACTION }
}

@Composable
fun animatedColor(target: Color): State<Color> =
    animateColorAsState(target, tween(AppMotion.COLOR_MILLIS, 0, AppMotion.enter), label = "color")

/**
 * Vai de 0 a 1 na primeira vez que a tela abre, pra encher barras e gráficos. Ao voltar pra ela, já
 * começa em 1. Leia só no desenho, pra não refazer a tela a cada quadro.
 */
@Composable
fun rememberFirstFill(): () -> Float {
    var hasFilled by rememberSaveable { mutableStateOf(false) }
    val fill = remember { Animatable(if (hasFilled) 1f else 0f) }
    LaunchedEffect(fill) {
        hasFilled = true
        fill.animateTo(1f, tween(AppMotion.GRADE_BAR_MILLIS, 0, AppMotion.enter))
    }
    return remember(fill) { { fill.value } }
}

private const val PULSE_MILLIS = 800
private const val PULSE_ALPHA = 0.5f

/** O vai e vem do que ainda está carregando. */
fun Modifier.loadingPulse() = composed {
    if (!ValueAnimator.areAnimatorsEnabled()) return@composed Modifier
    val alpha by rememberInfiniteTransition(label = "loading").animateFloat(
        initialValue = 1f,
        targetValue = PULSE_ALPHA,
        animationSpec = infiniteRepeatable(tween(PULSE_MILLIS), RepeatMode.Reverse),
        label = "loadingAlpha"
    )
    graphicsLayer { this.alpha = alpha }
}

private const val FULL_TURN = 360f
private const val TURN_MILLIS = 900

/** Gira enquanto [isSpinning]. Ao parar, termina a volta em vez de pular pro começo. */
fun Modifier.spin(isSpinning: Boolean) = composed {
    val rotation = remember { Animatable(0f) }
    LaunchedEffect(isSpinning) {
        if (isSpinning && ValueAnimator.areAnimatorsEnabled()) {
            rotation.animateTo(FULL_TURN, infiniteRepeatable(tween(TURN_MILLIS, 0, LinearEasing)))
        } else if (rotation.value > 0f) {
            val left = (TURN_MILLIS * (1 - rotation.value / FULL_TURN)).toInt()
            rotation.animateTo(FULL_TURN, tween(left, 0, LinearOutSlowInEasing))
            rotation.snapTo(0f)
        }
    }
    graphicsLayer { rotationZ = rotation.value }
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
