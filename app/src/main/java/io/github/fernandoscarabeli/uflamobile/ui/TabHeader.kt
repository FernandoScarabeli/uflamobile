package io.github.fernandoscarabeli.uflamobile.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.fernandoscarabeli.uflamobile.R
import io.github.fernandoscarabeli.uflamobile.data.StudentData
import io.github.fernandoscarabeli.uflamobile.ui.components.AnimatedSwap
import io.github.fernandoscarabeli.uflamobile.ui.components.RoundIconButton
import io.github.fernandoscarabeli.uflamobile.ui.theme.AppTheme
import io.github.fernandoscarabeli.uflamobile.ui.theme.AppType
import java.time.LocalDate

/**
 * Topo das abas, sempre igual: a hora dos dados, o título e Atualizar. Se um site falhar, o
 * aviso vem logo abaixo. Com [usesMoodle] falso, o Campus Virtual não entra na conta. [trailing]
 * fica depois do Atualizar.
 */
@Composable
fun TabHeader(
    title: String,
    student: StudentData,
    update: UpdateState,
    today: LocalDate,
    onRefresh: () -> Unit,
    usesMoodle: Boolean = true,
    trailing: (@Composable () -> Unit)? = null
) {
    val colors = AppTheme.colors
    // Com dois sites, vale a hora do mais desatualizado.
    val updatedAt = listOfNotNull(student.sigUpdatedAt, student.moodleUpdatedAt.takeIf { usesMoodle }).minOrNull()
    val status = when {
        update.isUpdating -> stringResource(R.string.updating)

        updatedAt != null -> stringResource(R.string.updated_at, updatedAt.toLocal().asUpdateTime(today))

        // A linha continua ali, pro título não mudar de lugar.
        else -> ""
    }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f), Arrangement.spacedBy(2.dp)) {
            AnimatedSwap(status, Modifier.semantics { liveRegion = LiveRegionMode.Polite }) {
                Text(it, color = colors.secondaryText, style = AppType.labelMedium)
            }
            Text(
                title,
                Modifier.semantics { heading() },
                colors.text,
                style = AppType.titleLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        RoundIconButton(
            R.drawable.ic_refresh,
            stringResource(R.string.home_refresh),
            onRefresh,
            isEnabled = !update.isUpdating,
            isSpinning = update.isUpdating
        )
        trailing?.invoke()
    }
    AnimatedSwap(updateProblems(update.sigError, update.moodleError.takeIf { usesMoodle })) {
        UpdateProblem(it, onRetry = onRefresh)
    }
}

/** Some se não houver [messages]. */
@Composable
internal fun UpdateProblem(messages: List<Int>, detail: String? = null, onRetry: () -> Unit) {
    if (messages.isEmpty()) return
    val colors = AppTheme.colors
    Column(
        Modifier
            .padding(top = 20.dp)
            .fillMaxWidth()
            .background(colors.errorBackground, RoundedCornerShape(16.dp))
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            Modifier.semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite },
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(painterResource(R.drawable.ic_alert), null, Modifier.size(22.dp), colors.error)
            Column(Modifier.padding(top = 2.dp), Arrangement.spacedBy(3.dp)) {
                messages.forEach { Text(stringResource(it), color = colors.text, style = AppType.bodyStrong) }
                if (detail != null) Text(detail, color = colors.secondaryText, style = AppType.label)
            }
        }
        Row(
            Modifier
                .clip(RoundedCornerShape(12.dp))
                .background(colors.surface)
                .clickable(role = Role.Button, onClick = onRetry)
                .heightIn(min = 48.dp)
                .padding(start = 12.dp, end = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(painterResource(R.drawable.ic_refresh), null, Modifier.size(18.dp), colors.text)
            Text(
                stringResource(R.string.retry),
                Modifier.padding(top = 2.dp),
                colors.text,
                style = AppType.labelField
            )
        }
    }
}
