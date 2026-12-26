package io.github.fernandoscarabeli.uflamobile.ui.profile

import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import io.github.fernandoscarabeli.uflamobile.R
import io.github.fernandoscarabeli.uflamobile.ui.components.AppButton
import io.github.fernandoscarabeli.uflamobile.ui.components.ButtonLook
import io.github.fernandoscarabeli.uflamobile.ui.theme.AppTheme
import io.github.fernandoscarabeli.uflamobile.ui.theme.AppType

@Composable
fun SignOutDialog(onConfirm: () -> Unit, onDismiss: () -> Unit) {
    val colors = AppTheme.colors
    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.padding(horizontal = 24.dp),
        confirmButton = { AppButton(stringResource(R.string.sign_out), onConfirm, look = ButtonLook.DANGER) },
        dismissButton = { AppButton(stringResource(R.string.cancel), onDismiss, look = ButtonLook.TEXT) },
        title = { Text(stringResource(R.string.sign_out_title), color = colors.text, style = AppType.titleMedium) },
        text = { Text(stringResource(R.string.sign_out_detail), color = colors.secondaryText, style = AppType.body) },
        shape = RoundedCornerShape(28.dp),
        containerColor = colors.surface,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    )
}
