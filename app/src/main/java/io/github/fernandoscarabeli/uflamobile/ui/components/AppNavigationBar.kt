package io.github.fernandoscarabeli.uflamobile.ui.components

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.fernandoscarabeli.uflamobile.R
import io.github.fernandoscarabeli.uflamobile.ui.theme.AppMotion
import io.github.fernandoscarabeli.uflamobile.ui.theme.AppTheme
import io.github.fernandoscarabeli.uflamobile.ui.theme.AppType
import io.github.fernandoscarabeli.uflamobile.ui.theme.animatedColor

enum class AppTab(@param:StringRes val label: Int, @param:DrawableRes val icon: Int) {
    HOME(R.string.tab_home, R.drawable.ic_home),
    GRADES(R.string.tab_grades, R.drawable.ic_grades),
    SCHEDULE(R.string.tab_schedule, R.drawable.ic_calendar),
    ACTIVITIES(R.string.tab_activities, R.drawable.ic_activities),
    PROFILE(R.string.tab_profile, R.drawable.ic_user)
}

/** Barra de baixo. A pílula verde desliza até a aba escolhida. */
@Composable
fun AppNavigationBar(selected: AppTab, onSelect: (AppTab) -> Unit, modifier: Modifier = Modifier) {
    val colors = AppTheme.colors
    val pillPosition by animateFloatAsState(
        targetValue = selected.ordinal.toFloat(),
        animationSpec = tween(AppMotion.TAB_MILLIS, 0, AppMotion.move),
        label = "tabPill"
    )
    Row(
        modifier
            .fillMaxWidth()
            .background(colors.navigation)
            .windowInsetsPadding(WindowInsets.navigationBars.union(WindowInsets(bottom = 16.dp)))
            .padding(start = 8.dp, top = 12.dp, end = 8.dp)
            .drawBehind {
                val pill = Size(64.dp.toPx(), 32.dp.toPx())
                val tabWidth = size.width / AppTab.entries.size
                drawRoundRect(
                    color = colors.pill,
                    topLeft = Offset(tabWidth * (pillPosition + 0.5f) - pill.width / 2, 0f),
                    size = pill,
                    cornerRadius = CornerRadius(pill.height / 2)
                )
            }
            .selectableGroup()
    ) {
        AppTab.entries.forEach { tab ->
            val isSelected = tab == selected
            val iconColor by animatedColor(if (isSelected) colors.onPill else colors.secondaryText)
            val labelColor by animatedColor(if (isSelected) colors.text else colors.secondaryText)
            Column(
                Modifier
                    .weight(1f)
                    .selectable(isSelected, null, null, role = Role.Tab) { onSelect(tab) }
                    .padding(top = 4.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(
                    painter = painterResource(tab.icon),
                    contentDescription = null,
                    modifier = Modifier.size(24.dp),
                    tint = iconColor
                )
                Text(
                    text = stringResource(tab.label),
                    color = labelColor,
                    style = if (isSelected) AppType.captionStrong else AppType.caption,
                    maxLines = 1,
                    // Com cinco abas e letra grande, "Atividades" não cabe.
                    autoSize = TextAutoSize.StepBased(8.sp, AppType.caption.fontSize)
                )
            }
        }
    }
}
