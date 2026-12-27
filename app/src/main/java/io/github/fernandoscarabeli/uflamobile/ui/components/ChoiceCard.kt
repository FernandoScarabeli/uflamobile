package io.github.fernandoscarabeli.uflamobile.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import io.github.fernandoscarabeli.uflamobile.ui.theme.AppTheme
import io.github.fernandoscarabeli.uflamobile.ui.theme.AppType
import io.github.fernandoscarabeli.uflamobile.ui.theme.animatedColor

private val ChoiceShape = RoundedCornerShape(14.dp)

/** Uma opção de escolha única. Quem usa precisa pôr `selectableGroup` em volta. */
@Composable
fun ChoiceCard(
    title: String,
    isSelected: Boolean,
    onSelect: () -> Unit,
    modifier: Modifier = Modifier,
    detail: String? = null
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
            .selectable(isSelected, role = Role.RadioButton, onClick = onSelect)
            .heightIn(min = 48.dp)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Spacer(
            Modifier.size(20.dp).then(
                if (isSelected) {
                    Modifier.background(colors.accent, CircleShape)
                } else {
                    Modifier.border(2.dp, colors.tertiaryText, CircleShape)
                }
            )
        )
        Column(Modifier.weight(1f), Arrangement.spacedBy(2.dp)) {
            Text(title, color = colors.text, style = AppType.bodyStrong)
            if (detail != null) Text(detail, color = colors.secondaryText, style = AppType.label)
        }
    }
}
