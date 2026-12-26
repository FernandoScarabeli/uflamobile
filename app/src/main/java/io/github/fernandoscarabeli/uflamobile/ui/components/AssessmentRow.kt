package io.github.fernandoscarabeli.uflamobile.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import io.github.fernandoscarabeli.uflamobile.R
import io.github.fernandoscarabeli.uflamobile.ui.asGrade
import io.github.fernandoscarabeli.uflamobile.ui.theme.AppTheme
import io.github.fernandoscarabeli.uflamobile.ui.theme.AppType

/**
 * Uma avaliação da matéria. [detail] é o peso e a data.
 *
 * [note] fica embaixo da nota: quantos pontos ela deu ou, sem nota, quanto tirar.
 */
@Composable
fun AssessmentRow(
    label: String,
    name: String,
    detail: String,
    grade: Double?,
    note: String?,
    modifier: Modifier = Modifier
) {
    val colors = AppTheme.colors
    Row(
        modifier
            .fillMaxWidth()
            .semantics(mergeDescendants = true) {}
            .padding(horizontal = 16.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        NeutralPlate(label)
        Column(Modifier.weight(1f), Arrangement.spacedBy(2.dp)) {
            Text(name, color = colors.text, style = AppType.bodyStrong)
            Text(detail, color = colors.secondaryText, style = AppType.label)
        }
        Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(2.dp)) {
            if (grade != null) {
                Text(grade.asGrade(), color = colors.text, style = AppType.numberSmall)
                if (note != null) Text(note, color = colors.secondaryText, style = AppType.caption)
            } else {
                Tag(stringResource(R.string.tag_not_graded), tone = TagTone.WARNING)
                if (note != null) Text(note, color = colors.warning, style = AppType.captionStrong)
            }
        }
    }
}
