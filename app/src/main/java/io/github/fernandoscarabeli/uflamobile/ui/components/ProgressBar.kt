package io.github.fernandoscarabeli.uflamobile.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import io.github.fernandoscarabeli.uflamobile.domain.Requirement

/** O que está em andamento usa a cor do que já foi, mais fraca. */
internal const val ONGOING_ALPHA = 0.4f

/** Quanto de uma exigência já foi, quanto está em andamento e o resto na cor do trilho. [fill] vai de 0 a 1 enquanto enche. */
@Composable
fun ProgressBar(
    progress: Requirement,
    thickness: Dp,
    done: Color,
    ongoing: Color,
    track: Color,
    modifier: Modifier = Modifier,
    fill: () -> Float = { 1f }
) {
    Canvas(modifier.fillMaxWidth().height(thickness).clip(CircleShape)) {
        drawRect(track)
        if (progress.required <= 0) return@Canvas
        val doneWidth = size.width * fill() * progress.counted / progress.required
        val ongoingWidth = size.width * fill() * progress.countedOngoing / progress.required
        drawRect(done, size = Size(doneWidth, size.height))
        drawRect(ongoing, Offset(doneWidth, 0f), Size(ongoingWidth, size.height))
    }
}
