package io.github.fernandoscarabeli.uflamobile.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.tween
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import io.github.fernandoscarabeli.uflamobile.ui.theme.AppMotion

/**
 * Troca um pedaço da tela com suavidade, e o que vem embaixo acompanha a nova altura. Com [direction],
 * o novo vem do lado certo: positivo da direita, negativo da esquerda.
 *
 * [content] precisa desenhar o estado que recebe, porque o antigo continua na tela enquanto some.
 */
@Composable
fun <T> AnimatedSwap(
    state: T,
    modifier: Modifier = Modifier,
    direction: (from: T, to: T) -> Int = { _, _ -> 0 },
    content: @Composable ColumnScope.(T) -> Unit
) = AnimatedContent(
    state,
    modifier,
    transitionSpec = {
        val side = direction(initialState, targetState).coerceIn(-1, 1)
        // Sem cortar, pra borda e sombra dos cards não sumirem no meio do caminho.
        AppMotion.enterFrom(side) togetherWith AppMotion.leaveTo(side) using
            SizeTransform(clip = false) { _, _ -> tween(AppMotion.SCREEN_MILLIS, 0, AppMotion.enter) }
    },
    label = "swap"
) { Column { content(it) } }
