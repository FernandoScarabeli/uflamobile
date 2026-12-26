package io.github.fernandoscarabeli.uflamobile.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import io.github.fernandoscarabeli.uflamobile.R
import io.github.fernandoscarabeli.uflamobile.ui.theme.AppTheme
import io.github.fernandoscarabeli.uflamobile.ui.theme.AppType

enum class NoticeKind(@param:DrawableRes val icon: Int) {
    DONE(R.drawable.ic_check),
    PROBLEM(R.drawable.ic_alert)
}

/** Aviso curto com uma ação, como "Falta marcada" e "Desfazer". */
@Composable
fun Notice(message: String, action: String, onAction: () -> Unit, kind: NoticeKind, modifier: Modifier = Modifier) {
    val colors = AppTheme.colors
    Row(
        modifier
            .fillMaxWidth()
            .background(colors.inverse, RoundedCornerShape(12.dp))
            .padding(start = 16.dp, top = 1.dp, end = 8.dp, bottom = 1.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(painterResource(kind.icon), null, Modifier.size(20.dp), colors.onInverse)
        Text(
            text = message,
            modifier = Modifier
                .weight(1f)
                .semantics { liveRegion = LiveRegionMode.Polite }
                .padding(top = 8.dp, bottom = 6.dp),
            color = colors.onInverse,
            style = AppType.labelStrong
        )
        Box(
            Modifier
                .clip(RoundedCornerShape(8.dp))
                .clickable(role = Role.Button, onClick = onAction)
                .heightIn(min = 48.dp)
                .padding(start = 12.dp, top = 2.dp, end = 12.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(action, color = colors.inverseAccent, style = AppType.labelStrong)
        }
    }
}
