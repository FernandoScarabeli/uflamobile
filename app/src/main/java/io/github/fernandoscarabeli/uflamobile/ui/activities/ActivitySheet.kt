package io.github.fernandoscarabeli.uflamobile.ui.activities

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import io.github.fernandoscarabeli.uflamobile.R
import io.github.fernandoscarabeli.uflamobile.domain.Activity
import io.github.fernandoscarabeli.uflamobile.domain.ActivityKind
import io.github.fernandoscarabeli.uflamobile.domain.ActivityOrigin
import io.github.fernandoscarabeli.uflamobile.domain.DueDate
import io.github.fernandoscarabeli.uflamobile.domain.Submission
import io.github.fernandoscarabeli.uflamobile.domain.canHandInAt
import io.github.fernandoscarabeli.uflamobile.ui.asDayMonth
import io.github.fernandoscarabeli.uflamobile.ui.asGrade
import io.github.fernandoscarabeli.uflamobile.ui.asHour
import io.github.fernandoscarabeli.uflamobile.ui.asText
import io.github.fernandoscarabeli.uflamobile.ui.components.ActivityLook
import io.github.fernandoscarabeli.uflamobile.ui.components.AppButton
import io.github.fernandoscarabeli.uflamobile.ui.components.AppSheet
import io.github.fernandoscarabeli.uflamobile.ui.components.ButtonLook
import io.github.fernandoscarabeli.uflamobile.ui.components.CardShape
import io.github.fernandoscarabeli.uflamobile.ui.components.DatePlate
import io.github.fernandoscarabeli.uflamobile.ui.theme.AppTheme
import io.github.fernandoscarabeli.uflamobile.ui.theme.AppType
import java.time.LocalDate
import java.time.LocalDateTime

class ActivitySheetActions(
    val onEdit: () -> Unit,
    val onDelete: () -> Unit,
    val onSetHandedIn: (Boolean) -> Unit,
    val onResolveChangedDue: (useNewDue: Boolean) -> Unit,
    val onOpenUrl: (String) -> Unit
)

/** Os detalhes de uma atividade. Se a data mudou na origem, primeiro pergunta com qual ficar. */
@Composable
fun ActivitySheet(
    activity: Activity,
    subjectName: String,
    now: LocalDateTime,
    actions: ActivitySheetActions,
    onDismiss: () -> Unit
) = AppSheet(onDismiss) { close ->
    val look = activity.lookAt(now)
    val today = now.toLocalDate()
    Column(Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState())) {
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
            DatePlate(activity.due?.date, look, isLarge = true)
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    activity.title,
                    Modifier.semantics { heading() },
                    AppTheme.colors.text,
                    style = AppType.titleMedium
                )
                Text(subjectName, color = AppTheme.colors.secondaryText, style = AppType.body)
            }
        }
        if (activity.changedDue != null) {
            ChangedDue(activity, activity.changedDue, today) { useNewDue ->
                actions.onResolveChangedDue(useNewDue)
                close()
            }
        } else {
            Details(activity, look, today)
            if (activity.url != null) {
                AppButton(
                    stringResource(R.string.open_moodle),
                    { actions.onOpenUrl(activity.url) },
                    Modifier.padding(top = 16.dp).fillMaxWidth(),
                    icon = R.drawable.ic_open
                )
            }
            if (activity.isHandedIn || activity.canHandInAt(now)) {
                AppButton(
                    stringResource(if (activity.isHandedIn) R.string.handed_in_unmark else R.string.handed_in_mark),
                    {
                        actions.onSetHandedIn(!activity.isHandedIn)
                        close()
                    },
                    Modifier.padding(top = 16.dp).fillMaxWidth(),
                    ButtonLook.OUTLINE,
                    if (activity.isHandedIn) R.drawable.ic_remove else R.drawable.ic_check
                )
            }
            Row(Modifier.padding(top = 16.dp), Arrangement.spacedBy(12.dp)) {
                AppButton(
                    stringResource(R.string.activity_edit),
                    {
                        onDismiss()
                        actions.onEdit()
                    },
                    Modifier.weight(1f),
                    ButtonLook.OUTLINE,
                    R.drawable.ic_edit
                )
                AppButton(
                    stringResource(R.string.activity_delete),
                    {
                        actions.onDelete()
                        close()
                    },
                    Modifier.weight(1f),
                    ButtonLook.DANGER,
                    R.drawable.ic_delete
                )
            }
        }
    }
}

@Composable
private fun Details(activity: Activity, look: ActivityLook, today: LocalDate) {
    val colors = AppTheme.colors
    val dueColor = when (look) {
        ActivityLook.EXAM_NEAR, ActivityLook.DELIVERY_NEAR -> colors.warning
        ActivityLook.LATE -> colors.error
        else -> colors.text
    }
    val due = stringResource(if (activity.kind == ActivityKind.EXAM) R.string.activity_when else R.string.activity_due)
    val rows = listOfNotNull(
        Triple(due, activity.due?.asText(today) ?: stringResource(R.string.activities_undated), dueColor),
        activity.grade?.let { Triple(stringResource(R.string.subject_grade), it.asGrade(), colors.text) },
        activity.weightPercent?.let {
            Triple(
                stringResource(R.string.activity_worth),
                stringResource(R.string.points_value, it.asGrade()),
                colors.text
            )
        },
        if (activity.isHandedIn) {
            Triple(
                stringResource(R.string.activity_submission),
                stringResource(R.string.submission_by_student),
                colors.text
            )
        } else {
            null
        } ?: activity.submission?.let {
            val state = when (it) {
                Submission.SENT -> R.string.submission_sent
                Submission.NOT_SENT -> R.string.submission_not_sent
                Submission.GRADED -> R.string.submission_graded
            }
            val color = if (look == ActivityLook.LATE) colors.error else colors.text
            Triple(stringResource(R.string.activity_submission), stringResource(state), color)
        } ?: Triple(stringResource(R.string.activity_origin), stringResource(activity.origin.label), colors.text)
    )
    Column(
        Modifier.padding(top = 20.dp).fillMaxWidth().border(1.dp, colors.border, CardShape).padding(1.dp)
    ) {
        rows.forEachIndexed { index, (label, value, color) ->
            if (index > 0) HorizontalDivider(color = colors.border)
            DetailRow(label, value, color)
        }
    }
}

private val ActivityOrigin.label: Int
    get() = when (this) {
        ActivityOrigin.SYLLABUS -> R.string.origin_syllabus
        ActivityOrigin.SIG -> R.string.origin_sig
        ActivityOrigin.MOODLE -> R.string.moodle
        ActivityOrigin.STUDENT -> R.string.origin_student
    }

@Composable
private fun DetailRow(label: String, value: String, color: Color) = Row(
    Modifier
        .fillMaxWidth()
        .semantics(mergeDescendants = true) {}
        .heightIn(min = 46.dp)
        .padding(horizontal = 16.dp, vertical = 12.dp),
    horizontalArrangement = Arrangement.spacedBy(16.dp),
    verticalAlignment = Alignment.CenterVertically
) {
    Text(label, color = AppTheme.colors.secondaryText, style = AppType.body)
    Text(value, Modifier.weight(1f), color, style = AppType.bodyStrong, textAlign = TextAlign.End)
}

@Composable
private fun ColumnScope.ChangedDue(
    activity: Activity,
    newDue: DueDate,
    today: LocalDate,
    onChoose: (useNewDue: Boolean) -> Unit
) {
    val colors = AppTheme.colors
    val undated = stringResource(R.string.due_undated)
    val fromMoodle = activity.origin == ActivityOrigin.MOODLE
    Row(
        Modifier
            .padding(top = 20.dp)
            .fillMaxWidth()
            .background(colors.warningBackground, CardShape)
            .semantics(mergeDescendants = true) {}
            .padding(16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(painterResource(R.drawable.ic_alert), null, Modifier.size(22.dp), colors.warning)
        Column(Modifier.padding(top = 2.dp), Arrangement.spacedBy(4.dp)) {
            Text(
                stringResource(
                    if (fromMoodle) R.string.changed_in_moodle else R.string.changed_in_syllabus,
                    newDue.asText(today)
                ),
                color = colors.text,
                style = AppType.bodyStrong
            )
            Text(
                stringResource(R.string.changed_yours, activity.due?.asText(today) ?: undated),
                color = colors.text,
                style = AppType.body
            )
        }
    }
    AppButton(
        stringResource(R.string.changed_use, newDue.differenceFrom(activity.due)),
        { onChoose(true) },
        Modifier.padding(top = 16.dp).fillMaxWidth()
    )
    AppButton(
        stringResource(R.string.changed_keep, activity.due?.differenceFrom(newDue) ?: undated),
        { onChoose(false) },
        Modifier.padding(top = 12.dp).fillMaxWidth(),
        ButtonLook.OUTLINE
    )
}

/** "12/12". Se o dia é o mesmo e só a hora mudou, "12/12 23:59". */
private fun DueDate.differenceFrom(other: DueDate?): String =
    listOfNotNull(date.asDayMonth(), time?.asHour().takeIf { date == other?.date }).joinToString(" ")
