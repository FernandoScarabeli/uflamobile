package io.github.fernandoscarabeli.uflamobile.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import io.github.fernandoscarabeli.uflamobile.R
import io.github.fernandoscarabeli.uflamobile.ui.theme.AppTheme
import io.github.fernandoscarabeli.uflamobile.ui.theme.AppType

/** Em que ponto do dia a aula está. */
sealed interface ClassMoment {
    /** [progress] vai de 0 a 1. */
    data class Now(val progress: Float, val minutesLeft: Int) : ClassMoment
    data class Soon(val minutes: Int) : ClassMoment
    data object Later : ClassMoment
    data object Past : ClassMoment
}

private val ClassCardShape = RoundedCornerShape(14.dp)
private const val PAST_ALPHA = 0.5f

/** Uma aula do dia. Sem [room], ela é online. */
@Composable
fun ClassCard(name: String, room: String?, place: String?, moment: ClassMoment, modifier: Modifier = Modifier) {
    val colors = AppTheme.colors
    val frame = when {
        moment is ClassMoment.Now -> Modifier.background(colors.current, ClassCardShape)
        room == null -> Modifier.background(colors.surface, ClassCardShape).dashedBorder(colors.border, 1.dp, 14.dp)
        else -> Modifier.background(colors.surface, ClassCardShape).border(1.dp, colors.border, ClassCardShape)
    }
    Column(
        modifier
            .fillMaxWidth()
            .alpha(if (moment == ClassMoment.Past) PAST_ALPHA else 1f)
            .then(frame)
            .semantics(mergeDescendants = true) {}
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(name, color = colors.text, style = AppType.bodyStrong)
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
            itemVerticalAlignment = Alignment.CenterVertically
        ) {
            if (room == null) NeutralPlate(stringResource(R.string.class_online)) else Plate(room)
            if (place != null) Text(place, color = colors.secondaryText, style = AppType.label)
        }
        when (moment) {
            is ClassMoment.Now -> ClassProgress(moment)

            is ClassMoment.Soon -> Text(
                text = stringResource(R.string.class_starts_in, moment.minutes),
                color = colors.accent,
                style = AppType.captionStrong
            )

            ClassMoment.Later, ClassMoment.Past -> Unit
        }
    }
}

@Composable
private fun ClassProgress(moment: ClassMoment.Now) {
    val colors = AppTheme.colors
    Row(
        Modifier.padding(top = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(Modifier.weight(1f).height(4.dp).background(colors.track, CircleShape)) {
            Box(
                Modifier
                    .fillMaxWidth(moment.progress.coerceIn(0f, 1f))
                    .fillMaxHeight()
                    .background(colors.accent, CircleShape)
            )
        }
        Text(
            text = stringResource(R.string.class_ends_in, moment.minutesLeft),
            color = colors.accent,
            style = AppType.captionStrong
        )
    }
}
