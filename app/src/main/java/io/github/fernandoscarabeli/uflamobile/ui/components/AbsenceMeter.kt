package io.github.fernandoscarabeli.uflamobile.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import io.github.fernandoscarabeli.uflamobile.R
import io.github.fernandoscarabeli.uflamobile.domain.AbsenceCount
import io.github.fernandoscarabeli.uflamobile.domain.AbsenceLevel
import io.github.fernandoscarabeli.uflamobile.ui.theme.AppTheme
import io.github.fernandoscarabeli.uflamobile.ui.theme.AppType
import io.github.fernandoscarabeli.uflamobile.ui.theme.animatedColor

/** Cor do número e do aviso. Nula quando está tranquilo. */
@Composable
internal fun AbsenceLevel.alertColor(): Color? = when (this) {
    AbsenceLevel.SAFE -> null
    AbsenceLevel.WARNING -> AppTheme.colors.warning
    AbsenceLevel.AT_LIMIT, AbsenceLevel.OVER_LIMIT -> AppTheme.colors.error
}

/** "Faltas 3 / 8 dias". Sem limite conhecido, só o total. */
@Composable
fun AbsenceHeader(count: AbsenceCount, modifier: Modifier = Modifier) {
    Row(
        modifier.fillMaxWidth().semantics(mergeDescendants = true) { heading() },
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(
            text = stringResource(R.string.absences),
            modifier = Modifier.weight(1f).alignByBaseline(),
            color = AppTheme.colors.text,
            style = AppType.titleSection
        )
        AbsenceTotal(count)
    }
}

/** "3 / 8 dias", com o número na cor do aviso. */
@Composable
internal fun RowScope.AbsenceTotal(count: AbsenceCount) {
    val limit = count.limit
    Text(
        text = count.total.toString(),
        modifier = Modifier.alignByBaseline(),
        color = count.level.alertColor() ?: AppTheme.colors.text,
        style = AppType.numberSmall
    )
    Text(
        text = if (limit != null) {
            pluralStringResource(R.plurals.absences_limit, limit, limit)
        } else {
            pluralStringResource(R.plurals.absences_unit, count.total)
        },
        modifier = Modifier.alignByBaseline(),
        color = AppTheme.colors.secondaryText,
        style = AppType.labelMedium
    )
}

/** Um traço por dia do limite, com quem contou cada falta: o SIG ou o aluno. */
@Composable
fun AbsenceMeter(count: AbsenceCount, modifier: Modifier = Modifier) {
    val colors = AppTheme.colors
    val description = stringResource(R.string.absences_description, count.fromSig, count.notInSig)
    Column(
        modifier.fillMaxWidth().clearAndSetSemantics { contentDescription = description },
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (count.limit != null) {
            DayMarks(count.limit) { day ->
                when {
                    day < count.fromSig -> colors.secondaryText
                    day < count.total -> colors.accent
                    else -> colors.track
                }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            Legend(stringResource(R.string.absences_from_sig), colors.secondaryText)
            Legend(stringResource(R.string.absences_from_student), colors.accent)
        }
    }
}

/** Um traço por dia do limite, na cor do aviso. O texto ao lado já diz o mesmo pra quem usa leitor de tela. */
@Composable
internal fun AbsenceBar(count: AbsenceCount) {
    val colors = AppTheme.colors
    val marked = when (count.level) {
        AbsenceLevel.SAFE -> colors.accent
        AbsenceLevel.WARNING -> colors.warningBar
        AbsenceLevel.AT_LIMIT, AbsenceLevel.OVER_LIMIT -> colors.error
    }
    DayMarks(count.limit ?: return) { day -> if (day < count.total) marked else colors.track }
}

@Composable
private fun DayMarks(limit: Int, colorOf: (day: Int) -> Color) {
    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        repeat(limit) { day ->
            val color by animatedColor(colorOf(day))
            Spacer(Modifier.weight(1f).height(6.dp).background(color, CircleShape))
        }
    }
}

@Composable
private fun Legend(text: String, color: Color) {
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
        Spacer(Modifier.size(8.dp).background(color, RoundedCornerShape(2.dp)))
        Text(text, color = AppTheme.colors.secondaryText, style = AppType.caption)
    }
}
