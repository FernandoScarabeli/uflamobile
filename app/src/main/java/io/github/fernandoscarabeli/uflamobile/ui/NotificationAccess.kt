package io.github.fernandoscarabeli.uflamobile.ui

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.LocalActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts.RequestPermission
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.fernandoscarabeli.uflamobile.notifications.NotificationKind
import io.github.fernandoscarabeli.uflamobile.notifications.NotificationSettings

/** Os avisos que aparecem de verdade: ligados pelo aluno e liberados no Android. */
class NotificationAccess(val enabled: Set<NotificationKind>, val onSet: (NotificationKind, Boolean) -> Unit)

/** Pede a permissão uma vez, quando [hasData]. Depois, só se o aluno ligar um aviso. */
@Composable
fun rememberNotificationAccess(settings: NotificationSettings, hasData: Boolean): NotificationAccess {
    val activity = LocalActivity.current
    val chosen by settings.chosen.collectAsStateWithLifecycle()
    var allowed by remember { mutableStateOf(settings.allowed()) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { allowed = settings.allowed() }

    // O Android para de perguntar depois de duas recusas. Aí o caminho é a tela de configurações.
    var isLastTry by rememberSaveable { mutableStateOf(false) }
    val permission = rememberLauncherForActivityResult(RequestPermission()) { isGranted ->
        allowed = settings.allowed()
        if (!isGranted && isLastTry && activity?.canExplain() == false) activity.openNotificationSettings()
    }
    LaunchedEffect(hasData) {
        if (hasData && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && settings.takeFirstAsk()) {
            permission.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    val enabled = chosen intersect allowed
    return NotificationAccess(enabled) { kind, isOn ->
        settings.choose(if (isOn) enabled + kind else enabled - kind)
        if (!isOn || kind in allowed) return@NotificationAccess
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && allowed.isEmpty()) {
            isLastTry = activity?.canExplain() == false
            permission.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            activity?.openNotificationSettings()
        }
    }
}

private fun Activity.canExplain() = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
    shouldShowRequestPermissionRationale(Manifest.permission.POST_NOTIFICATIONS)

private fun Activity.openNotificationSettings() = startActivity(
    Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, packageName)
)
