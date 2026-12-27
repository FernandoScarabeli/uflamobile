package io.github.fernandoscarabeli.uflamobile.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import io.github.fernandoscarabeli.uflamobile.ui.theme.AppTheme
import io.github.fernandoscarabeli.uflamobile.ui.theme.AppType
import io.github.fernandoscarabeli.uflamobile.ui.theme.animatedColor

private val ChoiceShape = RoundedCornerShape(14.dp)

/**
 * Uma opção. De escolha única, com bolinha, precisa de `selectableGroup` em volta. Com [isMultiple], tem
 * quadradinho e dá pra marcar várias.
 */
@Composable
fun ChoiceCard(
    title: String,
    isSelected: Boolean,
    onSelect: () -> Unit,
    modifier: Modifier = Modifier,
    detail: String? = null,
    isMultiple: Boolean = false
) {
    val colors = AppTheme.colors
    val background by animatedColor(if (isSelected) colors.current else colors.surface)
    val border by animatedColor(if (isSelected) colors.accent else colors.border)
    Row(
        modifier
            .fillMaxWidth()
            .clip(ChoiceShape)
            .background(background)
            .border(if (isSelected) 2.dp else 1.dp, border, ChoiceShape)
            .then(
                if (isMultiple) {
                    Modifier.toggleable(isSelected, role = Role.Checkbox, onValueChange = { onSelect() })
                } else {
                    Modifier.selectable(isSelected, role = Role.RadioButton, onClick = onSelect)
                }
            )
            .heightIn(min = 48.dp)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        val markShape = if (isMultiple) RoundedCornerShape(6.dp) else CircleShape
        Box(
            Modifier.size(20.dp).then(
                if (isSelected) {
                    Modifier.background(colors.accent, markShape)
                } else {
                    Modifier.border(2.dp, colors.tertiaryText, markShape)
                }
            ),
            Alignment.Center
        ) {
            if (isMultiple && isSelected) CheckMark()
        }
        Column(Modifier.weight(1f), Arrangement.spacedBy(2.dp)) {
            Text(title, color = colors.text, style = AppType.bodyStrong)
            if (detail != null) Text(detail, color = colors.secondaryText, style = AppType.label)
        }
    }
}

@Composable
private fun CheckMark() {
    val color = AppTheme.colors.surface
    Canvas(Modifier.size(12.dp)) {
        val path = Path().apply {
            moveTo(size.width * 0.08f, size.height * 0.52f)
            lineTo(size.width * 0.38f, size.height * 0.82f)
            lineTo(size.width * 0.92f, size.height * 0.2f)
        }
        drawPath(path, color, style = Stroke(2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
}
