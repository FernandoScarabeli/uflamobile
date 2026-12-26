package io.github.fernandoscarabeli.uflamobile.ui.schedule

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import io.github.fernandoscarabeli.uflamobile.R
import io.github.fernandoscarabeli.uflamobile.data.StudentData
import io.github.fernandoscarabeli.uflamobile.domain.ClassSession
import io.github.fernandoscarabeli.uflamobile.ui.UpdateState
import io.github.fernandoscarabeli.uflamobile.ui.asDayMonth
import io.github.fernandoscarabeli.uflamobile.ui.asHour
import io.github.fernandoscarabeli.uflamobile.ui.asWeekRange
import io.github.fernandoscarabeli.uflamobile.ui.capitalized
import io.github.fernandoscarabeli.uflamobile.ui.components.ClassCard
import io.github.fernandoscarabeli.uflamobile.ui.components.ClassMoment
import io.github.fernandoscarabeli.uflamobile.ui.components.DayClasses
import io.github.fernandoscarabeli.uflamobile.ui.components.EmptyCard
import io.github.fernandoscarabeli.uflamobile.ui.components.ListCard
import io.github.fernandoscarabeli.uflamobile.ui.components.RefreshState
import io.github.fernandoscarabeli.uflamobile.ui.components.RefreshStatus
import io.github.fernandoscarabeli.uflamobile.ui.components.RoundIconButton
import io.github.fernandoscarabeli.uflamobile.ui.components.ScreenColumn
import io.github.fernandoscarabeli.uflamobile.ui.components.SkeletonRow
import io.github.fernandoscarabeli.uflamobile.ui.components.WeekDay
import io.github.fernandoscarabeli.uflamobile.ui.longWeekday
import io.github.fernandoscarabeli.uflamobile.ui.sigStatus
import io.github.fernandoscarabeli.uflamobile.ui.theme.AppTheme
import io.github.fernandoscarabeli.uflamobile.ui.theme.AppType
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.temporal.TemporalAdjusters

private const val DAYS_IN_WEEK = 7L

/** As aulas de um dia, com a semana dele em cima. [selectedDay] nulo é hoje. */
@Composable
fun ScheduleScreen(
    student: StudentData,
    update: UpdateState,
    now: LocalDateTime,
    selectedDay: LocalDate?,
    onSelectDay: (LocalDate?) -> Unit,
    onRefresh: () -> Unit
) {
    val today = now.toLocalDate()
    val day = selectedDay ?: today
    val monday = day.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
    val classesByDay = student.classes.groupBy { it.dayOfWeek }
    val status = update.sigStatus(student.sigUpdatedAt, today)

    ScreenColumn {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f), Arrangement.spacedBy(2.dp)) {
                // O horário quase nunca muda, então aqui importa a semana, não a hora da atualização.
                if (status is RefreshState.Updating) {
                    RefreshStatus(status, onRefresh)
                } else {
                    Text(monday.asWeekRange(), color = AppTheme.colors.secondaryText, style = AppType.label)
                }
                Text(
                    stringResource(R.string.tab_schedule),
                    Modifier.semantics { heading() },
                    AppTheme.colors.text,
                    style = AppType.titleLarge
                )
            }
            if (day != today) TodayButton { onSelectDay(null) }
            RoundIconButton(
                R.drawable.ic_refresh,
                stringResource(R.string.home_refresh),
                onRefresh,
                isEnabled = !update.isUpdating
            )
        }
        if (status is RefreshState.Failed) RefreshStatus(status, onRefresh, Modifier.padding(top = 8.dp))

        if (student.sigUpdatedAt == null) {
            if (update.sigError == null) ListCard(List(3) { it }, Modifier.padding(top = 20.dp)) { SkeletonRow() }
            return@ScreenColumn
        }
        if (student.classes.isEmpty()) {
            EmptyCard(stringResource(R.string.schedule_empty), Modifier.padding(top = 20.dp))
            return@ScreenColumn
        }
        Row(
            Modifier.padding(top = 20.dp).fillMaxWidth().selectableGroup(),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            for (offset in 0 until DAYS_IN_WEEK) {
                val date = monday.plusDays(offset)
                WeekDay(
                    date,
                    classesByDay[date.dayOfWeek].orEmpty().summary(),
                    isSelected = date == day,
                    onClick = { onSelectDay(date.takeIf { it != today }) },
                    Modifier.weight(1f),
                    isToday = date == today
                )
            }
        }
        DayCard(day, classesByDay[day.dayOfWeek].orEmpty().sortedBy { it.start }, now)
    }
}

private fun List<ClassSession>.summary() = when {
    isEmpty() -> DayClasses.NONE
    all { it.isOnline } -> DayClasses.ONLINE_ONLY
    else -> DayClasses.IN_PERSON
}

@Composable
private fun TodayButton(onClick: () -> Unit) {
    val colors = AppTheme.colors
    Row(
        Modifier
            .clip(CircleShape)
            .background(colors.sign)
            .clickable(role = Role.Button, onClick = onClick)
            .heightIn(min = 48.dp)
            .padding(start = 12.dp, end = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(painterResource(R.drawable.ic_back), null, Modifier.size(18.dp), colors.onSign)
        Text(stringResource(R.string.today), Modifier.padding(top = 2.dp), colors.onSign, style = AppType.bodyStrong)
    }
}

@Composable
private fun DayCard(day: LocalDate, classes: List<ClassSession>, now: LocalDateTime) {
    val colors = AppTheme.colors
    val shape = RoundedCornerShape(20.dp)
    Column(
        Modifier
            .padding(top = 20.dp)
            .fillMaxWidth()
            .background(colors.surface, shape)
            .border(1.dp, colors.border, shape)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                if (day == now.toLocalDate()) {
                    stringResource(R.string.today)
                } else {
                    "${day.longWeekday().capitalized()}, ${day.asDayMonth()}"
                },
                Modifier.weight(1f).semantics { heading() },
                colors.text,
                style = AppType.titleCard
            )
            Text(
                if (classes.isEmpty()) {
                    stringResource(R.string.day_without_class)
                } else {
                    pluralStringResource(R.plurals.schedule_classes, classes.size, classes.size)
                },
                color = colors.secondaryText,
                style = AppType.labelMedium
            )
        }
        classes.forEach { ClassRow(it, it.momentOn(day, now)) }
    }
}

@Composable
private fun ClassRow(session: ClassSession, moment: ClassMoment) {
    val colors = AppTheme.colors
    val isNow = moment is ClassMoment.Now
    Row(
        Modifier.semantics(mergeDescendants = true) {},
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Largura igual em todas as linhas, que cresce com a letra do celular.
        Column(Modifier.width(44.dp * LocalDensity.current.fontScale), Arrangement.spacedBy(2.dp)) {
            Text(
                session.start.asHour(),
                color = if (isNow) colors.text else colors.secondaryText,
                style = AppType.labelTime
            )
            Text(session.end.asHour(), color = colors.secondaryText, style = AppType.caption)
            if (isNow) NowTag(Modifier.padding(top = 6.dp))
        }
        ClassCard(
            session.subjectName,
            session.room.takeUnless { session.isOnline },
            session.place.takeUnless { session.isOnline },
            moment
        )
    }
}

@Composable
private fun NowTag(modifier: Modifier = Modifier) = Text(
    stringResource(R.string.schedule_now),
    modifier
        .background(AppTheme.colors.sign, RoundedCornerShape(6.dp))
        .padding(start = 6.dp, top = 3.dp, end = 6.dp, bottom = 1.dp),
    AppTheme.colors.onSign,
    style = AppType.tag,
    maxLines = 1
)
