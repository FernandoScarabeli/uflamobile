package io.github.fernandoscarabeli.uflamobile.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.fernandoscarabeli.uflamobile.R
import io.github.fernandoscarabeli.uflamobile.ui.theme.AppTheme
import io.github.fernandoscarabeli.uflamobile.ui.theme.AppType

/** Parece um campo de texto, mas o toque abre uma escolha. Com [onClear], mostra um botão pra esvaziar. */
@Composable
fun PickerField(
    value: String?,
    label: String,
    placeholder: String,
    @DrawableRes icon: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isEnabled: Boolean = true,
    opensList: Boolean = false,
    clearLabel: String = "",
    onClear: (() -> Unit)? = null
) {
    val colors = AppTheme.colors
    Column(
        modifier.alpha(if (isEnabled) 1f else DISABLED_FIELD_ALPHA),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(label, Modifier.clearAndSetSemantics {}, colors.text, style = AppType.labelField)
        Row(
            Modifier
                .fillMaxWidth()
                .clip(FieldShape)
                .background(colors.surface)
                .border(1.dp, if (value == null) colors.border else colors.strongBorder, FieldShape)
                .clickable(isEnabled, role = Role.Button, onClick = onClick)
                .semantics { contentDescription = "$label: ${value ?: placeholder}" }
                .heightIn(min = 50.dp)
                .padding(start = 17.dp, end = if (onClear == null) 17.dp else 2.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(painterResource(icon), null, Modifier.size(22.dp), colors.secondaryText)
            Text(
                value ?: placeholder,
                Modifier.weight(1f).padding(top = 12.dp, bottom = 8.dp),
                if (value == null) colors.tertiaryText else colors.text,
                style = AppType.bodyLarge,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            if (opensList) {
                Icon(painterResource(R.drawable.ic_forward), null, Modifier.size(18.dp), colors.secondaryText)
            }
            if (onClear != null) {
                Box(
                    Modifier.size(48.dp).clip(CircleShape).clickable(role = Role.Button, onClick = onClear),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(painterResource(R.drawable.ic_remove), clearLabel, Modifier.size(18.dp), colors.secondaryText)
                }
            }
        }
    }
}
