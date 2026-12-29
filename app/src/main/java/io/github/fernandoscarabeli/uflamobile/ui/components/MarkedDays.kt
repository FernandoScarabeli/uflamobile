package io.github.fernandoscarabeli.uflamobile.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import io.github.fernandoscarabeli.uflamobile.R
import io.github.fernandoscarabeli.uflamobile.ui.asDayMonth
import io.github.fernandoscarabeli.uflamobile.ui.capitalized
import io.github.fernandoscarabeli.uflamobile.ui.shortWeekday
import io.github.fernandoscarabeli.uflamobile.ui.theme.AppTheme
import io.github.fernandoscarabeli.uflamobile.ui.theme.AppType
import java.time.LocalDate

/** Os dias que o aluno marcou. Tocar tira a falta. */
@Composable
fun MarkedDays(days: Set<LocalDate>, onUnmark: (LocalDate) -> Unit) {
    val colors = AppTheme.colors
    val unmark = stringResource(R.string.absence_unmark)
    Column {
        Text(stringResource(R.string.absence_marked_by_you), color = colors.secondaryText, style = AppType.labelMedium)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            days.sortedDescending().forEach { day ->
                Row(
                    Modifier
                        .clip(CircleShape)
                        .clickable(onClickLabel = unmark, role = Role.Button) { onUnmark(day) }
                        // 48 dp de toque em volta de uma etiqueta de 36.
                        .padding(vertical = 6.dp)
                        .heightIn(min = 36.dp)
                        .background(colors.pill, CircleShape)
                        .padding(start = 14.dp, end = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val text = "${day.shortWeekday().capitalized()} ${day.asDayMonth()}"
                    Text(text, Modifier.padding(top = 2.dp), colors.onPill, style = AppType.labelStrong)
                    Icon(painterResource(R.drawable.ic_remove), null, Modifier.size(16.dp), colors.onPill)
                }
            }
        }
    }
}
