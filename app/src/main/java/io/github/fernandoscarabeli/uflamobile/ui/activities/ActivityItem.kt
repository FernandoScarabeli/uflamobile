package io.github.fernandoscarabeli.uflamobile.ui.activities

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import io.github.fernandoscarabeli.uflamobile.R
import io.github.fernandoscarabeli.uflamobile.data.StudentData
import io.github.fernandoscarabeli.uflamobile.domain.Activity
import io.github.fernandoscarabeli.uflamobile.domain.ActivityKind
import io.github.fernandoscarabeli.uflamobile.domain.ActivityStage
import io.github.fernandoscarabeli.uflamobile.domain.isMissedAt
import io.github.fernandoscarabeli.uflamobile.domain.isNewOn
import io.github.fernandoscarabeli.uflamobile.domain.stageAt
import io.github.fernandoscarabeli.uflamobile.ui.asDueDay
import io.github.fernandoscarabeli.uflamobile.ui.asGrade
import io.github.fernandoscarabeli.uflamobile.ui.asHour
import io.github.fernandoscarabeli.uflamobile.ui.asText
import io.github.fernandoscarabeli.uflamobile.ui.components.ActivityLook
import io.github.fernandoscarabeli.uflamobile.ui.components.ActivityRow
import java.time.LocalDate
import java.time.LocalDateTime

fun Activity.lookAt(now: LocalDateTime): ActivityLook {
    val isNear = due != null && due.date <= now.toLocalDate().plusDays(1)
    return when (stageAt(now)) {
        ActivityStage.DONE -> ActivityLook.DONE

        ActivityStage.LATE -> ActivityLook.LATE

        ActivityStage.PENDING -> when (kind) {
            ActivityKind.EXAM -> if (isNear) ActivityLook.EXAM_NEAR else ActivityLook.EXAM
            ActivityKind.DELIVERY -> if (isNear) ActivityLook.DELIVERY_NEAR else ActivityLook.DELIVERY
        }
    }
}

/** Nome da matéria da atividade, ou o código se ela não estiver no SIG. */
@Composable
fun StudentData.subjectNameOf(activity: Activity): String {
    val code = activity.subjectCode ?: return stringResource(R.string.activity_no_subject)
    return subjects.find { it.code == code }?.name ?: code
}

/** Uma atividade na lista ou nas feitas. */
@Composable
fun ActivityItem(activity: Activity, subjectName: String, now: LocalDateTime, onClick: () -> Unit) {
    val today = now.toLocalDate()
    val look = activity.lookAt(now)
    val isDone = look == ActivityLook.DONE
    val isMissed = activity.isMissedAt(now)
    ActivityRow(
        title = activity.title,
        subject = subjectName,
        look = look,
        date = activity.due?.date,
        status = when {
            isMissed -> stringResource(R.string.activity_not_sent)

            isDone -> activity.grade?.asGrade()
                ?: if (activity.isHandedIn) stringResource(R.string.activity_handed_in) else null

            else -> activity.pendingStatus(look, today)
        },
        onClick = onClick,
        value = activity.weightPercent?.let { stringResource(R.string.points_value, it.asGrade()) },
        tag = when {
            activity.changedDue != null -> stringResource(R.string.tag_changed)
            !isDone && activity.firstSeenOn.isNewOn(today) -> stringResource(R.string.tag_new)
            else -> null
        },
        isAction = !isDone && activity.due == null,
        isMissed = isMissed
    )
}

/** A placa já mostra o dia, então aqui só entra o que ela não diz. */
@Composable
private fun Activity.pendingStatus(look: ActivityLook, today: LocalDate): String? = when {
    due == null -> stringResource(R.string.activity_set_date)
    look == ActivityLook.LATE -> stringResource(R.string.activity_late)
    due.date <= today.plusDays(1) -> due.asText(today)
    else -> due.time?.asHour()
}

/** Uma atividade no Início, onde não há um título dizendo a semana. */
@Composable
fun UpcomingActivityItem(activity: Activity, subjectName: String, now: LocalDateTime, onClick: () -> Unit) {
    val worth = activity.weightPercent?.let { stringResource(R.string.points_value, it.asGrade()) }
    ActivityRow(
        title = activity.title,
        subject = subjectName,
        look = activity.lookAt(now),
        date = activity.due?.date,
        status = activity.due?.date?.asDueDay(now.toLocalDate()),
        onClick = onClick,
        value = listOfNotNull(activity.due?.time?.asHour(), worth).joinToString(" · ").ifEmpty { null }
    )
}
