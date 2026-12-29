package io.github.fernandoscarabeli.uflamobile.ui.absences

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import io.github.fernandoscarabeli.uflamobile.R
import io.github.fernandoscarabeli.uflamobile.data.StudentData
import io.github.fernandoscarabeli.uflamobile.domain.AbsenceCount
import io.github.fernandoscarabeli.uflamobile.domain.AbsenceLevel
import io.github.fernandoscarabeli.uflamobile.domain.Subject
import io.github.fernandoscarabeli.uflamobile.domain.absenceCount
import io.github.fernandoscarabeli.uflamobile.ui.TabHeader
import io.github.fernandoscarabeli.uflamobile.ui.UpdateState
import io.github.fernandoscarabeli.uflamobile.ui.components.AbsenceBar
import io.github.fernandoscarabeli.uflamobile.ui.components.AbsenceTotal
import io.github.fernandoscarabeli.uflamobile.ui.components.EmptyCard
import io.github.fernandoscarabeli.uflamobile.ui.components.FloatingAddButton
import io.github.fernandoscarabeli.uflamobile.ui.components.ListCard
import io.github.fernandoscarabeli.uflamobile.ui.components.Loading
import io.github.fernandoscarabeli.uflamobile.ui.components.MarkedDays
import io.github.fernandoscarabeli.uflamobile.ui.components.ScreenColumn
import io.github.fernandoscarabeli.uflamobile.ui.components.SkeletonRow
import io.github.fernandoscarabeli.uflamobile.ui.components.alertColor
import io.github.fernandoscarabeli.uflamobile.ui.theme.AppTheme
import io.github.fernandoscarabeli.uflamobile.ui.theme.AppType
import java.time.LocalDate

class AbsencesActions(
    val onRefresh: () -> Unit,
    val onMark: () -> Unit,
    val onUnmark: (enrollmentId: String, day: LocalDate) -> Unit
)

/** As faltas de cada matéria contra o limite, com as mais críticas em cima. */
@Composable
fun AbsencesScreen(
    student: StudentData,
    update: UpdateState,
    today: LocalDate,
    actions: AbsencesActions,
    hasNotice: Boolean = false
) {
    val counts = remember(student.subjects, student.markedAbsences) {
        student.subjects
            .map { it to it.absenceCount(student.markedAbsences[it.enrollmentId].orEmpty()) }
            .sortedByDescending { (_, count) -> count.level }
    }
    var openIds by rememberSaveable { mutableStateOf(emptyList<String>()) }
    Box(Modifier.fillMaxSize()) {
        ScreenColumn {
            TabHeader(stringResource(R.string.absences), student, update, today, actions.onRefresh, usesMoodle = false)
            if (student.sigUpdatedAt == null && update.sigError == null) {
                Loading(Modifier.padding(top = 20.dp)) { ListCard(List(6) { it }) { SkeletonRow() } }
                return@ScreenColumn
            }
            if (counts.isEmpty()) {
                val reason = if (student.sigUpdatedAt == null) R.string.absences_no_data else R.string.home_no_subjects
                EmptyCard(stringResource(reason), Modifier.padding(top = 20.dp))
                return@ScreenColumn
            }
            ListCard(counts, Modifier.padding(top = 20.dp)) { (subject, count) ->
                val id = subject.enrollmentId
                SubjectAbsences(
                    subject,
                    count,
                    student.markedAbsences[id].orEmpty(),
                    isOpen = id in openIds,
                    onToggle = { openIds = if (id in openIds) openIds - id else openIds + id },
                    onUnmark = { actions.onUnmark(id, it) }
                )
            }
            // O fim da lista não pode ficar embaixo do botão.
            Spacer(Modifier.height(72.dp))
        }
        if (counts.isNotEmpty()) {
            FloatingAddButton(
                stringResource(R.string.subject_mark_absence),
                actions.onMark,
                hasNotice,
                Modifier.align(Alignment.BottomEnd)
            )
        }
    }
}

@Composable
private fun SubjectAbsences(
    subject: Subject,
    count: AbsenceCount,
    marked: Set<LocalDate>,
    isOpen: Boolean,
    onToggle: () -> Unit,
    onUnmark: (LocalDate) -> Unit
) {
    val colors = AppTheme.colors
    val hasDetails = count.fromSig > 0 || marked.isNotEmpty()
    val toggleLabel = stringResource(if (isOpen) R.string.absences_hide_days else R.string.absences_show_days)
    val background = if (count.level == AbsenceLevel.OVER_LIMIT) colors.errorBackground else Color.Transparent
    Column(Modifier.fillMaxWidth().background(background)) {
        Column(
            Modifier
                .fillMaxWidth()
                .then(
                    if (hasDetails) {
                        Modifier.clickable(onClickLabel = toggleLabel, role = Role.Button, onClick = onToggle)
                    } else {
                        Modifier.semantics(mergeDescendants = true) {}
                    }
                )
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(subject.name, Modifier.weight(1f).alignByBaseline(), colors.text, style = AppType.bodyStrong)
                AbsenceTotal(count)
            }
            AbsenceBar(count)
            Situation(subject.credits, count, hasDetails, isOpen)
        }
        if (hasDetails && isOpen) {
            Column(
                Modifier.padding(start = 16.dp, end = 16.dp, bottom = 10.dp),
                Arrangement.spacedBy(8.dp)
            ) {
                if (count.fromSig > 0) {
                    Text(
                        pluralStringResource(R.plurals.absences_in_sig, count.fromSig, count.fromSig),
                        color = colors.secondaryText,
                        style = AppType.labelMedium
                    )
                }
                if (marked.isNotEmpty()) MarkedDays(marked, onUnmark)
            }
        }
    }
}

private const val ARROW_DOWN = 90f
private const val ARROW_UP = -90f

/** Quanto ainda dá pra faltar, os créditos que definem o limite e a seta de quem tem o que abrir. */
@Composable
private fun Situation(credits: Int?, count: AbsenceCount, hasDetails: Boolean, isOpen: Boolean) {
    val colors = AppTheme.colors
    val alert = count.level.alertColor()
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
        if (alert != null) Icon(painterResource(R.drawable.ic_alert), null, Modifier.size(16.dp), alert)
        Text(count.situation(), Modifier.weight(1f), alert ?: colors.secondaryText, style = AppType.labelMedium)
        if (credits != null) {
            Text(
                pluralStringResource(R.plurals.absences_credits, credits, credits),
                color = colors.secondaryText,
                style = AppType.label
            )
        }
        // Sem o que abrir, o espaço continua pra os créditos ficarem alinhados.
        Box(Modifier.size(16.dp)) {
            if (hasDetails) {
                val rotation = if (isOpen) ARROW_UP else ARROW_DOWN
                Icon(painterResource(R.drawable.ic_forward), null, Modifier.rotate(rotation), colors.tertiaryText)
            }
        }
    }
}

@Composable
private fun AbsenceCount.situation(): String {
    val left = remaining ?: return stringResource(R.string.absences_no_limit)
    return when (level) {
        AbsenceLevel.OVER_LIMIT -> stringResource(R.string.absences_over_limit)
        AbsenceLevel.AT_LIMIT -> stringResource(R.string.absences_at_limit)
        else -> pluralStringResource(R.plurals.absences_left, left, left)
    }
}
