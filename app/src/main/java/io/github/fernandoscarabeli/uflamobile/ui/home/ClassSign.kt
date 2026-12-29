package io.github.fernandoscarabeli.uflamobile.ui.home

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import io.github.fernandoscarabeli.uflamobile.R
import io.github.fernandoscarabeli.uflamobile.domain.UpcomingClass
import io.github.fernandoscarabeli.uflamobile.ui.asClassDay
import io.github.fernandoscarabeli.uflamobile.ui.asHour
import io.github.fernandoscarabeli.uflamobile.ui.components.isLargeText
import io.github.fernandoscarabeli.uflamobile.ui.minutesUntil
import io.github.fernandoscarabeli.uflamobile.ui.theme.AppTheme
import io.github.fernandoscarabeli.uflamobile.ui.theme.AppType
import io.github.fernandoscarabeli.uflamobile.ui.theme.pressScale
import io.github.fernandoscarabeli.uflamobile.ui.uncapitalized
import java.time.LocalDateTime
import java.time.temporal.ChronoUnit

private val SignShape = RoundedCornerShape(20.dp)

/** O que passa de duas linhas na letra maior. */
private const val LONG_NAME = 40

/** A placa verde do campus: a aula de agora ou a próxima, onde é e quando. */
@Composable
internal fun ClassSign(next: UpcomingClass, now: LocalDateTime, onClick: () -> Unit) {
    val colors = AppTheme.colors
    val session = next.session
    val interactionSource = remember { MutableInteractionSource() }
    Column(
        Modifier
            .padding(top = 20.dp)
            .pressScale(interactionSource)
            .fillMaxWidth()
            .clip(SignShape)
            .background(colors.sign)
            .signOutline(colors.onSign.copy(alpha = 0.4f))
            .clickable(interactionSource, ripple(), role = Role.Button, onClick = onClick)
            .padding(start = 22.dp, top = 20.dp, end = 22.dp, bottom = 18.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    stringResource(if (next.isNow) R.string.class_now else R.string.class_next),
                    color = colors.onSignSecondary,
                    style = AppType.labelStrong
                )
                if (!next.isNow) Text(next.timeLeft(now), color = colors.onSign, style = AppType.labelStrong)
            }
            Text(
                session.subjectName,
                color = colors.onSign,
                style = if (session.subjectName.length > LONG_NAME) AppType.titleMedium else AppType.titleLarge
            )
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(session.subjectCode, Modifier.alignByBaseline(), colors.onSign, style = AppType.labelTime)
                Text(
                    stringResource(R.string.subject_class_group, session.classGroup),
                    Modifier.alignByBaseline(),
                    colors.onSignSecondary,
                    style = AppType.body
                )
            }
        }
        if (next.isNow) {
            ClassProgress(next.progressAt(now))
        } else {
            Box(Modifier.fillMaxWidth().height(1.dp).background(colors.onSign.copy(alpha = 0.3f)))
        }
        if (isLargeText()) {
            Place(next)
            Time(next, now, Alignment.Start)
        } else {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Place(next, Modifier.weight(1f))
                Time(next, now, Alignment.End)
            }
        }
    }
}

/** O filete claro por dentro da borda, como nas placas de sinalização. */
private fun Modifier.signOutline(color: Color) = drawBehind {
    val inset = 6.dp.toPx()
    drawRoundRect(
        color,
        Offset(inset, inset),
        Size(size.width - 2 * inset, size.height - 2 * inset),
        CornerRadius(14.dp.toPx()),
        Stroke(1.5.dp.toPx())
    )
}

@Composable
private fun ClassProgress(progress: Float) {
    val color = AppTheme.colors.onSign
    Box(Modifier.fillMaxWidth().height(4.dp).background(color.copy(alpha = 0.3f), CircleShape)) {
        Box(Modifier.fillMaxWidth(progress).fillMaxHeight().background(color, CircleShape))
    }
}

@Composable
private fun Place(next: UpcomingClass, modifier: Modifier = Modifier) {
    val colors = AppTheme.colors
    Column(modifier, Arrangement.spacedBy(2.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(painterResource(R.drawable.ic_place), null, Modifier.size(24.dp), colors.onSign)
            Text(next.session.room, color = colors.onSign, style = AppType.titleLarge)
        }
        next.session.place?.let { Text(it, color = colors.onSignSecondary, style = AppType.label) }
    }
}

@Composable
private fun Time(next: UpcomingClass, now: LocalDateTime, alignment: Alignment.Horizontal) {
    val colors = AppTheme.colors
    val end = next.session.end.asHour()
    Column(verticalArrangement = Arrangement.spacedBy(2.dp), horizontalAlignment = alignment) {
        Text(
            if (next.isNow) {
                stringResource(R.string.class_minutes_left, now.minutesUntil(next.endsAt))
            } else {
                next.session.start.asHour()
            },
            color = colors.onSign,
            style = AppType.titleLarge
        )
        Text(
            if (next.isNow) {
                stringResource(R.string.class_until, end)
            } else {
                stringResource(
                    R.string.class_day_until,
                    next.startsAt.toLocalDate().asClassDay(now.toLocalDate()),
                    end
                )
            },
            color = colors.onSignSecondary,
            style = AppType.label
        )
    }
}

private fun UpcomingClass.progressAt(now: LocalDateTime): Float {
    val total = ChronoUnit.SECONDS.between(startsAt, endsAt).coerceAtLeast(1)
    return (ChronoUnit.SECONDS.between(startsAt, now).toFloat() / total).coerceIn(0f, 1f)
}

private const val MINUTES_IN_HOUR = 60

/** "em 2 dias", "hoje", "em 15 min". */
@Composable
private fun UpcomingClass.timeLeft(now: LocalDateTime): String {
    val minutes = now.minutesUntil(startsAt)
    val days = ChronoUnit.DAYS.between(now.toLocalDate(), startsAt.toLocalDate()).toInt()
    return when {
        minutes < MINUTES_IN_HOUR -> stringResource(R.string.class_starts_in, minutes)
        days == 0 -> stringResource(R.string.today)
        days == 1 -> stringResource(R.string.tomorrow)
        else -> pluralStringResource(R.plurals.home_class_in_days, days, days)
    }.uncapitalized()
}

/** Férias, ou nenhuma aula com hora marcada. O desenho é igual no claro e no escuro, então o fundo é fixo. */
@Composable
internal fun NoClassesCard() {
    val colors = AppTheme.colors
    Box(
        Modifier
            .padding(top = 20.dp)
            .fillMaxWidth()
            .heightIn(min = 250.dp)
            .clip(SignShape)
            .background(colorResource(R.color.sign_green))
            .semantics(mergeDescendants = true) {}
    ) {
        Image(
            painterResource(R.drawable.home_beach),
            contentDescription = null,
            Modifier.matchParentSize(),
            alignment = Alignment.BottomEnd,
            contentScale = ContentScale.None
        )
        Column(Modifier.padding(horizontal = 22.dp, vertical = 18.dp), Arrangement.spacedBy(2.dp)) {
            Text(stringResource(R.string.no_classes), color = colors.onSign, style = AppType.titleMedium)
            Text(
                stringResource(R.string.no_classes_support),
                color = colors.onSignSecondary,
                style = AppType.labelMedium
            )
        }
    }
}
