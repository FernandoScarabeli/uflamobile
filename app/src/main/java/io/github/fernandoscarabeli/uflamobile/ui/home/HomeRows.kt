package io.github.fernandoscarabeli.uflamobile.ui.home

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.fernandoscarabeli.uflamobile.R
import io.github.fernandoscarabeli.uflamobile.data.StudentData
import io.github.fernandoscarabeli.uflamobile.domain.Activity
import io.github.fernandoscarabeli.uflamobile.domain.upcomingMeals
import io.github.fernandoscarabeli.uflamobile.ui.asDishes
import io.github.fernandoscarabeli.uflamobile.ui.asDueDay
import io.github.fernandoscarabeli.uflamobile.ui.asGrade
import io.github.fernandoscarabeli.uflamobile.ui.asHour
import io.github.fernandoscarabeli.uflamobile.ui.components.SkeletonBlock
import io.github.fernandoscarabeli.uflamobile.ui.restaurant.label
import io.github.fernandoscarabeli.uflamobile.ui.theme.AppTheme
import io.github.fernandoscarabeli.uflamobile.ui.theme.AppType
import io.github.fernandoscarabeli.uflamobile.ui.uncapitalized
import java.time.LocalDate
import java.time.LocalDateTime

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

/** O prato da próxima refeição do RU e os créditos. */
@Composable
internal fun NextMealRow(student: StudentData, isUpdating: Boolean, now: LocalDateTime, onClick: () -> Unit) {
    val colors = AppTheme.colors
    val today = now.toLocalDate()
    val next = remember(student.menus, now) { student.menus.upcomingMeals(now).firstOrNull() }
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).then(RowPadding),
        Arrangement.spacedBy(12.dp),
        Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f), Arrangement.spacedBy(3.dp)) {
            if (next != null) {
                Text(
                    next.meal.highlight.asDishes(),
                    color = colors.text,
                    style = AppType.bodyStrong,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    stringResource(
                        R.string.restaurant_meal_on,
                        stringResource(next.kind.label),
                        next.date.asDueDay(today).uncapitalized()
                    ),
                    color = colors.secondaryText,
                    style = AppType.label
                )
            } else {
                val isKnown = student.menus.any { it.date == today }
                if (!isKnown && isUpdating) {
                    SkeletonBlock(150.dp, 14.dp)
                } else {
                    Text(
                        stringResource(if (isKnown) R.string.restaurant_none_soon else R.string.restaurant_not_loaded),
                        color = colors.secondaryText,
                        style = AppType.bodyMedium
                    )
                }
            }
        }
        val credits = student.restaurantCredits
        if (credits != null) {
            Column(verticalArrangement = Arrangement.spacedBy(3.dp), horizontalAlignment = Alignment.End) {
                Text(credits.toString(), color = colors.text, style = AppType.labelTime)
                Text(
                    pluralStringResource(R.plurals.restaurant_credits_unit, credits),
                    color = colors.secondaryText,
                    style = AppType.label
                )
            }
        }
    }
}
