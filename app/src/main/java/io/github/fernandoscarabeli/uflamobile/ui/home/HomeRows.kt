package io.github.fernandoscarabeli.uflamobile.ui.home

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.fernandoscarabeli.uflamobile.R
import io.github.fernandoscarabeli.uflamobile.domain.Activity
import io.github.fernandoscarabeli.uflamobile.ui.asDueDay
import io.github.fernandoscarabeli.uflamobile.ui.asGrade
import io.github.fernandoscarabeli.uflamobile.ui.asHour
import io.github.fernandoscarabeli.uflamobile.ui.theme.AppTheme
import io.github.fernandoscarabeli.uflamobile.ui.theme.AppType
import io.github.fernandoscarabeli.uflamobile.ui.uncapitalized
import java.time.LocalDate

private val RowPadding = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)

/** Uma atividade com data: o nome de um lado e o prazo do outro. */
@Composable
internal fun UpcomingActivityRow(activity: Activity, subjectName: String, today: LocalDate, onClick: () -> Unit) {
    val due = activity.due ?: return
    val colors = AppTheme.colors
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).then(RowPadding),
        Arrangement.spacedBy(12.dp),
        Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f), Arrangement.spacedBy(3.dp)) {
            Text(
                activity.title,
                color = colors.text,
                style = AppType.bodyStrong,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                subjectName,
                color = colors.secondaryText,
                style = AppType.label,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
        Column(verticalArrangement = Arrangement.spacedBy(3.dp), horizontalAlignment = Alignment.End) {
            val isNear = due.date <= today.plusDays(1)
            Text(
                due.date.asDueDay(today).uncapitalized(),
                color = if (isNear) colors.warning else colors.text,
                style = AppType.labelTime
            )
            val detail = due.time?.asHour()
                ?: activity.weightPercent?.let { stringResource(R.string.points_value, it.asGrade()) }
            if (detail != null) Text(detail, color = colors.secondaryText, style = AppType.label)
        }
    }
}
