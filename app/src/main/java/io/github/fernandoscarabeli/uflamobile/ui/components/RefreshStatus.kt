package io.github.fernandoscarabeli.uflamobile.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import io.github.fernandoscarabeli.uflamobile.R
import io.github.fernandoscarabeli.uflamobile.ui.theme.AppTheme
import io.github.fernandoscarabeli.uflamobile.ui.theme.AppType

sealed interface RefreshState {
    /** [time] já formatada, como "15:20". */
    data class Updated(val time: String) : RefreshState
    data object Updating : RefreshState
    data class Failed(val message: String) : RefreshState
}

/** Quando os dados chegaram, ou o que deu errado. A linha do erro inteira tenta de novo. */
@Composable
fun RefreshStatus(state: RefreshState, onRetry: () -> Unit, modifier: Modifier = Modifier) {
    val colors = AppTheme.colors
    val retry = if (state is RefreshState.Failed) {
        Modifier.clickable(role = Role.Button, onClick = onRetry).heightIn(min = 48.dp)
    } else {
        Modifier
    }
    Row(
        modifier.semantics { liveRegion = LiveRegionMode.Polite }.then(retry),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        when (state) {
            is RefreshState.Updated -> Text(
                text = stringResource(R.string.updated_at, state.time),
                color = colors.tertiaryText,
                style = AppType.caption
            )

            RefreshState.Updating -> {
                Icon(painterResource(R.drawable.ic_refresh), null, Modifier.size(16.dp), colors.secondaryText)
                Text(stringResource(R.string.updating), color = colors.secondaryText, style = AppType.caption)
            }

            is RefreshState.Failed -> {
                Icon(painterResource(R.drawable.ic_alert), null, Modifier.size(16.dp), colors.error)
                Text(
                    text = state.message,
                    modifier = Modifier.weight(1f, fill = false),
                    color = colors.error,
                    style = AppType.captionStrong
                )
                Text(stringResource(R.string.retry), color = colors.accent, style = AppType.captionStrong)
            }
        }
    }
}
