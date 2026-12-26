package io.github.fernandoscarabeli.uflamobile.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.fernandoscarabeli.uflamobile.R
import io.github.fernandoscarabeli.uflamobile.domain.GradeStanding
import io.github.fernandoscarabeli.uflamobile.ui.asRoundedPoints
import io.github.fernandoscarabeli.uflamobile.ui.theme.AppTheme
import io.github.fernandoscarabeli.uflamobile.ui.theme.AppType

/** Uma matéria na lista de notas: código, nome, pontos e barra. */
@Composable
fun SubjectRow(
    code: String,
    name: String,
    standing: GradeStanding,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isNew: Boolean = false
) {
    val colors = AppTheme.colors
    Column(
        modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(start = 16.dp, top = 14.dp, end = 12.dp, bottom = 14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Plate(code)
            if (isLargeText()) Spacer(Modifier.weight(1f)) else NameWithTag(name, isNew, Modifier.weight(1f))
            Points(standing)
            Icon(painterResource(R.drawable.ic_forward), null, Modifier.size(20.dp), colors.tertiaryText)
        }
        if (isLargeText()) NameWithTag(name, isNew)
        if (standing != GradeStanding.NotGraded) GradeBar(standing)
    }
}

private const val LARGE_FONT_SCALE = 1.3f

/** Com a letra do celular aumentada, o que cabia numa linha precisa de mais espaço. */
@Composable
internal fun isLargeText() = LocalDensity.current.fontScale >= LARGE_FONT_SCALE

/** Nome em até duas linhas, com "Novo" sempre visível ao lado. */
@Composable
internal fun NameWithTag(name: String, isNew: Boolean, modifier: Modifier = Modifier) {
    Row(modifier, Arrangement.spacedBy(8.dp), Alignment.CenterVertically) {
        Text(
            text = name,
            modifier = Modifier.weight(1f, fill = false),
            color = AppTheme.colors.text,
            style = AppType.bodyStrong,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
        if (isNew) Tag(stringResource(R.string.tag_new))
    }
}

@Composable
private fun Points(standing: GradeStanding) {
    val points = when (standing) {
        GradeStanding.NotGraded -> null
        is GradeStanding.Passed -> standing.points
        is GradeStanding.InProgress -> standing.points
        is GradeStanding.OutOfReach -> standing.points
        is GradeStanding.BelowPassing -> standing.points
    }
    val colors = AppTheme.colors
    Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
        Text(
            text = points?.asRoundedPoints() ?: stringResource(R.string.no_points),
            modifier = Modifier.alignByBaseline(),
            color = colors.text,
            style = AppType.numberSmall
        )
        if (points != null) {
            Text(
                text = stringResource(R.string.points_unit),
                modifier = Modifier.alignByBaseline(),
                color = colors.secondaryText,
                style = AppType.caption
            )
        }
    }
}
