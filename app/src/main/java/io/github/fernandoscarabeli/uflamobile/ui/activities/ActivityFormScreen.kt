package io.github.fernandoscarabeli.uflamobile.ui.activities

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import io.github.fernandoscarabeli.uflamobile.R
import io.github.fernandoscarabeli.uflamobile.domain.Activity
import io.github.fernandoscarabeli.uflamobile.domain.ActivityKind
import io.github.fernandoscarabeli.uflamobile.domain.DueDate
import io.github.fernandoscarabeli.uflamobile.domain.Subject
import io.github.fernandoscarabeli.uflamobile.ui.asDayMonth
import io.github.fernandoscarabeli.uflamobile.ui.asGrade
import io.github.fernandoscarabeli.uflamobile.ui.asHour
import io.github.fernandoscarabeli.uflamobile.ui.capitalized
import io.github.fernandoscarabeli.uflamobile.ui.components.AppButton
import io.github.fernandoscarabeli.uflamobile.ui.components.AppSheet
import io.github.fernandoscarabeli.uflamobile.ui.components.AppTextField
import io.github.fernandoscarabeli.uflamobile.ui.components.BackButton
import io.github.fernandoscarabeli.uflamobile.ui.components.ButtonLook
import io.github.fernandoscarabeli.uflamobile.ui.components.ChoiceCard
import io.github.fernandoscarabeli.uflamobile.ui.components.DayDialog
import io.github.fernandoscarabeli.uflamobile.ui.components.PickerField
import io.github.fernandoscarabeli.uflamobile.ui.components.ScreenColumn
import io.github.fernandoscarabeli.uflamobile.ui.components.SegmentedSelector
import io.github.fernandoscarabeli.uflamobile.ui.components.TimeDialog
import io.github.fernandoscarabeli.uflamobile.ui.components.isLargeText
import io.github.fernandoscarabeli.uflamobile.ui.shortWeekday
import io.github.fernandoscarabeli.uflamobile.ui.theme.AppTheme
import io.github.fernandoscarabeli.uflamobile.ui.theme.AppType
import java.time.LocalDate
import java.time.LocalTime

private const val MAX_WORTH = 100.0

/** "Qui 10/12" */
private fun LocalDate.asFieldDate() = "${shortWeekday().capitalized()} ${asDayMonth()}"

/** Vazio é nulo. Fora de 0 a 100, falha. */
private fun parseWorth(text: String): Result<Double?> = runCatching {
    if (text.isBlank()) return@runCatching null
    text.trim().replace(',', '.').toDouble().also { require(it in 0.0..MAX_WORTH) }
}

/** Cria uma atividade, ou muda [activity]. Com [onDelete], também deixa apagar. */
@Composable
fun ActivityFormScreen(
    activity: Activity?,
    subjects: List<Subject>,
    today: LocalDate,
    onSave: (Activity) -> Unit,
    onBack: () -> Unit,
    onDelete: (() -> Unit)? = null
) {
    var kind by rememberSaveable { mutableStateOf(activity?.kind ?: ActivityKind.EXAM) }
    val name = rememberTextFieldState(activity?.title.orEmpty())
    var subjectCode by rememberSaveable { mutableStateOf(activity?.subjectCode) }
    var date by rememberSaveable { mutableStateOf(activity?.due?.date) }
    var time by rememberSaveable { mutableStateOf(activity?.due?.time) }
    val worth = rememberTextFieldState(activity?.weightPercent?.asGrade().orEmpty())
    // Só reclama depois do primeiro toque em Salvar.
    var hasTriedToSave by rememberSaveable { mutableStateOf(false) }

    val isNameMissing = name.text.isBlank()
    val parsedWorth = parseWorth(worth.text.toString())
    val save = {
        hasTriedToSave = true
        if (!isNameMissing && parsedWorth.isSuccess) {
            val base = activity ?: Activity("", kind, "", null, null)
            onSave(
                base.copy(
                    kind = kind,
                    title = name.text.trim().toString(),
                    subjectCode = subjectCode,
                    due = date?.let { DueDate(it, time) },
                    weightPercent = if (base.hasSigWeight) base.weightPercent else parsedWorth.getOrNull()
                )
            )
        }
    }

    Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
        ScreenColumn(Modifier.weight(1f)) {
            BackButton(onBack)
            Text(
                activity?.title ?: stringResource(R.string.activity_add),
                Modifier.padding(top = 20.dp).semantics { heading() },
                AppTheme.colors.text,
                style = AppType.titleLarge
            )
            Column(Modifier.padding(top = 20.dp), Arrangement.spacedBy(16.dp)) {
                SegmentedSelector(
                    listOf(stringResource(R.string.kind_exam), stringResource(R.string.kind_delivery)),
                    kind.ordinal,
                    { kind = ActivityKind.entries[it] }
                )
                AppTextField(
                    name,
                    stringResource(R.string.activity_name),
                    R.drawable.ic_edit,
                    placeholder = stringResource(R.string.activity_name_example),
                    errorMessage = stringResource(R.string.activity_name_missing)
                        .takeIf { hasTriedToSave && isNameMissing },
                    keyboardOptions = KeyboardOptions(KeyboardCapitalization.Sentences)
                )
                SubjectField(subjects, subjectCode, { subjectCode = it })
                DueFields(date, time, kind, today, onDate = { date = it }, onTime = { time = it })
                if (!activity?.suggestedDates.isNullOrEmpty()) {
                    SuggestedDates(activity.suggestedDates, date, onPick = { date = it })
                }
                if (activity?.hasSigWeight != true) {
                    AppTextField(
                        worth,
                        stringResource(R.string.activity_worth),
                        R.drawable.ic_activities,
                        placeholder = stringResource(R.string.activity_worth_example),
                        errorMessage = stringResource(R.string.activity_worth_invalid)
                            .takeIf { hasTriedToSave && parsedWorth.isFailure },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
                    )
                }
            }
        }
        Row(
            Modifier
                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom))
                .widthIn(max = 600.dp)
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (onDelete != null) {
                AppButton(stringResource(R.string.activity_delete), onDelete, Modifier.weight(1f), ButtonLook.DANGER)
            }
            AppButton(stringResource(R.string.save), save, Modifier.weight(1f))
        }
    }
}

@Composable
private fun SubjectField(subjects: List<Subject>, selectedCode: String?, onSelect: (String?) -> Unit) {
    var isChoosing by rememberSaveable { mutableStateOf(false) }
    PickerField(
        selectedCode?.let { code -> subjects.find { it.code == code }?.name ?: code },
        stringResource(R.string.activity_subject),
        stringResource(R.string.optional),
        R.drawable.ic_grades,
        { isChoosing = true },
        opensList = true
    )
    if (!isChoosing) return
    AppSheet({ isChoosing = false }) { close ->
        Text(
            stringResource(R.string.activity_subject),
            Modifier.semantics { heading() },
            AppTheme.colors.text,
            style = AppType.titleMedium
        )
        Column(
            Modifier
                .weight(1f, fill = false)
                .padding(top = 16.dp)
                .verticalScroll(rememberScrollState())
                .selectableGroup(),
            Arrangement.spacedBy(8.dp)
        ) {
            val choose = { code: String? ->
                onSelect(code)
                close()
            }
            subjects.distinctBy { it.code }.forEach {
                ChoiceCard(it.name, it.code == selectedCode, { choose(it.code) })
            }
            ChoiceCard(stringResource(R.string.activity_no_subject), selectedCode == null, { choose(null) })
        }
    }
}

@Composable
private fun DueFields(
    date: LocalDate?,
    time: LocalTime?,
    kind: ActivityKind,
    today: LocalDate,
    onDate: (LocalDate?) -> Unit,
    onTime: (LocalTime?) -> Unit
) {
    var isPickingDate by rememberSaveable { mutableStateOf(false) }
    var isPickingTime by rememberSaveable { mutableStateOf(false) }
    val clearDate = {
        onDate(null)
        onTime(null)
    }
    val dateField = @Composable { modifier: Modifier ->
        PickerField(
            date?.asFieldDate(),
            stringResource(R.string.activity_date),
            stringResource(R.string.activity_date_example),
            R.drawable.ic_calendar,
            { isPickingDate = true },
            modifier,
            clearLabel = stringResource(R.string.activity_clear_date),
            onClear = clearDate.takeIf { date != null }
        )
    }
    val timeField = @Composable { modifier: Modifier ->
        PickerField(
            time?.asHour(),
            stringResource(R.string.activity_time),
            stringResource(R.string.optional),
            R.drawable.ic_clock,
            { isPickingTime = true },
            modifier,
            // Hora sem dia não diz nada.
            isEnabled = date != null,
            clearLabel = stringResource(R.string.activity_clear_time),
            onClear = { onTime(null) }.takeIf { time != null }
        )
    }
    if (isLargeText()) {
        dateField(Modifier)
        timeField(Modifier)
    } else {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            // O dia é mais comprido que a hora.
            dateField(Modifier.weight(1.3f))
            timeField(Modifier.weight(1f))
        }
    }
    if (isPickingDate) {
        DayDialog(
            today,
            onPick = {
                onDate(it)
                isPickingDate = false
            },
            onDismiss = { isPickingDate = false },
            selected = date
        )
    }
    if (isPickingTime) {
        TimeDialog(
            time ?: if (kind == ActivityKind.EXAM) LocalTime.of(19, 0) else LocalTime.of(23, 59),
            onPick = {
                onTime(it)
                isPickingTime = false
            },
            onDismiss = { isPickingTime = false }
        )
    }
}

/** Datas que o plano ou o SIG citam pra essa avaliação, sem garantir. */
@Composable
private fun SuggestedDates(dates: List<LocalDate>, selected: LocalDate?, onPick: (LocalDate) -> Unit) {
    val colors = AppTheme.colors
    Column {
        Text(stringResource(R.string.activity_suggested), color = colors.secondaryText, style = AppType.labelMedium)
        FlowRow(Modifier.selectableGroup(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            dates.forEach { date ->
                val isSelected = date == selected
                Text(
                    date.asFieldDate(),
                    Modifier
                        .clip(CircleShape)
                        .selectable(isSelected, role = Role.RadioButton) { onPick(date) }
                        // 48 dp de toque em volta de uma etiqueta de 40.
                        .padding(vertical = 4.dp)
                        .background(if (isSelected) colors.pill else colors.surface, CircleShape)
                        .border(1.5.dp, colors.accent, CircleShape)
                        .heightIn(min = 40.dp)
                        .padding(start = 14.dp, top = 12.dp, end = 14.dp, bottom = 8.dp),
                    if (isSelected) colors.onPill else colors.accent,
                    style = AppType.labelStrong
                )
            }
        }
    }
}
