package io.github.fernandoscarabeli.uflamobile.ui.components

import androidx.compose.animation.core.AnimationState
import androidx.compose.animation.core.animateDecay
import androidx.compose.animation.core.exponentialDecay
import androidx.compose.foundation.gestures.FlingBehavior
import androidx.compose.foundation.gestures.ScrollScope
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.MotionDurationScale
import kotlin.math.abs
import kotlinx.coroutines.withContext

// O padrão do Compose é 1. Menor desliza por mais tempo e para mais devagar.
private const val FRICTION = 0.6f

// Em pixels por segundo. Abaixo disso já parece parada, e o toque só serviria pra parar a rolagem.
private const val STOP_VELOCITY = 30f
private const val HALF_PIXEL = 0.5f

/** Rolar é resposta ao dedo, então desliza mesmo com "remover animações" ligado, como no resto do Android. */
private object AlwaysMoving : MotionDurationScale {
    override val scaleFactor = 1f
}

/** Depois de soltar, a tela perde velocidade aos poucos, em vez de frear. */
internal object Glide : FlingBehavior {
    private val decay = exponentialDecay<Float>(FRICTION, STOP_VELOCITY)

    override suspend fun ScrollScope.performFling(initialVelocity: Float): Float {
        var velocityLeft = initialVelocity
        var last = 0f
        withContext(AlwaysMoving) {
            AnimationState(0f, initialVelocity).animateDecay(decay) {
                val delta = value - last
                val consumed = scrollBy(delta)
                last = value
                velocityLeft = velocity
                // Chegou no fim: o que sobrou de velocidade vira o efeito da borda.
                if (abs(delta - consumed) > HALF_PIXEL) cancelAnimation()
            }
        }
        return velocityLeft
    }
}

/** A rolagem de todas as telas e folhas do app. */
@Composable
fun Modifier.appScroll() = verticalScroll(rememberScrollState(), flingBehavior = Glide)
