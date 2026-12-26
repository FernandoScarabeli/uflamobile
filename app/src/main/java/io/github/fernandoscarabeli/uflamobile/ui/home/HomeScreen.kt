package io.github.fernandoscarabeli.uflamobile.ui.home

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.fernandoscarabeli.uflamobile.R
import io.github.fernandoscarabeli.uflamobile.data.StudentData
import io.github.fernandoscarabeli.uflamobile.domain.Activity
import io.github.fernandoscarabeli.uflamobile.domain.UpcomingClass
import io.github.fernandoscarabeli.uflamobile.domain.hasNewGrade
import io.github.fernandoscarabeli.uflamobile.ui.TabHeader
import io.github.fernandoscarabeli.uflamobile.ui.UpdateState
import io.github.fernandoscarabeli.uflamobile.ui.activities.UpcomingActivityItem
import io.github.fernandoscarabeli.uflamobile.ui.activities.subjectNameOf
import io.github.fernandoscarabeli.uflamobile.ui.asHour
import io.github.fernandoscarabeli.uflamobile.ui.capitalized
import io.github.fernandoscarabeli.uflamobile.ui.components.EmptyCard
import io.github.fernandoscarabeli.uflamobile.ui.components.ListCard
import io.github.fernandoscarabeli.uflamobile.ui.components.RoundIconButton
import io.github.fernandoscarabeli.uflamobile.ui.components.ScreenColumn
import io.github.fernandoscarabeli.uflamobile.ui.components.SectionTitle
import io.github.fernandoscarabeli.uflamobile.ui.components.SkeletonBlock
import io.github.fernandoscarabeli.uflamobile.ui.components.SkeletonRow
import io.github.fernandoscarabeli.uflamobile.ui.components.SubjectRow
import io.github.fernandoscarabeli.uflamobile.ui.components.isLargeText
import io.github.fernandoscarabeli.uflamobile.ui.minutesUntil
import io.github.fernandoscarabeli.uflamobile.ui.shortWeekday
import io.github.fernandoscarabeli.uflamobile.ui.theme.AppTheme
import io.github.fernandoscarabeli.uflamobile.ui.theme.AppType
import io.github.fernandoscarabeli.uflamobile.ui.theme.pressScale
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.temporal.ChronoUnit

/** Pra onde o Início leva. */
class HomeActions(
    val onRefresh: () -> Unit,
    val onSignOut: () -> Unit,
    val onGrades: () -> Unit,
    /** Nulo abre em hoje. */
    val onSchedule: (LocalDate?) -> Unit,
    val onActivities: () -> Unit,
    val onActivity: (Activity) -> Unit,
    val onAbsences: () -> Unit,
    /** Recebe a matrícula na turma. */
    val onSubject: (String) -> Unit
)

@Composable
fun HomeScreen(student: StudentData, update: UpdateState, now: LocalDateTime, actions: HomeActions) {
    var isSigningOut by rememberSaveable { mutableStateOf(false) }
    ScreenColumn {
        TabHeader(
            firstNameOf(student.username)?.let { stringResource(R.string.home_greeting, it) }
                ?: stringResource(R.string.home_greeting_no_name),
            student,
            update,
            now.toLocalDate(),
            actions.onRefresh
        ) {
            RoundIconButton(R.drawable.ic_sign_out, stringResource(R.string.sign_out), { isSigningOut = true })
        }
        if (student.sigUpdatedAt == null && update.sigError == null) {
            Skeleton()
        } else {
            Content(student, now, actions)
        }
    }
    if (isSigningOut) {
        SignOutDialog(
            onConfirm = {
                isSigningOut = false
                actions.onSignOut()
            },
            onDismiss = { isSigningOut = false }
        )
    }
}

@Composable
private fun ColumnScope.Content(student: StudentData, now: LocalDateTime, actions: HomeActions) {
    val summary = remember(student, now) { student.homeSummary(now) }
    if (summary.nextClass != null) {
        ClassSign(summary.nextClass, now) {
            actions.onSchedule(summary.nextClass.startsAt.toLocalDate())
        }
    }
    Shortcuts(actions)

    if (student.sigUpdatedAt != null && student.subjects.isEmpty()) {
        EmptyCard(stringResource(R.string.home_no_subjects), Modifier.padding(top = 20.dp))
    }
    if (summary.openSubjects.isNotEmpty()) {
        SectionTitle(
            stringResource(R.string.grades_open),
            onSeeAll = actions.onGrades.takeIf {
                summary.hasMoreOpenSubjects
            }
        )
        ListCard(summary.openSubjects) { (subject, standing) ->
            SubjectRow(
                subject.code,
                subject.name,
                standing,
                onClick = { actions.onSubject(subject.enrollmentId) },
                isNew = subject.hasNewGrade(now.toLocalDate())
            )
        }
    }
    if (student.subjects.isNotEmpty() || summary.activities.isNotEmpty()) {
        SectionTitle(stringResource(R.string.tab_activities), onSeeAll = actions.onActivities)
        if (summary.activities.isEmpty()) {
            EmptyCard(stringResource(R.string.home_no_activities))
        } else {
            ListCard(summary.activities) {
                UpcomingActivityItem(it, student.subjectNameOf(it), now, onClick = { actions.onActivity(it) })
            }
        }
    }
}

/** A placa verde do campus: onde é a aula de agora ou a próxima. */
@Composable
private fun ClassSign(next: UpcomingClass, now: LocalDateTime, onClick: () -> Unit) {
    val colors = AppTheme.colors
    val session = next.session
    val interactionSource = remember { MutableInteractionSource() }
    Column(
        Modifier
            .padding(top = 20.dp)
            .pressScale(interactionSource)
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(colors.sign)
            .clickable(interactionSource, ripple(), role = Role.Button, onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 18.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(
                stringResource(if (next.isNow) R.string.home_class_now else R.string.home_next_class),
                Modifier.weight(1f),
                colors.onSignSecondary,
                style = AppType.labelStrong
            )
            Text(
                next.timeLeft(now),
                Modifier
                    .background(colors.onSign.copy(alpha = 0.12f), RoundedCornerShape(12.dp))
                    .padding(start = 10.dp, top = 5.dp, end = 10.dp, bottom = 3.dp),
                colors.onSign,
                style = AppType.captionStrong
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(
                session.room,
                Modifier.weight(1f),
                colors.onSign,
                style = AppType.numberHuge,
                maxLines = 1,
                // "PV2-107" não cabe inteiro num celular estreito.
                autoSize = TextAutoSize.StepBased(28.sp, AppType.numberHuge.fontSize)
            )
            Icon(painterResource(R.drawable.ic_forward), null, Modifier.size(36.dp), colors.onSign)
        }
        session.place?.let { Text(it, color = colors.onSignSecondary, style = AppType.bodyMedium) }
        HorizontalDivider(color = colors.onSign.copy(alpha = 0.25f))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            val day = next.startsAt.toLocalDate().shortWeekday().capitalized()
            Text(
                "$day · ${session.start.asHour()}–${session.end.asHour()}",
                color = colors.onSign,
                style = AppType.bodyStrong
            )
            Text(
                session.subjectName,
                Modifier.weight(1f),
                colors.onSign,
                style = AppType.bodyMedium,
                textAlign = TextAlign.End,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

private const val MINUTES_IN_HOUR = 60

@Composable
private fun UpcomingClass.timeLeft(now: LocalDateTime): String {
    if (isNow) {
        return stringResource(R.string.class_ends_in, now.minutesUntil(startsAt.toLocalDate().atTime(session.end)))
    }
    val minutes = now.minutesUntil(startsAt)
    val days = ChronoUnit.DAYS.between(now.toLocalDate(), startsAt.toLocalDate()).toInt()
    return when {
        minutes < MINUTES_IN_HOUR -> stringResource(R.string.class_starts_in, minutes)
        days == 0 -> stringResource(R.string.today)
        days == 1 -> stringResource(R.string.tomorrow)
        else -> pluralStringResource(R.plurals.home_class_in_days, days, days)
    }
}

@Composable
private fun Shortcuts(actions: HomeActions) {
    FlowRow(
        Modifier.padding(top = 20.dp).fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        maxItemsInEachRow = if (isLargeText()) 2 else 4
    ) {
        val modifier = Modifier.weight(1f)
        Shortcut(R.drawable.ic_grades, stringResource(R.string.tab_grades), actions.onGrades, modifier)
        Shortcut(R.drawable.ic_clock, stringResource(R.string.home_today_classes), {
            actions.onSchedule(null)
        }, modifier)
        Shortcut(R.drawable.ic_activities, stringResource(R.string.tab_activities), actions.onActivities, modifier)
        Shortcut(R.drawable.ic_absence, stringResource(R.string.absences), actions.onAbsences, modifier)
    }
}

private val ShortcutShape = RoundedCornerShape(20.dp)

@Composable
private fun Shortcut(@DrawableRes icon: Int, label: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val colors = AppTheme.colors
    val interactionSource = remember { MutableInteractionSource() }
    Column(
        modifier
            .pressScale(interactionSource)
            .clip(ShortcutShape)
            .clickable(interactionSource, ripple(), role = Role.Button, onClick = onClick),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            Modifier
                .size(58.dp)
                .background(colors.surface, ShortcutShape)
                .border(1.dp, colors.border, ShortcutShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(painterResource(icon), null, Modifier.size(24.dp), colors.accent)
        }
        Text(label, color = colors.text, style = AppType.labelStrong, textAlign = TextAlign.Center)
    }
}

@Composable
private fun Skeleton() {
    Box(
        Modifier
            .padding(top = 20.dp)
            .fillMaxWidth()
            .heightIn(min = 200.dp)
            .background(AppTheme.colors.skeleton, RoundedCornerShape(20.dp))
    )
    Row(Modifier.padding(vertical = 24.dp).fillMaxWidth()) {
        repeat(4) {
            Column(
                Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                SkeletonBlock(58.dp, 58.dp, ShortcutShape)
                SkeletonBlock(52.dp, 10.dp)
            }
        }
    }
    ListCard(List(3) { it }) { SkeletonRow() }
}
