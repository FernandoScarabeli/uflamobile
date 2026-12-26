package io.github.fernandoscarabeli.uflamobile.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import io.github.fernandoscarabeli.uflamobile.R
import io.github.fernandoscarabeli.uflamobile.ui.shortWeekday
import io.github.fernandoscarabeli.uflamobile.ui.theme.AppTheme
import io.github.fernandoscarabeli.uflamobile.ui.theme.AppType
import java.time.LocalDate

private val DayShape = RoundedCornerShape(14.dp)

enum class DayClasses { IN_PERSON, ONLINE_ONLY, NONE }

/** Um dia da faixa da semana, que divide a largura por sete. Ponto cheio é aula presencial, vazado é só online. */
@Composable
fun WeekDay(
    date: LocalDate,
    classes: DayClasses,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isToday: Boolean = false
) {
    val colors = AppTheme.colors
    val description = stringResource(
        when (classes) {
            DayClasses.IN_PERSON -> R.string.day_with_class
            DayClasses.ONLINE_ONLY -> R.string.day_online_only
            DayClasses.NONE -> R.string.day_without_class
        }
    )
    val numberColor = when {
        isSelected -> colors.onSign
        classes == DayClasses.NONE -> colors.tertiaryText
        else -> colors.text
    }
    val dotColor = if (isSelected) colors.onSign else colors.accent

    Column(
        modifier
            .defaultMinSize(minHeight = 66.dp)
            .clip(DayShape)
            .background(if (isSelected) colors.sign else Color.Transparent)
            .then(if (isToday && !isSelected) Modifier.border(1.5.dp, colors.accent, DayShape) else Modifier)
            .selectable(isSelected, role = Role.Tab, onClick = onClick)
            .semantics { stateDescription = description }
            .padding(vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = date.shortWeekday(),
            color = if (isSelected) colors.onSignSecondary else colors.secondaryText,
            style = AppType.caption
        )
        Text(date.dayOfMonth.toString(), color = numberColor, style = AppType.titleCard)
        Spacer(
            Modifier.size(5.dp).then(
                when (classes) {
                    DayClasses.IN_PERSON -> Modifier.background(dotColor, CircleShape)
                    DayClasses.ONLINE_ONLY -> Modifier.border(1.2.dp, dotColor, CircleShape)
                    DayClasses.NONE -> Modifier
                }
            )
        )
    }
}
