package io.github.fernandoscarabeli.uflamobile.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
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
import io.github.fernandoscarabeli.uflamobile.ui.theme.AppTheme
import io.github.fernandoscarabeli.uflamobile.ui.theme.AppType
import io.github.fernandoscarabeli.uflamobile.ui.theme.animatedColor

/** "Faltas 3 / 8 dias". Sem limite conhecido, só o total. */
@Composable
fun AbsenceHeader(count: AbsenceCount, modifier: Modifier = Modifier) {
    val colors = AppTheme.colors
    val limit = count.limit
    val isAtLimit = limit != null && count.total >= limit
    Row(
        modifier.fillMaxWidth().semantics(mergeDescendants = true) { heading() },
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(
            text = stringResource(R.string.absences),
            modifier = Modifier.weight(1f).alignByBaseline(),
            color = colors.text,
            style = AppType.titleSection
        )
        Text(
            text = count.total.toString(),
            modifier = Modifier.alignByBaseline(),
            color = if (isAtLimit) colors.warning else colors.text,
            style = AppType.numberSmall
        )
        Text(
            text = if (limit != null) {
                pluralStringResource(R.plurals.absences_limit, limit, limit)
            } else {
                pluralStringResource(R.plurals.absences_unit, count.total)
            },
            modifier = Modifier.alignByBaseline(),
            color = colors.secondaryText,
            style = AppType.labelMedium
        )
    }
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
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                repeat(count.limit) { day ->
                    val color by animatedColor(
                        when {
                            day < count.fromSig -> colors.secondaryText
                            day < count.total -> colors.accent
                            else -> colors.track
                        }
                    )
                    Spacer(Modifier.weight(1f).height(6.dp).background(color, CircleShape))
                }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            Legend(stringResource(R.string.absences_from_sig), colors.secondaryText)
            Legend(stringResource(R.string.absences_from_student), colors.accent)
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
