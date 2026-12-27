package io.github.fernandoscarabeli.uflamobile.ui.absences

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.draw.clip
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
import io.github.fernandoscarabeli.uflamobile.domain.Subject
import io.github.fernandoscarabeli.uflamobile.domain.lastClassDays
import io.github.fernandoscarabeli.uflamobile.ui.asDayMonth
import io.github.fernandoscarabeli.uflamobile.ui.asHour
import io.github.fernandoscarabeli.uflamobile.ui.capitalized
import io.github.fernandoscarabeli.uflamobile.ui.components.AnimatedSwap
import io.github.fernandoscarabeli.uflamobile.ui.components.AppButton
import io.github.fernandoscarabeli.uflamobile.ui.components.AppSheet
import io.github.fernandoscarabeli.uflamobile.ui.components.ButtonLook
import io.github.fernandoscarabeli.uflamobile.ui.components.ChoiceCard
import io.github.fernandoscarabeli.uflamobile.ui.components.DayDialog
import io.github.fernandoscarabeli.uflamobile.ui.components.EmptyCard
import io.github.fernandoscarabeli.uflamobile.ui.components.appScroll
import io.github.fernandoscarabeli.uflamobile.ui.longWeekday
import io.github.fernandoscarabeli.uflamobile.ui.theme.AppTheme
import io.github.fernandoscarabeli.uflamobile.ui.theme.AppType
import java.time.LocalDate

/** Marca faltas. Sem [enrollmentId], pergunta antes em quais matérias. */
@Composable
fun MarkAbsenceSheet(
    student: StudentData,
    today: LocalDate,
    enrollmentId: String?,
    /** O dia de cada matéria, pela matrícula na turma. */
    onMark: (Map<String, LocalDate>) -> Unit,
    onDismiss: () -> Unit
) {
    var chosenIds by rememberSaveable { mutableStateOf(listOfNotNull(enrollmentId)) }
    var isChoosingDays by rememberSaveable { mutableStateOf(enrollmentId != null) }

    AppSheet(onDismiss) { close ->
        AnimatedSwap(isChoosingDays, direction = { _, to -> if (to) 1 else -1 }) { isDayStep ->
            if (isDayStep) {
                DayStep(
                    student,
                    student.subjects.filter { it.enrollmentId in chosenIds },
                    today,
                    isSecondStep = enrollmentId == null,
                    onBack = { if (enrollmentId == null) isChoosingDays = false else close() },
                    onMark = {
                        onMark(it)
                        close()
                    }
                )
            } else {
                SubjectStep(
                    student,
                    today,
                    chosenIds,
                    onToggle = { chosenIds = if (it in chosenIds) chosenIds - it else chosenIds + it },
                    onContinue = { isChoosingDays = true }
                )
            }
        }
    }
}

@Composable
private fun Title(label: String?, title: String, subject: String? = null) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        if (label != null) Text(label, color = AppTheme.colors.secondaryText, style = AppType.labelStrong)
        Text(title, Modifier.semantics { heading() }, AppTheme.colors.text, style = AppType.titleMedium)
        if (subject != null) Text(subject, color = AppTheme.colors.secondaryText, style = AppType.body)
    }
}

/** As opções rolam e os botões ficam sempre à vista. */
@Composable
private fun ColumnScope.Options(content: @Composable ColumnScope.() -> Unit) = Column(
    Modifier
        .weight(1f, fill = false)
        .padding(vertical = 16.dp)
        .appScroll(),
    Arrangement.spacedBy(8.dp),
    content = content
)

@Composable
private fun ColumnScope.SubjectStep(
    student: StudentData,
    today: LocalDate,
    chosenIds: List<String>,
    onToggle: (String) -> Unit,
    onContinue: () -> Unit
) {
    val classesToday = student.classes.filter { it.dayOfWeek == today.dayOfWeek }.sortedBy { it.start }
    val firstClass = remember(student.subjects, classesToday) {
        student.subjects.mapNotNull { subject ->
            classesToday.find { it.subjectCode == subject.code }?.let { subject to it }
        }.sortedBy { (_, session) -> session.start }
    }
    val others = student.subjects - firstClass.map { it.first }.toSet()

    Title(stringResource(R.string.absence_step, 1), stringResource(R.string.absence_which_subject))
    Options {
        if (student.subjects.isEmpty()) EmptyCard(stringResource(R.string.home_no_subjects))
        if (firstClass.isNotEmpty()) GroupLabel(stringResource(R.string.absence_classes_today))
        firstClass.forEach { (subject, session) ->
            val id = subject.enrollmentId
            ChoiceCard(subject.name, id in chosenIds, { onToggle(id) }, detail = session.summary(), isMultiple = true)
        }
        if (firstClass.isNotEmpty() && others.isNotEmpty()) GroupLabel(stringResource(R.string.absence_other_subjects))
        others.forEach { subject ->
            val id = subject.enrollmentId
            ChoiceCard(subject.name, id in chosenIds, { onToggle(id) }, isMultiple = true)
        }
    }
    AppButton(
        stringResource(R.string.absence_continue),
        onContinue,
        Modifier.fillMaxWidth(),
        isEnabled = chosenIds.isNotEmpty()
    )
}

@Composable
private fun GroupLabel(text: String) = Text(
    text,
    Modifier.padding(top = 4.dp).semantics { heading() },
    AppTheme.colors.secondaryText,
    style = AppType.labelField
)

@Composable
private fun ClassSession.summary() = stringResource(R.string.absence_class_time, start.asHour(), end.asHour())

/** Os dias de cada matéria, já com a última aula escolhida. */
@Composable
private fun ColumnScope.DayStep(
    student: StudentData,
    subjects: List<Subject>,
    today: LocalDate,
    isSecondStep: Boolean,
    onBack: () -> Unit,
    onMark: (Map<String, LocalDate>) -> Unit
) {
    val classDays = remember(student.classes, student.markedAbsences, subjects, today) {
        subjects.associateWith { subject ->
            student.classes.filter { it.subjectCode == subject.code }
                .lastClassDays(today, except = student.markedAbsences[subject.enrollmentId].orEmpty())
        }
    }
    var picked by rememberSaveable { mutableStateOf(emptyMap<String, LocalDate>()) }
    // Continuam na lista mesmo se o aluno escolher outra opção depois.
    var otherDays by rememberSaveable { mutableStateOf(emptyMap<String, LocalDate>()) }
    var pickingId by rememberSaveable { mutableStateOf<String?>(null) }
    val days = subjects.mapNotNull { subject ->
        val day = picked[subject.enrollmentId] ?: classDays[subject]?.firstOrNull()?.first
        day?.let { subject.enrollmentId to it }
    }.toMap()

    val single = subjects.singleOrNull()
    Title(
        if (isSecondStep) stringResource(R.string.absence_step, 2) else null,
        stringResource(if (single != null) R.string.subject_mark_absence else R.string.absence_which_days),
        single?.name
    )
    Options {
        subjects.forEach { subject ->
            val id = subject.enrollmentId
            if (single == null) GroupLabel(subject.name)
            SubjectDays(
                classDays[subject].orEmpty(),
                otherDays[id],
                days[id],
                today,
                onPick = { picked = picked + (id to it) },
                onPickOther = { pickingId = id }
            )
        }
    }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        AppButton(
            stringResource(if (isSecondStep) R.string.back else R.string.cancel),
            onBack,
            Modifier.weight(1f),
            ButtonLook.TEXT
        )
        AppButton(
            pluralStringResource(R.plurals.absence_mark, subjects.size, subjects.size),
            { onMark(days) },
            Modifier.weight(1.4f),
            isEnabled = subjects.isNotEmpty() && days.size == subjects.size
        )
    }
    pickingId?.let { id ->
        DayDialog(
            today,
            isAvailable = { it <= today && it !in student.markedAbsences[id].orEmpty() },
            onPick = {
                otherDays = otherDays + (id to it)
                picked = picked + (id to it)
                pickingId = null
            },
            onDismiss = { pickingId = null }
        )
    }
}

@Composable
private fun SubjectDays(
    classDays: List<Pair<LocalDate, ClassSession>>,
    otherDay: LocalDate?,
    selected: LocalDate?,
    today: LocalDate,
    onPick: (LocalDate) -> Unit,
    onPickOther: () -> Unit
) = Column(Modifier.selectableGroup(), Arrangement.spacedBy(8.dp)) {
    classDays.forEach { (day, session) ->
        ChoiceCard(day.asAbsenceDay(today), selected == day, { onPick(day) }, detail = session.summary())
    }
    otherDay?.takeIf { day -> classDays.none { it.first == day } }?.let { day ->
        ChoiceCard(day.asAbsenceDay(today), selected == day, { onPick(day) })
    }
    val hasOptions = classDays.isNotEmpty() || otherDay != null
    OtherDayButton(
        stringResource(if (hasOptions) R.string.absence_other_day else R.string.absence_pick_day),
        onPickOther
    )
}

@Composable
private fun OtherDayButton(text: String, onClick: () -> Unit) {
    Row(
        Modifier
            .clip(RoundedCornerShape(8.dp))
            .clickable(role = Role.Button, onClick = onClick)
            .heightIn(min = 48.dp)
            .padding(horizontal = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(painterResource(R.drawable.ic_calendar), null, Modifier.size(20.dp), AppTheme.colors.accent)
        Text(text, color = AppTheme.colors.accent, style = AppType.labelField)
    }
}

/** "Hoje, segunda 07/12" ou "Quarta, 02/12". */
@Composable
private fun LocalDate.asAbsenceDay(today: LocalDate): String = if (this == today) {
    "${stringResource(R.string.today)}, ${longWeekday()} ${asDayMonth()}"
} else {
    "${longWeekday().capitalized()}, ${asDayMonth()}"
}
