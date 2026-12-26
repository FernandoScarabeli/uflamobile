package io.github.fernandoscarabeli.uflamobile.ui.components

import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.fernandoscarabeli.uflamobile.R
import io.github.fernandoscarabeli.uflamobile.ui.theme.AppTheme
import io.github.fernandoscarabeli.uflamobile.ui.theme.AppType

/** Arquivo ou link do Campus Virtual. [format] é "PDF", "ZIP", "LINK". */
@Composable
fun MaterialRow(
    format: String,
    name: String,
    detail: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isNew: Boolean = false
) {
    val colors = AppTheme.colors
    Row(
        modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier
                .defaultMinSize(minWidth = 44.dp)
                .border(1.5.dp, colors.border, PlateShape)
                .padding(start = 6.dp, top = 7.dp, end = 6.dp, bottom = 5.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(format, color = colors.secondaryText, style = AppType.plate, maxLines = 1)
        }
        Column(Modifier.weight(1f), Arrangement.spacedBy(2.dp)) {
            Text(
                text = name,
                color = colors.text,
                style = AppType.bodyStrong,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = detail,
                    modifier = Modifier.weight(1f, fill = false),
                    color = colors.secondaryText,
                    style = AppType.label,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (isNew) Tag(stringResource(R.string.tag_new))
            }
        }
        Icon(painterResource(R.drawable.ic_open), null, Modifier.size(22.dp), colors.secondaryText)
    }
}
