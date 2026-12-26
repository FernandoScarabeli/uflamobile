package io.github.fernandoscarabeli.uflamobile.ui.absences

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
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
import io.github.fernandoscarabeli.uflamobile.ui.components.AppButton
import io.github.fernandoscarabeli.uflamobile.ui.components.ButtonLook
import io.github.fernandoscarabeli.uflamobile.ui.components.ChoiceCard
import io.github.fernandoscarabeli.uflamobile.ui.components.EmptyCard
import io.github.fernandoscarabeli.uflamobile.ui.longWeekday
import io.github.fernandoscarabeli.uflamobile.ui.theme.AppTheme
import io.github.fernandoscarabeli.uflamobile.ui.theme.AppType
import java.time.LocalDate
import kotlinx.coroutines.launch

/** Marca uma falta. Sem [enrollmentId], pergunta antes em qual matéria. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MarkAbsenceSheet(
    student: StudentData,
    today: LocalDate,
    enrollmentId: String?,
    onMark: (enrollmentId: String, day: LocalDate) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberBottomSheetState(SheetValue.Hidden, setOf(SheetValue.Hidden, SheetValue.Expanded))
    val scope = rememberCoroutineScope()
    val close: () -> Unit = { scope.launch { sheetState.hide() }.invokeOnCompletion { onDismiss() } }
    var chosenId by rememberSaveable { mutableStateOf(enrollmentId) }
    val subject = student.subjects.find { it.enrollmentId == chosenId }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = AppTheme.colors.surface,
        scrimColor = Color.Black.copy(alpha = 0.55f),
        dragHandle = {
            Spacer(Modifier.padding(top = 12.dp).size(36.dp, 4.dp).background(AppTheme.colors.border, CircleShape))
        }
    ) {
        Column(Modifier.padding(start = 20.dp, top = 16.dp, end = 20.dp, bottom = 20.dp)) {
            if (subject == null) {
                SubjectStep(student, today, onContinue = { chosenId = it })
            } else {
                DayStep(
                    student,
                    subject,
                    today,
                    isSecondStep = enrollmentId == null,
                    onBack = { if (enrollmentId == null) chosenId = null else close() },
                    onMark = {
                        onMark(subject.enrollmentId, it)
                        close()
                    }
                )
            }
        }
    }
}

@Composable
private fun Title(label: String, title: String) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(label, color = AppTheme.colors.secondaryText, style = AppType.labelStrong)
        Text(title, Modifier.semantics { heading() }, AppTheme.colors.text, style = AppType.titleMedium)
    }
}

/** As opções rolam e os botões ficam sempre à vista. */
@Composable
private fun ColumnScope.Options(content: @Composable ColumnScope.() -> Unit) = Column(
    Modifier
        .weight(1f, fill = false)
        .padding(vertical = 16.dp)
        .verticalScroll(rememberScrollState())
        .selectableGroup(),
    Arrangement.spacedBy(8.dp),
    content = content
)

@Composable
private fun ColumnScope.SubjectStep(student: StudentData, today: LocalDate, onContinue: (String) -> Unit) {
    val classesToday = student.classes.filter { it.dayOfWeek == today.dayOfWeek }.sortedBy { it.start }
    val firstClass = remember(student.subjects, classesToday) {
        student.subjects.mapNotNull { subject ->
            classesToday.find { it.subjectCode == subject.code }?.let { subject to it }
        }.sortedBy { (_, session) -> session.start }
    }
    val others = student.subjects - firstClass.map { it.first }.toSet()
    var selected by rememberSaveable { mutableStateOf(firstClass.firstOrNull()?.first?.enrollmentId) }

    Title(stringResource(R.string.absence_step, 1), stringResource(R.string.absence_which_subject))
    Options {
        if (student.subjects.isEmpty()) EmptyCard(stringResource(R.string.home_no_subjects))
        if (firstClass.isNotEmpty()) GroupLabel(stringResource(R.string.absence_classes_today))
        firstClass.forEach { (subject, session) ->
            val id = subject.enrollmentId
            ChoiceCard(subject.name, selected == id, { selected = id }, detail = session.summary())
        }
        if (firstClass.isNotEmpty() && others.isNotEmpty()) GroupLabel(stringResource(R.string.absence_other_subjects))
        others.forEach { subject ->
            ChoiceCard(subject.name, selected == subject.enrollmentId, { selected = subject.enrollmentId })
        }
    }
    AppButton(
        stringResource(R.string.absence_continue),
        { selected?.let(onContinue) },
        Modifier.fillMaxWidth(),
        isEnabled = selected != null
    )
}

@Composable
private fun GroupLabel(text: String) = Text(
    text,
    Modifier.padding(top = 4.dp).semantics { heading() },
    AppTheme.colors.secondaryText,
    style = AppType.labelField
)

/** "17:00 · PV6-06" */
@Composable
private fun ClassSession.summary() =
    "${start.asHour()} · ${if (isOnline) stringResource(R.string.class_online) else room}"

@Composable
private fun ColumnScope.DayStep(
    student: StudentData,
    subject: Subject,
    today: LocalDate,
    isSecondStep: Boolean,
    onBack: () -> Unit,
    onMark: (LocalDate) -> Unit
) {
    val marked = student.markedAbsences[subject.enrollmentId].orEmpty()
    val classDays = remember(student.classes, marked, today) {
        student.classes.filter { it.subjectCode == subject.code }.lastClassDays(today, except = marked)
    }
    var selectedDay by rememberSaveable { mutableStateOf(classDays.firstOrNull()?.first) }
    // Continua na lista mesmo se o aluno escolher outra opção depois.
    var otherDay by rememberSaveable { mutableStateOf<LocalDate?>(null) }
    var isPickingDay by rememberSaveable { mutableStateOf(false) }

    val step = if (isSecondStep) stringResource(R.string.absence_step, 2) else null
    Title(listOfNotNull(step, subject.name).joinToString(" · "), stringResource(R.string.subject_mark_absence))
    Options {
        classDays.forEach { (day, session) ->
            ChoiceCard(day.asAbsenceDay(today), selectedDay == day, { selectedDay = day }, detail = session.summary())
        }
        otherDay?.takeIf { day -> classDays.none { it.first == day } }?.let { day ->
            ChoiceCard(day.asAbsenceDay(today), selectedDay == day, { selectedDay = day })
        }
        OtherDayButton { isPickingDay = true }
    }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        AppButton(
            stringResource(if (isSecondStep) R.string.back else R.string.cancel),
            onBack,
            Modifier.weight(1f),
            ButtonLook.TEXT
        )
        AppButton(
            stringResource(R.string.subject_mark_absence),
            { selectedDay?.let(onMark) },
            Modifier.weight(1.4f),
            isEnabled = selectedDay != null
        )
    }
    if (isPickingDay) {
        PastDayDialog(
            today,
            unavailable = marked,
            onPick = {
                otherDay = it
                selectedDay = it
                isPickingDay = false
            },
            onDismiss = { isPickingDay = false }
        )
    }
}

@Composable
private fun OtherDayButton(onClick: () -> Unit) {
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
        Text(stringResource(R.string.absence_other_day), color = AppTheme.colors.accent, style = AppType.labelField)
    }
}

/** "Hoje, segunda 07/12" ou "Quarta, 02/12". */
@Composable
private fun LocalDate.asAbsenceDay(today: LocalDate): String = if (this == today) {
    "${stringResource(R.string.today)}, ${longWeekday()} ${asDayMonth()}"
} else {
    "${longWeekday().capitalized()}, ${asDayMonth()}"
}
