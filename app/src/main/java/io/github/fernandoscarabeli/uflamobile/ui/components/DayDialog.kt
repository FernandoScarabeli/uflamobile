package io.github.fernandoscarabeli.uflamobile.ui.components

import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDefaults
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DatePickerState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.SelectableDates
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.res.stringResource
import io.github.fernandoscarabeli.uflamobile.R
import io.github.fernandoscarabeli.uflamobile.ui.PtBr
import io.github.fernandoscarabeli.uflamobile.ui.theme.AppTheme
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

/** Calendário pra escolher um dia. Abre em [selected] ou, sem ele, no mês de hoje. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DayDialog(
    today: LocalDate,
    onPick: (LocalDate) -> Unit,
    onDismiss: () -> Unit,
    selected: LocalDate? = null,
    isAvailable: (LocalDate) -> Boolean = { true }
) {
    val state = remember {
        val shown = selected ?: today
        DatePickerState(
            locale = PtBr,
            initialSelectedDateMillis = selected?.toUtcMillis(),
            initialDisplayedMonthMillis = shown.toUtcMillis(),
            yearRange = minOf(shown.year, today.year - 1)..maxOf(shown.year, today.year + 1),
            selectableDates = object : SelectableDates {
                override fun isSelectableDate(utcTimeMillis: Long) = isAvailable(utcTimeMillis.toUtcDate())
            }
        )
    }
    val colors = AppTheme.colors
    val pickerColors = DatePickerDefaults.colors(
        containerColor = colors.surface,
        weekdayContentColor = colors.secondaryText,
        navigationContentColor = colors.text,
        dayContentColor = colors.text,
        todayContentColor = colors.accent,
        todayDateBorderColor = colors.accent,
        selectedDayContainerColor = colors.sign,
        selectedDayContentColor = colors.onSign
    )
    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            val day = state.selectedDateMillis?.toUtcDate()
            AppButton(
                stringResource(R.string.choose),
                { day?.let(onPick) },
                look = ButtonLook.TEXT,
                isEnabled = day != null
            )
        },
        dismissButton = { AppButton(stringResource(R.string.cancel), onDismiss, look = ButtonLook.TEXT) },
        colors = pickerColors
    ) {
        DatePicker(state, title = null, headline = null, showModeToggle = false, colors = pickerColors)
    }
}

// O calendário do Material trabalha com a meia-noite em UTC, qualquer que seja o fuso do celular.
private fun LocalDate.toUtcMillis() = atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()

private fun Long.toUtcDate(): LocalDate = Instant.ofEpochMilli(this).atZone(ZoneOffset.UTC).toLocalDate()
