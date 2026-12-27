package io.github.fernandoscarabeli.uflamobile.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import io.github.fernandoscarabeli.uflamobile.ui.theme.AppMotion
import io.github.fernandoscarabeli.uflamobile.ui.theme.AppTheme
import io.github.fernandoscarabeli.uflamobile.ui.theme.AppType

/** Escolha única entre poucas opções. O fundo verde desliza até a escolhida. Aparece com 40 dp de altura, mas o toque pega 48. */
@Composable
fun SegmentedSelector(
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = AppTheme.colors
    val position by animateFloatAsState(
        selectedIndex.toFloat(),
        tween(AppMotion.TAB_MILLIS, 0, AppMotion.move),
        label = "segment"
    )
    Box(modifier.fillMaxWidth()) {
        Row(
            Modifier
                .matchParentSize()
                .padding(vertical = 4.dp)
                .clip(CircleShape)
                .background(colors.surface)
                .border(1.dp, colors.strongBorder, CircleShape)
                .padding(1.dp)
                .drawBehind {
                    val width = size.width / options.size
                    drawRect(colors.pill, Offset(width * position, 0f), Size(width, size.height))
                }
        ) {
            options.indices.forEach { index ->
                if (index > 0) Spacer(Modifier.width(1.dp).fillMaxHeight().background(colors.strongBorder))
                Spacer(Modifier.weight(1f))
            }
        }
        Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min).selectableGroup()) {
            options.forEachIndexed { index, option ->
                val isSelected = index == selectedIndex
                Box(
                    Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .heightIn(min = 48.dp)
                        .clip(CircleShape)
                        .selectable(isSelected, role = Role.RadioButton) { onSelect(index) }
                        .padding(start = 4.dp, top = 8.dp, end = 4.dp, bottom = 6.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = option,
                        color = if (isSelected) colors.onPill else colors.text,
                        style = if (isSelected) AppType.labelStrong else AppType.labelMedium,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}
