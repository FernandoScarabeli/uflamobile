package io.github.fernandoscarabeli.uflamobile.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TimePickerDefaults
import androidx.compose.material3.TimePickerDialog
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.res.stringResource
import io.github.fernandoscarabeli.uflamobile.R
import io.github.fernandoscarabeli.uflamobile.ui.theme.AppTheme
import java.time.LocalTime

/** Relógio de 24 horas pra escolher uma hora. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TimeDialog(initial: LocalTime, onPick: (LocalTime) -> Unit, onDismiss: () -> Unit) {
    val state = rememberTimePickerState(initial.hour, initial.minute, is24Hour = true)
    val colors = AppTheme.colors
    val choose = @Composable {
        AppButton(
            stringResource(R.string.choose),
            { onPick(LocalTime.of(state.hour, state.minute)) },
            look = ButtonLook.TEXT
        )
    }
    val cancel = @Composable { AppButton(stringResource(R.string.cancel), onDismiss, look = ButtonLook.TEXT) }
    // Com letra grande os dois não cabem lado a lado.
    val isStacked = isLargeText()
    TimePickerDialog(
        onDismissRequest = onDismiss,
        title = {},
        confirmButton = {
            if (isStacked) {
                Column(horizontalAlignment = Alignment.End) {
                    choose()
                    cancel()
                }
            } else {
                choose()
            }
        },
        dismissButton = cancel.takeUnless { isStacked },
        containerColor = colors.surface
    ) {
        TimePicker(
            state,
            colors = TimePickerDefaults.colors(
                clockDialColor = colors.background,
                clockDialSelectedContentColor = colors.onSign,
                clockDialContentColor = colors.text,
                selectorColor = colors.sign,
                containerColor = colors.surface,
                timeSelectorSelectedContainerColor = colors.pill,
                timeSelectorContainerColor = colors.background,
                timeSelectorSelectedContentColor = colors.onPill,
                timeSelectorContentColor = colors.text
            )
        )
    }
}
