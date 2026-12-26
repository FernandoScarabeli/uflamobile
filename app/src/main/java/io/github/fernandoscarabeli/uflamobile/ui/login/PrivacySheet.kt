package io.github.fernandoscarabeli.uflamobile.ui.login

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import io.github.fernandoscarabeli.uflamobile.R
import io.github.fernandoscarabeli.uflamobile.ui.components.AppButton
import io.github.fernandoscarabeli.uflamobile.ui.theme.AppTheme
import io.github.fernandoscarabeli.uflamobile.ui.theme.AppType
import kotlinx.coroutines.launch

/** Resposta de "É o login da UFLA?". Cada promessa daqui precisa continuar verdadeira no código. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PrivacySheet(onDismiss: () -> Unit) {
    val sheetState = rememberBottomSheetState(SheetValue.Hidden, setOf(SheetValue.Hidden, SheetValue.Expanded))
    val scope = rememberCoroutineScope()
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = Color.Transparent,
        scrimColor = Color.Black.copy(alpha = 0.55f),
        dragHandle = null
    ) {
        PrivacyCard(
            onClose = { scope.launch { sheetState.hide() }.invokeOnCompletion { onDismiss() } },
            Modifier.padding(start = 16.dp, end = 16.dp, bottom = 16.dp)
        )
    }
}

@Composable
fun PrivacyCard(onClose: () -> Unit, modifier: Modifier = Modifier) {
    Column(
        modifier
            .fillMaxWidth()
            .background(AppTheme.colors.surface, RoundedCornerShape(28.dp))
            .verticalScroll(rememberScrollState())
            .padding(start = 24.dp, top = 28.dp, end = 24.dp, bottom = 20.dp),
        verticalArrangement = Arrangement.spacedBy(24.dp)
    ) {
        Text(
            stringResource(R.string.login_help_title),
            Modifier.semantics { heading() },
            AppTheme.colors.text,
            style = AppType.titleMedium
        )
        Column(verticalArrangement = Arrangement.spacedBy(20.dp)) {
            Promise(R.drawable.ic_lock, R.string.login_help_password, R.string.login_help_password_detail)
            Promise(R.drawable.ic_no_server, R.string.login_help_server, R.string.login_help_server_detail)
            Promise(R.drawable.ic_grades, R.string.login_help_unofficial, R.string.login_help_unofficial_detail)
        }
        AppButton(stringResource(R.string.login_help_close), onClose, Modifier.fillMaxWidth())
    }
}

@Composable
private fun Promise(@DrawableRes icon: Int, @StringRes title: Int, @StringRes detail: Int) {
    val colors = AppTheme.colors
    Row(
        Modifier.semantics(mergeDescendants = true) {},
        horizontalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Icon(painterResource(icon), null, Modifier.size(24.dp), colors.accent)
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(stringResource(title), color = colors.text, style = AppType.bodyStrong)
            Text(stringResource(detail), color = colors.secondaryText, style = AppType.body)
        }
    }
}
