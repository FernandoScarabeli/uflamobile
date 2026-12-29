package io.github.fernandoscarabeli.uflamobile.ui.schedule

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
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
import io.github.fernandoscarabeli.uflamobile.domain.startOfWeek
import io.github.fernandoscarabeli.uflamobile.ui.TabHeader
import io.github.fernandoscarabeli.uflamobile.ui.UpdateState
import io.github.fernandoscarabeli.uflamobile.ui.asDayMonth
import io.github.fernandoscarabeli.uflamobile.ui.asHour
import io.github.fernandoscarabeli.uflamobile.ui.asWeekRange
import io.github.fernandoscarabeli.uflamobile.ui.capitalized
import io.github.fernandoscarabeli.uflamobile.ui.components.AnimatedSwap
import io.github.fernandoscarabeli.uflamobile.ui.components.ClassCard
import io.github.fernandoscarabeli.uflamobile.ui.components.ClassMoment
import io.github.fernandoscarabeli.uflamobile.ui.components.DayMark
import io.github.fernandoscarabeli.uflamobile.ui.components.EmptyCard
import io.github.fernandoscarabeli.uflamobile.ui.components.ListCard
import io.github.fernandoscarabeli.uflamobile.ui.components.Loading
import io.github.fernandoscarabeli.uflamobile.ui.components.ScreenColumn
import io.github.fernandoscarabeli.uflamobile.ui.components.SectionHeader
import io.github.fernandoscarabeli.uflamobile.ui.components.SkeletonRow
import io.github.fernandoscarabeli.uflamobile.ui.components.WeekDay
import io.github.fernandoscarabeli.uflamobile.ui.longWeekday
import io.github.fernandoscarabeli.uflamobile.ui.theme.AppTheme
import io.github.fernandoscarabeli.uflamobile.ui.theme.AppType
import io.github.fernandoscarabeli.uflamobile.ui.theme.pressScale
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime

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
    val classesByDay = student.classes.groupBy { it.dayOfWeek }

    ScreenColumn {
        TabHeader(stringResource(R.string.tab_schedule), student, update, today, onRefresh, usesMoodle = false)

        val state = when {
            student.classes.isNotEmpty() -> ScheduleState.READY
            student.sigUpdatedAt != null -> ScheduleState.EMPTY
            update.sigError == null -> ScheduleState.LOADING
            else -> ScheduleState.FAILED
        }
        AnimatedSwap(state) {
            when (it) {
                ScheduleState.READY -> {
                    Week(day, today, classesByDay, onSelectDay)
                    AnimatedSwap(day, direction = { from, to -> to.compareTo(from) }) { shown ->
                        DayCard(shown, classesByDay[shown.dayOfWeek].orEmpty().sortedBy { it.start }, now)
                    }
                }

                ScheduleState.EMPTY ->
                    EmptyCard(stringResource(R.string.schedule_empty), Modifier.padding(top = 20.dp))

                ScheduleState.LOADING ->
                    Loading(Modifier.padding(top = 20.dp)) { ListCard(List(3) { it }) { SkeletonRow() } }

                // O aviso do topo já explica.
                ScheduleState.FAILED -> Unit
            }
        }
    }
}

private enum class ScheduleState { READY, EMPTY, LOADING, FAILED }

/** Os sete dias da semana de [day]. */
@Composable
private fun Week(
    day: LocalDate,
    today: LocalDate,
    classesByDay: Map<DayOfWeek, List<ClassSession>>,
    onSelectDay: (LocalDate?) -> Unit
) {
    val monday = day.startOfWeek()
    Row(Modifier.padding(top = 12.dp).heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically) {
        SectionHeader(monday.asWeekRange(), Modifier.weight(1f))
        if (day != today) TodayButton { onSelectDay(null) }
    }
    Row(
        Modifier.padding(top = 8.dp).fillMaxWidth().selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        for (offset in 0 until DAYS_IN_WEEK) {
            val date = monday.plusDays(offset)
            val mark = classesByDay[date.dayOfWeek].orEmpty().mark()
            WeekDay(
                date,
                mark,
                stringResource(
                    when (mark) {
                        DayMark.FULL -> R.string.day_with_class
                        DayMark.HOLLOW -> R.string.day_online_only
                        DayMark.NONE -> R.string.day_without_class
                    }
                ),
                isSelected = date == day,
                onClick = { onSelectDay(date.takeIf { it != today }) },
                Modifier.weight(1f),
                isToday = date == today
            )
        }
    }
}

/** Ponto cheio é aula presencial, vazado é só online. */
private fun List<ClassSession>.mark() = when {
    isEmpty() -> DayMark.NONE
    all { it.isOnline } -> DayMark.HOLLOW
    else -> DayMark.FULL
}

@Composable
private fun TodayButton(onClick: () -> Unit) {
    val colors = AppTheme.colors
    val interactionSource = remember { MutableInteractionSource() }
    Row(
        Modifier
            .pressScale(interactionSource)
            .clip(CircleShape)
            .background(colors.sign)
            .clickable(interactionSource, ripple(), role = Role.Button, onClick = onClick)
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
