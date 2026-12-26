package io.github.fernandoscarabeli.uflamobile.ui.grades

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import io.github.fernandoscarabeli.uflamobile.R
import io.github.fernandoscarabeli.uflamobile.data.StudentData
import io.github.fernandoscarabeli.uflamobile.domain.GradeGroup
import io.github.fernandoscarabeli.uflamobile.domain.hasNewGrade
import io.github.fernandoscarabeli.uflamobile.domain.inGroup
import io.github.fernandoscarabeli.uflamobile.ui.UpdateState
import io.github.fernandoscarabeli.uflamobile.ui.components.EmptyCard
import io.github.fernandoscarabeli.uflamobile.ui.components.ListCard
import io.github.fernandoscarabeli.uflamobile.ui.components.RefreshStatus
import io.github.fernandoscarabeli.uflamobile.ui.components.RoundIconButton
import io.github.fernandoscarabeli.uflamobile.ui.components.ScreenColumn
import io.github.fernandoscarabeli.uflamobile.ui.components.SectionTitle
import io.github.fernandoscarabeli.uflamobile.ui.components.SegmentedSelector
import io.github.fernandoscarabeli.uflamobile.ui.components.SkeletonRow
import io.github.fernandoscarabeli.uflamobile.ui.components.SubjectRow
import io.github.fernandoscarabeli.uflamobile.ui.sigStatus
import io.github.fernandoscarabeli.uflamobile.ui.theme.AppTheme
import io.github.fernandoscarabeli.uflamobile.ui.theme.AppType
import java.time.LocalDate

private enum class GradeFilter(@param:StringRes val label: Int, val groups: List<GradeGroup>) {
    ALL(R.string.grades_all, GradeGroup.entries),
    OPEN(R.string.grades_open, listOf(GradeGroup.OPEN)),
    PASSED(R.string.grades_passed, listOf(GradeGroup.PASSED)),
    NOT_GRADED(R.string.grades_not_graded, listOf(GradeGroup.NOT_GRADED))
}

private val GradeGroup.title: Int
    get() = when (this) {
        GradeGroup.OPEN -> R.string.grades_open
        GradeGroup.PASSED -> R.string.grades_passed
        GradeGroup.NOT_GRADED -> R.string.grades_not_graded
        GradeGroup.FAILED -> R.string.grades_failed
    }

/** Todas as matérias, separadas por situação. [onSubject] recebe a matrícula na turma. */
@Composable
fun GradesScreen(
    student: StudentData,
    update: UpdateState,
    today: LocalDate,
    onRefresh: () -> Unit,
    onSubject: (String) -> Unit
) {
    var filter by rememberSaveable { mutableStateOf(GradeFilter.ALL) }
    ScreenColumn {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f), Arrangement.spacedBy(2.dp)) {
                update.sigStatus(student.sigUpdatedAt, today)?.let { RefreshStatus(it, onRefresh) }
                Text(
                    stringResource(R.string.tab_grades),
                    Modifier.semantics { heading() },
                    AppTheme.colors.text,
                    style = AppType.titleLarge
                )
            }
            RoundIconButton(
                R.drawable.ic_refresh,
                stringResource(R.string.home_refresh),
                onRefresh,
                isEnabled = !update.isUpdating
            )
        }
        when {
            student.subjects.isNotEmpty() -> {
                SegmentedSelector(
                    GradeFilter.entries.map { stringResource(it.label) },
                    filter.ordinal,
                    { filter = GradeFilter.entries[it] },
                    Modifier.padding(top = 20.dp)
                )
                Groups(student, filter, today, onSubject)
            }

            student.sigUpdatedAt != null ->
                EmptyCard(stringResource(R.string.home_no_subjects), Modifier.padding(top = 24.dp))

            update.sigError == null -> ListCard(List(6) { it }, Modifier.padding(top = 24.dp)) { SkeletonRow() }
        }
    }
}

@Composable
private fun Groups(student: StudentData, filter: GradeFilter, today: LocalDate, onSubject: (String) -> Unit) {
    val groups = filter.groups.map { it to student.subjects.inGroup(it) }.filter { (_, items) -> items.isNotEmpty() }
    if (groups.isEmpty()) {
        EmptyCard(stringResource(R.string.grades_none_here), Modifier.padding(top = 20.dp))
    }
    groups.forEach { (group, items) ->
        SectionTitle(stringResource(group.title), count = items.size)
        ListCard(items) { (subject, standing) ->
            SubjectRow(
                subject.code,
                subject.name,
                standing,
                onClick = { onSubject(subject.enrollmentId) },
                isNew = subject.hasNewGrade(today)
            )
        }
    }
}
