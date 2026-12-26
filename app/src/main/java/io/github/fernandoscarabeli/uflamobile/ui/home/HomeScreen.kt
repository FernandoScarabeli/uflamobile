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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.fernandoscarabeli.uflamobile.R
import io.github.fernandoscarabeli.uflamobile.data.SourceError
import io.github.fernandoscarabeli.uflamobile.data.StudentData
import io.github.fernandoscarabeli.uflamobile.domain.Activity
import io.github.fernandoscarabeli.uflamobile.domain.ActivityKind
import io.github.fernandoscarabeli.uflamobile.domain.UpcomingClass
import io.github.fernandoscarabeli.uflamobile.ui.UpdateState
import io.github.fernandoscarabeli.uflamobile.ui.asDueDay
import io.github.fernandoscarabeli.uflamobile.ui.asGrade
import io.github.fernandoscarabeli.uflamobile.ui.asHeaderDate
import io.github.fernandoscarabeli.uflamobile.ui.asHour
import io.github.fernandoscarabeli.uflamobile.ui.asUpdateTime
import io.github.fernandoscarabeli.uflamobile.ui.capitalized
import io.github.fernandoscarabeli.uflamobile.ui.components.ActivityLook
import io.github.fernandoscarabeli.uflamobile.ui.components.ActivityRow
import io.github.fernandoscarabeli.uflamobile.ui.components.ListCard
import io.github.fernandoscarabeli.uflamobile.ui.components.RoundIconButton
import io.github.fernandoscarabeli.uflamobile.ui.components.SectionHeader
import io.github.fernandoscarabeli.uflamobile.ui.components.SkeletonBlock
import io.github.fernandoscarabeli.uflamobile.ui.components.SkeletonRow
import io.github.fernandoscarabeli.uflamobile.ui.components.SubjectRow
import io.github.fernandoscarabeli.uflamobile.ui.components.isLargeText
import io.github.fernandoscarabeli.uflamobile.ui.shortWeekday
import io.github.fernandoscarabeli.uflamobile.ui.theme.AppTheme
import io.github.fernandoscarabeli.uflamobile.ui.theme.AppType
import io.github.fernandoscarabeli.uflamobile.ui.theme.pressScale
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.temporal.ChronoUnit

/** Pra onde o Início leva. */
class HomeActions(
    val onRefresh: () -> Unit,
    val onSignOut: () -> Unit,
    val onGrades: () -> Unit,
    val onSchedule: () -> Unit,
    val onActivities: () -> Unit,
    val onAbsences: () -> Unit,
    /** Recebe a matrícula na turma. */
    val onSubject: (String) -> Unit
)

@Composable
fun HomeScreen(student: StudentData, update: UpdateState, now: LocalDateTime, actions: HomeActions) {
    var isSigningOut by rememberSaveable { mutableStateOf(false) }
    Box(Modifier.fillMaxSize().statusBarsPadding(), contentAlignment = Alignment.TopCenter) {
        Column(
            Modifier
                .widthIn(max = 600.dp)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(start = 20.dp, top = 12.dp, end = 20.dp, bottom = 24.dp)
        ) {
            Header(student, update, now, actions.onRefresh, onSignOut = { isSigningOut = true })
            UpdateProblem(student, update, now.toLocalDate(), actions.onRefresh)
            if (student.sigUpdatedAt == null && update.sigError == null) {
                Skeleton()
            } else {
                Content(student, now, actions)
            }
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
private fun Header(
    student: StudentData,
    update: UpdateState,
    now: LocalDateTime,
    onRefresh: () -> Unit,
    onSignOut: () -> Unit
) {
    val colors = AppTheme.colors
    val today = now.toLocalDate()
    val status = if (update.isUpdating) {
        stringResource(R.string.updating)
    } else {
        student.sigUpdatedAt?.let { stringResource(R.string.updated_at, it.toLocal().asUpdateTime(today)) }
    }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f), Arrangement.spacedBy(2.dp)) {
            Text(
                listOfNotNull(today.asHeaderDate(), status).joinToString(" · "),
                Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                colors.secondaryText,
                style = AppType.label
            )
            Text(
                firstNameOf(student.username)?.let { stringResource(R.string.home_greeting, it) }
                    ?: stringResource(R.string.home_greeting_no_name),
                Modifier.semantics { heading() },
                colors.text,
                style = AppType.titleLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        RoundIconButton(
            R.drawable.ic_refresh,
            stringResource(R.string.home_refresh),
            onRefresh,
            isEnabled = !update.isUpdating
        )
        RoundIconButton(R.drawable.ic_sign_out, stringResource(R.string.sign_out), onSignOut)
    }
}

@Composable
private fun UpdateProblem(student: StudentData, update: UpdateState, today: LocalDate, onRetry: () -> Unit) {
    val messages = updateProblems(update.sigError, update.moodleError)
    if (messages.isEmpty()) return
    val colors = AppTheme.colors
    val dataFrom = if (update.sigError != null) student.sigUpdatedAt else student.moodleUpdatedAt
    Column(
        Modifier
            .padding(top = 24.dp)
            .fillMaxWidth()
            .background(colors.errorBackground, RoundedCornerShape(16.dp))
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            Modifier.semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite },
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(painterResource(R.drawable.ic_alert), null, Modifier.size(22.dp), colors.error)
            Column(Modifier.padding(top = 2.dp), Arrangement.spacedBy(3.dp)) {
                messages.forEach { Text(stringResource(it), color = colors.text, style = AppType.bodyStrong) }
                if (dataFrom != null) {
                    val time = dataFrom.toLocal().asUpdateTime(today)
                    Text(stringResource(R.string.home_data_from, time), color = colors.text, style = AppType.label)
                }
            }
        }
        Row(
            Modifier
                .clip(RoundedCornerShape(12.dp))
                .background(colors.surface)
                .clickable(role = Role.Button, onClick = onRetry)
                .heightIn(min = 48.dp)
                .padding(start = 12.dp, end = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(painterResource(R.drawable.ic_refresh), null, Modifier.size(18.dp), colors.text)
            Text(
                stringResource(R.string.retry),
                Modifier.padding(top = 2.dp),
                colors.text,
                style = AppType.labelField
            )
        }
    }
}

/** Sem internet, os dois sites falham juntos, e um aviso só basta. */
private fun updateProblems(sig: SourceError?, moodle: SourceError?): List<Int> {
    if (sig == SourceError.OFFLINE && moodle == SourceError.OFFLINE) return listOf(R.string.both_offline)
    val sigMessage = when (sig) {
        // Senha recusada pelo SIG leva pro Login, onde aparece "Sessão expirada".
        null, SourceError.REJECTED -> null

        SourceError.OFFLINE -> R.string.sig_offline

        SourceError.UNAVAILABLE, SourceError.SESSION_EXPIRED -> R.string.sig_unavailable

        SourceError.UNREADABLE -> R.string.sig_unreadable
    }
    val moodleMessage = when (moodle) {
        null -> null
        SourceError.OFFLINE -> R.string.moodle_offline
        SourceError.UNAVAILABLE, SourceError.SESSION_EXPIRED -> R.string.moodle_unavailable
        SourceError.REJECTED -> R.string.moodle_rejected
        SourceError.UNREADABLE -> R.string.moodle_unreadable
    }
    return listOfNotNull(sigMessage, moodleMessage)
}

@Composable
private fun ColumnScope.Content(student: StudentData, now: LocalDateTime, actions: HomeActions) {
    val summary = remember(student, now) { student.homeSummary(now) }
    if (summary.nextClass != null) ClassSign(summary.nextClass, now, actions.onSchedule)
    Shortcuts(actions)

    if (student.sigUpdatedAt != null && student.subjects.isEmpty()) {
        EmptyCard(stringResource(R.string.home_no_subjects), Modifier.padding(top = 24.dp))
    }
    if (summary.openSubjects.isNotEmpty()) {
        Section(R.string.home_open_subjects, actions.onGrades.takeIf { summary.hasMoreOpenSubjects })
        ListCard(summary.openSubjects) { (subject, standing) ->
            SubjectRow(subject.code, subject.name, standing, { actions.onSubject(subject.enrollmentId) })
        }
    }
    if (student.subjects.isNotEmpty() || summary.activities.isNotEmpty()) {
        Section(R.string.tab_activities, actions.onActivities)
        if (summary.activities.isEmpty()) {
            EmptyCard(stringResource(R.string.home_no_activities))
        } else {
            val names = student.subjects.associate { it.code to it.name }
            ListCard(summary.activities) { activity ->
                UpcomingActivity(activity, names[activity.subjectCode], now.toLocalDate(), actions.onActivities)
            }
        }
    }
}

@Composable
private fun UpcomingActivity(activity: Activity, subjectName: String?, today: LocalDate, onClick: () -> Unit) {
    val due = activity.due ?: return
    val isNear = due.date <= today.plusDays(1)
    ActivityRow(
        title = activity.title,
        subject = subjectName ?: activity.subjectCode.orEmpty(),
        look = when (activity.kind) {
            ActivityKind.EXAM -> if (isNear) ActivityLook.EXAM_NEAR else ActivityLook.EXAM
            ActivityKind.DELIVERY -> if (isNear) ActivityLook.DELIVERY_NEAR else ActivityLook.DELIVERY
        },
        date = due.date,
        status = due.date.asDueDay(today),
        onClick = onClick,
        value = listOfNotNull(
            due.time?.asHour(),
            activity.weightPercent?.let { stringResource(R.string.points_value, it.asGrade()) }
        ).joinToString(" · ").ifEmpty { null }
    )
}

/** A placa verde do campus: onde é a aula de agora ou a próxima. */
@Composable
private fun ClassSign(next: UpcomingClass, now: LocalDateTime, onClick: () -> Unit) {
    val colors = AppTheme.colors
    val session = next.session
    val interactionSource = remember { MutableInteractionSource() }
    Column(
        Modifier
            .padding(top = 24.dp)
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

private fun LocalDateTime.minutesUntil(end: LocalDateTime) =
    Duration.between(truncatedTo(ChronoUnit.MINUTES), end).toMinutes().toInt()

@Composable
private fun Shortcuts(actions: HomeActions) {
    FlowRow(
        Modifier.padding(top = 24.dp).fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        maxItemsInEachRow = if (isLargeText()) 2 else 4
    ) {
        val modifier = Modifier.weight(1f)
        Shortcut(R.drawable.ic_grades, stringResource(R.string.tab_grades), actions.onGrades, modifier)
        Shortcut(R.drawable.ic_clock, stringResource(R.string.home_today_classes), actions.onSchedule, modifier)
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

/** A linha tem 48 dp pra "Ver todas" ser fácil de tocar, e isso já dá o respiro em volta. */
@Composable
private fun Section(title: Int, onSeeAll: (() -> Unit)?) {
    Row(
        Modifier.padding(top = 12.dp).fillMaxWidth().heightIn(min = 48.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        SectionHeader(stringResource(title), Modifier.weight(1f))
        if (onSeeAll != null) {
            Box(
                Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(role = Role.Button, onClick = onSeeAll)
                    .heightIn(min = 48.dp)
                    .padding(start = 12.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(stringResource(R.string.home_see_all), color = AppTheme.colors.accent, style = AppType.labelField)
            }
        }
    }
}

@Composable
private fun EmptyCard(text: String, modifier: Modifier = Modifier) {
    ListCard(listOf(text), modifier) {
        Text(it, Modifier.padding(16.dp), AppTheme.colors.secondaryText, style = AppType.bodyMedium)
    }
}

@Composable
private fun Skeleton() {
    Box(
        Modifier
            .padding(top = 24.dp)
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

private fun Instant.toLocal(): LocalDateTime = atZone(ZoneId.systemDefault()).toLocalDateTime()
