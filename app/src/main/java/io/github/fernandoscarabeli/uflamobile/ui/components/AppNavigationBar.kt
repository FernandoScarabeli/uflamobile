package io.github.fernandoscarabeli.uflamobile.ui.components

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.BiasAlignment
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

private val PillHeight = 32.dp

enum class AppTab(@param:StringRes val label: Int, @param:DrawableRes val icon: Int) {
    HOME(R.string.tab_home, R.drawable.ic_home),
    GRADES(R.string.tab_grades, R.drawable.ic_grades),
    SCHEDULE(R.string.tab_schedule, R.drawable.ic_books),
    ACTIVITIES(R.string.tab_activities, R.drawable.ic_activities),
    ABSENCES(R.string.absences, R.drawable.ic_absence),
    RESTAURANT(R.string.restaurant, R.drawable.ic_restaurant)
}

/** Barra de baixo. A pílula verde desliza até a aba escolhida, a única com o nome à vista. */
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
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(start = 8.dp, top = 12.dp, end = 8.dp, bottom = 12.dp)
            .drawBehind {
                val tabWidth = size.width / AppTab.entries.size
                val pill = Size(minOf(64.dp.toPx(), tabWidth), PillHeight.toPx())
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
            val openness by animateFloatAsState(
                targetValue = if (isSelected) 1f else 0f,
                animationSpec = tween(AppMotion.TAB_MILLIS, 0, AppMotion.move),
                label = "tabLabel"
            )
            Box(
                Modifier
                    .weight(1f)
                    .selectable(isSelected, null, null, role = Role.Tab) { onSelect(tab) }
            ) {
                // Sem o nome, o ícone fica no meio da altura.
                Box(Modifier.align(BiasAlignment(0f, -openness)).size(PillHeight), Alignment.Center) {
                    Icon(painterResource(tab.icon), null, Modifier.size(24.dp), iconColor)
                }
                Text(
                    text = stringResource(tab.label),
                    modifier = Modifier.align(Alignment.TopCenter).padding(top = PillHeight + 4.dp),
                    // Transparente, mas ainda ali: a altura não muda e o leitor de tela continua lendo.
                    color = colors.text.copy(alpha = openness),
                    // Com letra grande, "Atividades" encolhe. A linha fixa mantém os ícones na mesma altura.
                    style = AppType.captionStrong.copy(lineHeight = 16.sp),
                    maxLines = 1,
                    autoSize = TextAutoSize.StepBased(8.sp, AppType.caption.fontSize)
                )
            }
        }
    }
}
