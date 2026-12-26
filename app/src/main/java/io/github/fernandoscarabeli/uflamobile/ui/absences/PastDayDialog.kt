package io.github.fernandoscarabeli.uflamobile.ui.absences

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
import io.github.fernandoscarabeli.uflamobile.ui.components.AppButton
import io.github.fernandoscarabeli.uflamobile.ui.components.ButtonLook
import io.github.fernandoscarabeli.uflamobile.ui.theme.AppTheme
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

/** Calendário até hoje, sem os dias já marcados. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PastDayDialog(today: LocalDate, unavailable: Set<LocalDate>, onPick: (LocalDate) -> Unit, onDismiss: () -> Unit) {
    val state = remember {
        DatePickerState(
            locale = PtBr,
            initialDisplayedMonthMillis = today.toUtcMillis(),
            yearRange = today.year - 1..today.year,
            selectableDates = object : SelectableDates {
                override fun isSelectableDate(utcTimeMillis: Long) =
                    utcTimeMillis.toUtcDate().let { it <= today && it !in unavailable }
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
                stringResource(R.string.absence_choose_day),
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
