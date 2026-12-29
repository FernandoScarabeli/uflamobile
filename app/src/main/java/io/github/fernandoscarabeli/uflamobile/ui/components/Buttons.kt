package io.github.fernandoscarabeli.uflamobile.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import io.github.fernandoscarabeli.uflamobile.R
import io.github.fernandoscarabeli.uflamobile.ui.theme.AppMotion
import io.github.fernandoscarabeli.uflamobile.ui.theme.AppTheme
import io.github.fernandoscarabeli.uflamobile.ui.theme.AppType
import io.github.fernandoscarabeli.uflamobile.ui.theme.pressScale
import io.github.fernandoscarabeli.uflamobile.ui.theme.spin

enum class ButtonLook { PRIMARY, OUTLINE, TEXT, DANGER }

private const val DISABLED_ALPHA = 0.38f

/** Botão do app. Com [isLoading], mostra o progresso e não aceita toque. */
@Composable
fun AppButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    look: ButtonLook = ButtonLook.PRIMARY,
    @DrawableRes icon: Int? = null,
    isEnabled: Boolean = true,
    isLoading: Boolean = false
) {
    val colors = AppTheme.colors
    val interactionSource = remember { MutableInteractionSource() }
    val background = when (look) {
        ButtonLook.PRIMARY -> colors.sign
        ButtonLook.OUTLINE, ButtonLook.DANGER -> colors.surface
        ButtonLook.TEXT -> Color.Transparent
    }
    val foreground = when (look) {
        ButtonLook.PRIMARY -> colors.onSign
        ButtonLook.OUTLINE, ButtonLook.TEXT -> colors.accent
        ButtonLook.DANGER -> colors.error
    }
    val hasBorder = look == ButtonLook.OUTLINE || look == ButtonLook.DANGER

    Row(
        modifier
            .pressScale(interactionSource)
            .alpha(if (isEnabled) 1f else DISABLED_ALPHA)
            .clip(CardShape)
            .background(background)
            .then(if (hasBorder) Modifier.border(1.5.dp, foreground, CardShape) else Modifier)
            .clickable(interactionSource, ripple(), isEnabled && !isLoading, role = Role.Button, onClick = onClick)
            .defaultMinSize(minHeight = 52.dp)
            .padding(horizontal = 24.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (isLoading) {
            CircularProgressIndicator(Modifier.size(20.dp), foreground, strokeWidth = 2.5.dp)
        } else if (icon != null) {
            Icon(painterResource(icon), null, Modifier.size(20.dp), foreground)
        }
        Text(
            text = text,
            modifier = Modifier.weight(1f, fill = false).padding(top = 15.dp, bottom = 13.dp),
            color = foreground,
            style = AppType.titleCard,
            textAlign = TextAlign.Center
        )
    }
}

/** Botão redondo do topo das telas. Quem usa leitor de tela ouve [description]. */
@Composable
fun RoundIconButton(
    @DrawableRes icon: Int,
    description: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isEnabled: Boolean = true,
    isSpinning: Boolean = false
) {
    val colors = AppTheme.colors
    val interactionSource = remember { MutableInteractionSource() }
    Box(
        modifier
            .pressScale(interactionSource)
            .size(50.dp)
            .clip(CircleShape)
            .background(colors.surface)
            .border(1.dp, colors.border, CircleShape)
            .clickable(interactionSource, ripple(), isEnabled, role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(painterResource(icon), description, Modifier.size(24.dp).spin(isSpinning), colors.secondaryText)
    }
}

/** Volta pra tela anterior. Fica no topo das telas abertas a partir de outra. */
@Composable
fun BackButton(onClick: () -> Unit) {
    val colors = AppTheme.colors
    val interactionSource = remember { MutableInteractionSource() }
    Row(
        Modifier
            .pressScale(interactionSource)
            .clip(CircleShape)
            .background(colors.surface)
            .border(1.dp, colors.border, CircleShape)
            .clickable(interactionSource, ripple(), role = Role.Button, onClick = onClick)
            .heightIn(min = 48.dp)
            .padding(start = 10.dp, end = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(painterResource(R.drawable.ic_back), null, Modifier.size(22.dp), colors.text)
        Text(stringResource(R.string.back), Modifier.padding(top = 3.dp), colors.text, style = AppType.bodyStrong)
    }
}

/** Adiciona um item, por cima do canto da tela. [hasNotice] sobe o botão pra não ficar embaixo do aviso. */
@Composable
fun FloatingAddButton(text: String, onClick: () -> Unit, hasNotice: Boolean, modifier: Modifier = Modifier) {
    val colors = AppTheme.colors
    val interactionSource = remember { MutableInteractionSource() }
    val rise by animateDpAsState(
        if (hasNotice) 68.dp else 0.dp,
        tween(AppMotion.TAB_MILLIS, 0, AppMotion.enter),
        label = "addButton"
    )
    Row(
        modifier
            .offset { IntOffset(0, -rise.roundToPx()) }
            .padding(end = 20.dp, bottom = 16.dp)
            .pressScale(interactionSource)
            .shadow(6.dp, CardShape)
            .background(colors.sign)
            .clickable(interactionSource, ripple(), role = Role.Button, onClick = onClick)
            .heightIn(min = 52.dp)
            .padding(start = 16.dp, end = 20.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(painterResource(R.drawable.ic_add), null, Modifier.size(22.dp), colors.onSign)
        Text(text, Modifier.padding(top = 2.dp), colors.onSign, style = AppType.titleCard)
    }
}
