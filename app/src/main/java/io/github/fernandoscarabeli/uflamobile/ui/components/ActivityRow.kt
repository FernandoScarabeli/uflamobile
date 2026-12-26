package io.github.fernandoscarabeli.uflamobile.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.fernandoscarabeli.uflamobile.R
import io.github.fernandoscarabeli.uflamobile.ui.PtBr
import io.github.fernandoscarabeli.uflamobile.ui.shortWeekday
import io.github.fernandoscarabeli.uflamobile.ui.theme.AppTheme
import io.github.fernandoscarabeli.uflamobile.ui.theme.AppType
import java.time.LocalDate

/** Placa verde é prova, clara é entrega. "Perto" é hoje ou amanhã. */
enum class ActivityLook { EXAM, EXAM_NEAR, DELIVERY, DELIVERY_NEAR, LATE, DONE }

/**
 * Uma prova ou entrega na lista. Sem [date], a placa fica tracejada. [isAction] é quando [status] diz o
 * que o toque faz, e [isMissed], quando o prazo acabou sem envio.
 */
@Composable
fun ActivityRow(
    title: String,
    subject: String,
    look: ActivityLook,
    date: LocalDate?,
    status: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    value: String? = null,
    tag: String? = null,
    isAction: Boolean = date == null,
    isMissed: Boolean = false
) {
    val colors = AppTheme.colors
    Row(
        modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        DatePlate(date, look)
        Column(Modifier.weight(1f), Arrangement.spacedBy(3.dp)) {
            Text(
                text = title,
                color = colors.text,
                style = AppType.bodyStrong,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            val isLarge = isLargeText()
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = subject,
                    modifier = Modifier.weight(1f, fill = false),
                    color = colors.secondaryText,
                    style = AppType.label,
                    maxLines = if (isLarge) 2 else 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (tag != null && !isLarge) Tag(tag)
            }
            if (tag != null && isLarge) Tag(tag)
        }
        Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(3.dp)) {
            if (status != null) {
                val color = when {
                    isAction -> colors.accent
                    look == ActivityLook.EXAM_NEAR || look == ActivityLook.DELIVERY_NEAR -> colors.warning
                    isMissed || look == ActivityLook.LATE -> colors.error
                    else -> colors.text
                }
                Text(status, color = color, style = AppType.labelStrong)
            }
            if (value != null) Text(value, color = colors.secondaryText, style = AppType.label)
        }
    }
}

private val DateShape = RoundedCornerShape(12.dp)

/** O dia da semana e do mês. Tracejada quando ainda não tem data. */
@Composable
fun DatePlate(date: LocalDate?, look: ActivityLook, modifier: Modifier = Modifier, isLarge: Boolean = false) {
    val size = if (isLarge) 64.dp else 52.dp
    if (date == null) {
        NoDatePlate(modifier.size(size))
        return
    }
    val colors = AppTheme.colors
    val background = when (look) {
        ActivityLook.EXAM, ActivityLook.EXAM_NEAR -> colors.sign
        ActivityLook.DELIVERY, ActivityLook.DONE -> colors.background
        ActivityLook.DELIVERY_NEAR -> colors.warningBackground
        ActivityLook.LATE -> colors.errorBackground
    }
    val (dayColor, numberColor) = when (look) {
        ActivityLook.EXAM, ActivityLook.EXAM_NEAR -> colors.onSignSecondary to colors.onSign
        ActivityLook.DELIVERY -> colors.secondaryText to colors.text
        ActivityLook.DONE -> colors.secondaryText to colors.secondaryText
        ActivityLook.DELIVERY_NEAR -> colors.warning to colors.warning
        ActivityLook.LATE -> colors.error to colors.error
    }
    Column(
        modifier.defaultMinSize(size, size).background(background, DateShape).padding(4.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(date.shortWeekday().uppercase(PtBr), color = dayColor, style = AppType.dateDay)
        Text(
            "%02d".format(PtBr, date.dayOfMonth),
            color = numberColor,
            style = if (isLarge) AppType.numberMedium else AppType.dateNumber
        )
    }
}

@Composable
private fun NoDatePlate(modifier: Modifier) {
    val colors = AppTheme.colors
    Box(
        modifier.dashedBorder(colors.tertiaryText, 1.5.dp, 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Icon(painterResource(R.drawable.ic_calendar), null, Modifier.size(22.dp), colors.secondaryText)
    }
}

internal fun Modifier.dashedBorder(color: Color, width: Dp, radius: Dp) = drawBehind {
    val stroke = width.toPx()
    val dash = 4.dp.toPx()
    drawRoundRect(
        color = color,
        topLeft = Offset(stroke / 2, stroke / 2),
        size = Size(size.width - stroke, size.height - stroke),
        cornerRadius = CornerRadius(radius.toPx() - stroke / 2),
        style = Stroke(stroke, pathEffect = PathEffect.dashPathEffect(floatArrayOf(dash, dash)))
    )
}
