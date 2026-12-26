package io.github.fernandoscarabeli.uflamobile.ui.subject

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.layout
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import io.github.fernandoscarabeli.uflamobile.R
import io.github.fernandoscarabeli.uflamobile.data.StudentData
import io.github.fernandoscarabeli.uflamobile.domain.Assessment
import io.github.fernandoscarabeli.uflamobile.domain.GradeStanding
import io.github.fernandoscarabeli.uflamobile.domain.Subject
import io.github.fernandoscarabeli.uflamobile.domain.UpcomingClass
import io.github.fernandoscarabeli.uflamobile.domain.absenceCount
import io.github.fernandoscarabeli.uflamobile.domain.assessmentsById
import io.github.fernandoscarabeli.uflamobile.domain.currentOrNext
import io.github.fernandoscarabeli.uflamobile.domain.gradeStanding
import io.github.fernandoscarabeli.uflamobile.domain.isNewOn
import io.github.fernandoscarabeli.uflamobile.domain.onlyPending
import io.github.fernandoscarabeli.uflamobile.domain.pointsOrNull
import io.github.fernandoscarabeli.uflamobile.ui.asDayMonth
import io.github.fernandoscarabeli.uflamobile.ui.asDueDay
import io.github.fernandoscarabeli.uflamobile.ui.asGrade
import io.github.fernandoscarabeli.uflamobile.ui.asHour
import io.github.fernandoscarabeli.uflamobile.ui.asNeededGrade
import io.github.fernandoscarabeli.uflamobile.ui.capitalized
import io.github.fernandoscarabeli.uflamobile.ui.components.AbsenceHeader
import io.github.fernandoscarabeli.uflamobile.ui.components.AbsenceMeter
import io.github.fernandoscarabeli.uflamobile.ui.components.AppButton
import io.github.fernandoscarabeli.uflamobile.ui.components.AssessmentRow
import io.github.fernandoscarabeli.uflamobile.ui.components.ButtonLook
import io.github.fernandoscarabeli.uflamobile.ui.components.EmptyCard
import io.github.fernandoscarabeli.uflamobile.ui.components.GradeBar
import io.github.fernandoscarabeli.uflamobile.ui.components.ListCard
import io.github.fernandoscarabeli.uflamobile.ui.components.PASSING_MARK
import io.github.fernandoscarabeli.uflamobile.ui.components.Plate
import io.github.fernandoscarabeli.uflamobile.ui.components.ScreenColumn
import io.github.fernandoscarabeli.uflamobile.ui.components.SectionTitle
import io.github.fernandoscarabeli.uflamobile.ui.components.Tag
import io.github.fernandoscarabeli.uflamobile.ui.shortWeekday
import io.github.fernandoscarabeli.uflamobile.ui.theme.AppTheme
import io.github.fernandoscarabeli.uflamobile.ui.theme.AppType
import java.time.LocalDate
import java.time.LocalDateTime
import kotlin.math.roundToInt

private const val PASSING_LABEL = "60"

class SubjectActions(
    val onBack: () -> Unit,
    val onMaterials: () -> Unit,
    val onMarkAbsence: () -> Unit,
    val onUnmarkAbsence: (LocalDate) -> Unit
)

/** Uma matéria: nota, quanto falta, avaliações, faltas e próxima aula. */
@Composable
fun SubjectScreen(student: StudentData, subject: Subject, now: LocalDateTime, actions: SubjectActions) {
    val today = now.toLocalDate()
    val standing = subject.gradeStanding()
    // A data que vale é a da atividade, que o aluno pode ter mudado.
    val dueDates = (student.activities.active + student.activities.deleted).associate { it.id to it.due?.date }
    val materials = student.materials.filter { it.subjectCode == subject.code }
    val nextClass = student.classes.filter { it.subjectCode == subject.code }.currentOrNext(now)

    ScreenColumn {
        BackButton(actions.onBack)
        Title(subject)
        if (standing != GradeStanding.NotGraded) GradeCard(standing, isFinal = subject.officialGrade != null)
        WhatIsMissing(subject, standing, dueDates, today)
        Assessments(subject, standing, dueDates, today)
        if (materials.isNotEmpty()) MaterialsLink(materials.any { it.firstSeenOn.isNewOn(today) }, actions.onMaterials)
        Absences(student, subject, actions)
        if (nextClass != null) NextClass(nextClass)
    }
}

@Composable
private fun BackButton(onClick: () -> Unit) {
    val colors = AppTheme.colors
    Row(
        Modifier
            .clip(CircleShape)
            .background(colors.surface)
            .border(1.dp, colors.border, CircleShape)
            .clickable(role = Role.Button, onClick = onClick)
            .heightIn(min = 48.dp)
            .padding(start = 10.dp, end = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(painterResource(R.drawable.ic_back), null, Modifier.size(22.dp), colors.text)
        Text(stringResource(R.string.back), Modifier.padding(top = 3.dp), colors.text, style = AppType.bodyStrong)
    }
}

@Composable
private fun Title(subject: Subject) {
    Column(Modifier.padding(top = 20.dp), Arrangement.spacedBy(10.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Plate(subject.code)
            Text(
                stringResource(R.string.subject_class_group, subject.classGroup),
                color = AppTheme.colors.secondaryText,
                style = AppType.labelMedium
            )
        }
        Text(
            subject.name,
            Modifier.semantics { heading() },
            AppTheme.colors.text,
            style = AppType.titleLarge
        )
    }
}

@Composable
private fun GradeCard(standing: GradeStanding, isFinal: Boolean) {
    val points = standing.pointsOrNull ?: return
    val colors = AppTheme.colors
    val maxPoints = when (standing) {
        is GradeStanding.InProgress -> standing.maxPoints
        is GradeStanding.OutOfReach -> standing.maxPoints
        else -> null
    }
    Column(
        Modifier
            .padding(top = 22.dp)
            .fillMaxWidth()
            .background(colors.surface, RoundedCornerShape(16.dp))
            .border(1.dp, colors.border, RoundedCornerShape(16.dp))
            .padding(18.dp)
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(
                stringResource(if (isFinal) R.string.subject_final_grade else R.string.subject_grade),
                color = colors.secondaryText,
                style = AppType.labelMedium
            )
            if (standing is GradeStanding.Passed) Tag(stringResource(R.string.grades_passed))
        }
        Row(Modifier.padding(top = 10.dp), Arrangement.spacedBy(6.dp)) {
            Text(points.asGrade(), Modifier.alignByBaseline(), colors.text, style = AppType.numberLarge)
            Text(
                stringResource(R.string.subject_out_of_100),
                Modifier.alignByBaseline(),
                colors.secondaryText,
                style = AppType.bodyMedium
            )
        }
        // A legenda embaixo já diz o mesmo pra quem usa leitor de tela.
        Column(Modifier.clearAndSetSemantics {}) {
            Text(PASSING_LABEL, Modifier.centeredAt(PASSING_MARK), colors.text, style = AppType.captionStrong)
            GradeBar(standing, thickness = 10.dp)
        }
        FlowRow(
            Modifier.padding(top = 14.dp).fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            val barColor = if (standing is GradeStanding.Passed) colors.accent else colors.warningBar
            Legend(stringResource(R.string.subject_you_have), points.asGrade(), barColor)
            Legend(stringResource(R.string.subject_to_pass), PASSING_LABEL, colors.passingMark, isMark = true)
            if (maxPoints != null) {
                Legend(stringResource(R.string.subject_max_possible), maxPoints.asGrade(), colors.reachable)
            }
        }
    }
}

/** Centraliza num ponto da largura, de 0 a 1. */
private fun Modifier.centeredAt(fraction: Float) = fillMaxWidth().layout { measurable, constraints ->
    val placeable = measurable.measure(constraints.copy(minWidth = 0))
    layout(constraints.maxWidth, placeable.height) {
        placeable.place((constraints.maxWidth * fraction - placeable.width / 2f).roundToInt(), 0)
    }
}

@Composable
private fun Legend(label: String, value: String, color: Color, isMark: Boolean = false) {
    val colors = AppTheme.colors
    Column(Modifier.semantics(mergeDescendants = true) {}, Arrangement.spacedBy(2.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
            Spacer(Modifier.size(if (isMark) 2.dp else 10.dp, 10.dp).background(color, RoundedCornerShape(3.dp)))
            Text(label, color = colors.secondaryText, style = AppType.caption)
        }
        Text(value, color = colors.text, style = AppType.bodyStrong)
    }
}

/** O destaque laranja: quanto tirar, ou o que resta quando a conta não fecha mais. */
@Composable
private fun WhatIsMissing(
    subject: Subject,
    standing: GradeStanding,
    dueDates: Map<String, LocalDate?>,
    today: LocalDate
) {
    val message: String
    val detail: String?
    when (standing) {
        GradeStanding.NotGraded, is GradeStanding.Passed -> return

        is GradeStanding.InProgress -> {
            val only = standing.onlyPending
            val needed = standing.neededGrade.asNeededGrade()
            message = if (only != null) {
                stringResource(R.string.subject_need_one, needed, only.name)
            } else {
                stringResource(R.string.subject_need_average, needed)
            }
            val id = subject.assessmentsById().entries.find { it.value === only }?.key
            detail = dueDates[id]?.asDueDay(today)
        }

        is GradeStanding.OutOfReach -> {
            message = stringResource(R.string.subject_out_of_reach)
            detail = subject.makeUpExams(today)
        }

        is GradeStanding.BelowPassing -> {
            message = stringResource(R.string.subject_below)
            detail = if (subject.officialGrade == null) subject.makeUpExams(today) else null
        }
    }
    val colors = AppTheme.colors
    Row(
        Modifier
            .padding(top = 22.dp)
            .fillMaxWidth()
            .background(colors.warningBackground, RoundedCornerShape(16.dp))
            .semantics(mergeDescendants = true) {}
            .padding(16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(painterResource(R.drawable.ic_alert), null, Modifier.size(22.dp), colors.warning)
        Column(Modifier.padding(top = 2.dp), Arrangement.spacedBy(4.dp)) {
            Text(message, color = colors.text, style = AppType.bodyStrong)
            if (detail != null) Text(detail, color = colors.text, style = AppType.body)
        }
    }
}

@Composable
private fun Subject.makeUpExams(today: LocalDate): String? = syllabus?.makeUpExams.orEmpty()
    .filter { it.date >= today }
    .map { "${it.name} · ${it.date.asDueDay(today)}" }
    .joinToString("\n")
    .ifEmpty { null }

@Composable
private fun Assessments(
    subject: Subject,
    standing: GradeStanding,
    dueDates: Map<String, LocalDate?>,
    today: LocalDate
) {
    SectionTitle(stringResource(R.string.subject_assessments))
    val assessments = subject.assessmentsById().entries.toList()
    if (assessments.isEmpty()) {
        EmptyCard(stringResource(R.string.subject_no_assessments))
        return
    }
    ListCard(assessments.withIndex().toList()) { (index, entry) ->
        val (id, assessment) = entry
        val date = if (assessment.grade != null) {
            assessment.sigDate?.asDayMonth()
        } else {
            dueDates[id]?.asDueDay(today)
        }
        val worth = stringResource(R.string.subject_worth, assessment.weightPercent.asGrade())
        AssessmentRow(
            label = "A${index + 1}",
            name = assessment.name,
            detail = listOfNotNull(worth, date).joinToString(" · "),
            grade = assessment.grade,
            note = assessment.note(standing),
            isNew = assessment.grade != null && assessment.gradeReleasedOn.isNewOn(today)
        )
    }
}

private const val PERCENT = 100

@Composable
private fun Assessment.note(standing: GradeStanding): String? = when {
    grade != null -> stringResource(R.string.subject_gained, (grade * weightPercent / PERCENT).asGrade())

    standing is GradeStanding.InProgress && standing.onlyPending === this ->
        stringResource(R.string.subject_needed, standing.neededGrade.asNeededGrade())

    else -> null
}

@Composable
private fun MaterialsLink(hasNew: Boolean, onClick: () -> Unit) {
    val colors = AppTheme.colors
    ListCard(listOf(hasNew), Modifier.padding(top = 22.dp)) {
        Row(
            Modifier.fillMaxWidth().clickable(role = Role.Button, onClick = onClick).padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(painterResource(R.drawable.ic_document), null, Modifier.size(22.dp), colors.secondaryText)
            Text(
                stringResource(R.string.subject_materials),
                Modifier.weight(1f),
                colors.text,
                style = AppType.bodyStrong
            )
            if (it) Tag(stringResource(R.string.tag_new))
            Icon(painterResource(R.drawable.ic_forward), null, Modifier.size(20.dp), colors.tertiaryText)
        }
    }
}

@Composable
private fun Absences(student: StudentData, subject: Subject, actions: SubjectActions) {
    val marked = student.markedAbsences[subject.enrollmentId].orEmpty()
    val count = subject.absenceCount(marked)
    AbsenceHeader(count, Modifier.padding(top = 22.dp, bottom = 10.dp))
    ListCard(listOf(count)) {
        Column(Modifier.padding(16.dp), Arrangement.spacedBy(14.dp)) {
            AbsenceMeter(it)
            if (marked.isNotEmpty()) MarkedDays(marked.sortedDescending(), actions.onUnmarkAbsence)
            AppButton(
                stringResource(R.string.subject_mark_absence),
                actions.onMarkAbsence,
                Modifier.fillMaxWidth(),
                ButtonLook.OUTLINE,
                R.drawable.ic_add
            )
        }
    }
}

/** Os dias que o aluno marcou. Tocar tira a falta. */
@Composable
private fun MarkedDays(days: List<LocalDate>, onUnmark: (LocalDate) -> Unit) {
    val colors = AppTheme.colors
    val unmark = stringResource(R.string.absence_unmark)
    Column {
        Text(stringResource(R.string.absence_marked_by_you), color = colors.secondaryText, style = AppType.labelMedium)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            days.forEach { day ->
                Row(
                    Modifier
                        .clip(CircleShape)
                        .clickable(onClickLabel = unmark, role = Role.Button) { onUnmark(day) }
                        // 48 dp de toque em volta de uma etiqueta de 36.
                        .padding(vertical = 6.dp)
                        .heightIn(min = 36.dp)
                        .background(colors.pill, CircleShape)
                        .padding(start = 14.dp, end = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val text = "${day.shortWeekday().capitalized()} ${day.asDayMonth()}"
                    Text(text, Modifier.padding(top = 2.dp), colors.onPill, style = AppType.labelStrong)
                    Icon(painterResource(R.drawable.ic_remove), null, Modifier.size(16.dp), colors.onPill)
                }
            }
        }
    }
}

@Composable
private fun NextClass(next: UpcomingClass) {
    val colors = AppTheme.colors
    val session = next.session
    ListCard(listOf(session), Modifier.padding(top = 22.dp)) {
        Row(
            Modifier
                .fillMaxWidth()
                .semantics(mergeDescendants = true) {}
                .padding(horizontal = 16.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(painterResource(R.drawable.ic_place), null, Modifier.size(22.dp), colors.accent)
            Column(Modifier.weight(1f), Arrangement.spacedBy(2.dp)) {
                val day = next.startsAt.toLocalDate().shortWeekday().capitalized()
                Text("$day ${it.start.asHour()}", color = colors.text, style = AppType.bodyStrong)
                it.place?.let { place -> Text(place, color = colors.secondaryText, style = AppType.label) }
            }
            Plate(it.room)
        }
    }
}
