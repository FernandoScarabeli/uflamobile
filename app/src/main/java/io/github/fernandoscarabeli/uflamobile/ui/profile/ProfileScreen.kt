package io.github.fernandoscarabeli.uflamobile.ui.profile

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import io.github.fernandoscarabeli.uflamobile.R
import io.github.fernandoscarabeli.uflamobile.data.StudentData
import io.github.fernandoscarabeli.uflamobile.data.local.ThemeChoice
import io.github.fernandoscarabeli.uflamobile.domain.CourseProgress
import io.github.fernandoscarabeli.uflamobile.domain.Requirement
import io.github.fernandoscarabeli.uflamobile.domain.TermCra
import io.github.fernandoscarabeli.uflamobile.notifications.NotificationKind
import io.github.fernandoscarabeli.uflamobile.ui.AppSettings
import io.github.fernandoscarabeli.uflamobile.ui.TabHeader
import io.github.fernandoscarabeli.uflamobile.ui.UpdateState
import io.github.fernandoscarabeli.uflamobile.ui.asCra
import io.github.fernandoscarabeli.uflamobile.ui.asHours
import io.github.fernandoscarabeli.uflamobile.ui.asPersonName
import io.github.fernandoscarabeli.uflamobile.ui.components.AnimatedSwap
import io.github.fernandoscarabeli.uflamobile.ui.components.BackButton
import io.github.fernandoscarabeli.uflamobile.ui.components.CardShape
import io.github.fernandoscarabeli.uflamobile.ui.components.EmptyCard
import io.github.fernandoscarabeli.uflamobile.ui.components.ListCard
import io.github.fernandoscarabeli.uflamobile.ui.components.Loading
import io.github.fernandoscarabeli.uflamobile.ui.components.ONGOING_ALPHA
import io.github.fernandoscarabeli.uflamobile.ui.components.ProgressBar
import io.github.fernandoscarabeli.uflamobile.ui.components.ScreenColumn
import io.github.fernandoscarabeli.uflamobile.ui.components.SectionTitle
import io.github.fernandoscarabeli.uflamobile.ui.components.SegmentedSelector
import io.github.fernandoscarabeli.uflamobile.ui.components.SkeletonBlock
import io.github.fernandoscarabeli.uflamobile.ui.components.SkeletonRow
import io.github.fernandoscarabeli.uflamobile.ui.components.isLargeText
import io.github.fernandoscarabeli.uflamobile.ui.theme.AppTheme
import io.github.fernandoscarabeli.uflamobile.ui.theme.AppType
import io.github.fernandoscarabeli.uflamobile.ui.theme.rememberFirstFill
import java.time.LocalDate

/** O que dá pra fazer em Meu perfil. */
class ProfileActions(
    val onBack: () -> Unit,
    val onRefresh: () -> Unit,
    val onTheme: (ThemeChoice) -> Unit,
    val onSetNotification: (NotificationKind, Boolean) -> Unit,
    val onSignOut: () -> Unit
)

@Composable
fun ProfileScreen(
    student: StudentData,
    update: UpdateState,
    today: LocalDate,
    settings: AppSettings,
    actions: ProfileActions
) {
    var isSigningOut by rememberSaveable { mutableStateOf(false) }
    ScreenColumn {
        BackButton(actions.onBack)
        Spacer(Modifier.height(20.dp))
        TabHeader(stringResource(R.string.profile_title), student, update, today, actions.onRefresh, usesMoodle = false)
        val state = when {
            student.progress != null -> ProfileState.READY
            update.isUpdating || (student.sigUpdatedAt == null && update.sigError == null) -> ProfileState.LOADING
            update.sigError == null -> ProfileState.EMPTY
            else -> ProfileState.FAILED
        }
        AnimatedSwap(state) {
            when (it) {
                ProfileState.READY -> student.progress?.let { progress -> Content(progress) }

                ProfileState.LOADING -> Loading { Skeleton() }

                ProfileState.EMPTY ->
                    EmptyCard(stringResource(R.string.profile_no_course), Modifier.padding(top = 20.dp))

                // O aviso do topo já explica.
                ProfileState.FAILED -> Unit
            }
        }
        SectionTitle(stringResource(R.string.notifications))
        ListCard(NotificationKind.entries) { kind ->
            NotificationRow(kind, kind in settings.notifications) { actions.onSetNotification(kind, it) }
        }
        SectionTitle(stringResource(R.string.theme))
        SegmentedSelector(
            ThemeChoice.entries.map { stringResource(it.label) },
            settings.theme.ordinal,
            { actions.onTheme(ThemeChoice.entries[it]) }
        )
        SignOutRow { isSigningOut = true }
    }
    if (isSigningOut) {
        SignOutDialog(
            onConfirm = {
                isSigningOut = false
                actions.onSignOut()
            },
            onDismiss = { isSigningOut = false }
        )
    }
}

@Composable
private fun NotificationRow(kind: NotificationKind, isOn: Boolean, onSet: (Boolean) -> Unit) {
    val colors = AppTheme.colors
    Row(
        Modifier
            .fillMaxWidth()
            .toggleable(isOn, role = Role.Switch, onValueChange = onSet)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        Arrangement.spacedBy(12.dp),
        Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f), Arrangement.spacedBy(2.dp)) {
            Text(stringResource(kind.label), color = colors.text, style = AppType.bodyStrong)
            Text(stringResource(kind.detail), color = colors.secondaryText, style = AppType.label)
        }
        Switch(
            isOn,
            // Quem responde ao toque é a linha inteira.
            onCheckedChange = null,
            colors = SwitchDefaults.colors(
                checkedThumbColor = colors.onSign,
                checkedTrackColor = colors.sign,
                uncheckedThumbColor = colors.secondaryText,
                uncheckedTrackColor = colors.surface,
                uncheckedBorderColor = colors.strongBorder
            )
        )
    }
}

private val ThemeChoice.label: Int
    get() = when (this) {
        ThemeChoice.SYSTEM -> R.string.theme_system
        ThemeChoice.LIGHT -> R.string.theme_light
        ThemeChoice.DARK -> R.string.theme_dark
    }

private enum class ProfileState { READY, LOADING, EMPTY, FAILED }

@Composable
private fun ColumnScope.Content(progress: CourseProgress) {
    val colors = AppTheme.colors
    val fill = rememberFirstFill()
    Column(Modifier.padding(top = 20.dp), Arrangement.spacedBy(4.dp)) {
        Text(progress.studentName.asPersonName(), color = colors.text, style = AppType.titleSection)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            val period = progress.period?.let { stringResource(R.string.profile_period, it) }
            val enrollment = stringResource(R.string.profile_enrollment, progress.enrollmentNumber)
            listOfNotNull(period, enrollment).forEach {
                Text(it, color = colors.secondaryText, style = AppType.body)
            }
        }
    }
    CourseCard(progress, fill)

    SectionTitle(stringResource(R.string.profile_missing))
    ListCard(progress.rows()) { RequirementRow(it, fill) }

    if (progress.cra != null) {
        Row(Modifier.semantics(mergeDescendants = true) {}, verticalAlignment = Alignment.CenterVertically) {
            SectionTitle(stringResource(R.string.profile_cra), Modifier.weight(1f))
            Text(
                progress.cra.asCra(),
                Modifier.padding(top = 12.dp),
                colors.text,
                style = AppType.numberSmall
            )
        }
        if (progress.craByTerm.isNotEmpty()) CraChart(progress.craByTerm, fill)
    }
}

private val CourseShape = RoundedCornerShape(20.dp)

/** A placa verde do curso: quanto já foi e quando o SIG prevê a formatura. */
@Composable
private fun CourseCard(progress: CourseProgress, fill: () -> Float) {
    val colors = AppTheme.colors
    val ongoing = colors.onSign.copy(alpha = 0.55f)
    val track = colors.onSign.copy(alpha = 0.22f)
    Column(
        Modifier
            .padding(top = 20.dp)
            .fillMaxWidth()
            .background(colors.sign, CourseShape)
            .padding(start = 20.dp, top = 22.dp, end = 20.dp, bottom = 16.dp),
        Arrangement.spacedBy(18.dp)
    ) {
        Column(Modifier.semantics(mergeDescendants = true) {}) {
            Text(progress.course, color = colors.onSign, style = AppType.titleMedium)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    // Sempre pra baixo, pra só chegar a 100% quando acabar mesmo.
                    stringResource(R.string.profile_percent, progress.percentDone.toInt()),
                    Modifier.alignByBaseline(),
                    colors.onSign,
                    style = AppType.numberHuge
                )
                Text(
                    stringResource(R.string.profile_concluded),
                    Modifier.alignByBaseline(),
                    colors.onSignSecondary,
                    style = AppType.bodyLarge
                )
            }
        }
        val hours = progress.hours
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
            ProgressBar(hours, 12.dp, colors.onSign, ongoing, track, Modifier.weight(1f), fill)
            Icon(painterResource(R.drawable.ic_grades), null, Modifier.size(26.dp), colors.onSign)
        }
        FlowRow(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Legend(colors.onSign, stringResource(R.string.profile_done), hours.counted)
            Legend(ongoing, stringResource(R.string.profile_ongoing), hours.countedOngoing)
            Legend(track, stringResource(R.string.profile_left), hours.missing)
        }
        if (progress.expectedEnd != null) {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                HorizontalDivider(color = colors.onSign.copy(alpha = 0.2f))
                Row(
                    Modifier.semantics(mergeDescendants = true) {},
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        stringResource(R.string.profile_expected_end),
                        Modifier.weight(1f),
                        colors.onSignSecondary,
                        style = AppType.bodyMedium
                    )
                    Text(progress.expectedEnd, color = colors.onSign, style = AppType.titleCard)
                }
            }
        }
    }
}

@Composable
private fun Legend(color: Color, label: String, hours: Int) {
    val colors = AppTheme.colors
    Column(Modifier.semantics(mergeDescendants = true) {}, Arrangement.spacedBy(4.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(10.dp).background(color, RoundedCornerShape(3.dp)))
            Text(label, color = colors.onSignSecondary, style = AppType.label)
        }
        Text(hours.asHours(), color = colors.onSign, style = AppType.titleCard)
    }
}

private class RequirementItem(
    val name: String,
    val progress: Requirement,
    val detail: String? = null,
    /** Atividades aparecem como "3 de 7", e não em horas. */
    val isHours: Boolean = true
)

@Composable
private fun CourseProgress.rows(): List<RequirementItem> {
    val electivesLabel = stringResource(R.string.profile_electives)
    val rows = mutableListOf(RequirementItem(stringResource(R.string.profile_mandatory), mandatory))
    // O total de eletivas vem sem nome, e os subgrupos com o nome da área.
    electivesToShow.mapTo(rows) {
        if (it.name.isEmpty()) RequirementItem(electivesLabel, it) else RequirementItem(it.name, it, electivesLabel)
    }
    internship?.let { rows += RequirementItem(stringResource(R.string.profile_internship), it) }
    complementary?.let {
        rows += RequirementItem(stringResource(R.string.profile_complementary), it, isHours = false)
    }
    extension?.let { rows += RequirementItem(stringResource(R.string.profile_extension), it, isHours = false) }
    return rows
}

@Composable
private fun RequirementRow(item: RequirementItem, fill: () -> Float) {
    val colors = AppTheme.colors
    Column(
        Modifier
            .fillMaxWidth()
            .semantics(mergeDescendants = true) {}
            .padding(start = 16.dp, top = 14.dp, end = 16.dp, bottom = 16.dp),
        Arrangement.spacedBy(10.dp)
    ) {
        if (isLargeText()) {
            RequirementName(item)
            RequirementStatus(item)
        } else {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                RequirementName(item, Modifier.weight(1f))
                RequirementStatus(item)
            }
        }
        ProgressBar(
            item.progress,
            8.dp,
            colors.accent,
            colors.accent.copy(alpha = ONGOING_ALPHA),
            colors.track,
            fill = fill
        )
    }
}

@Composable
private fun RequirementName(item: RequirementItem, modifier: Modifier = Modifier) {
    val colors = AppTheme.colors
    Column(modifier, Arrangement.spacedBy(2.dp)) {
        Text(item.name, color = colors.text, style = AppType.bodyStrong)
        if (item.detail != null) Text(item.detail, color = colors.secondaryText, style = AppType.label)
    }
}

@Composable
private fun RequirementStatus(item: RequirementItem) {
    val progress = item.progress
    val colors = AppTheme.colors
    when {
        progress.isDone -> Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(painterResource(R.drawable.ic_check), null, Modifier.size(20.dp), colors.accent)
            Text(stringResource(R.string.profile_done), color = colors.accent, style = AppType.bodyStrong)
        }

        !item.isHours -> NumberWithText(
            progress.done.toString(),
            after = stringResource(R.string.profile_out_of, progress.required)
        )

        // O que falta já está todo em andamento.
        progress.missing == 0 ->
            Text(stringResource(R.string.profile_ongoing), color = colors.text, style = AppType.bodyStrong)

        else -> NumberWithText(progress.missing.asHours(), before = stringResource(R.string.profile_missing_hours))
    }
}

@Composable
private fun NumberWithText(number: String, before: String? = null, after: String? = null) {
    val colors = AppTheme.colors
    Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
        if (before != null) Text(before, Modifier.alignByBaseline(), colors.secondaryText, style = AppType.label)
        Text(number, Modifier.alignByBaseline(), colors.text, style = AppType.numberSmall)
        if (after != null) Text(after, Modifier.alignByBaseline(), colors.secondaryText, style = AppType.label)
    }
}

// O que cabe lado a lado num celular estreito sem cortar "2026/1".
private const val MAX_TERMS = 6
private const val MAX_TERMS_LARGE_TEXT = 3
private const val DP_PER_POINT = 0.8

/** O CRA de cada semestre. O último fica em destaque. */
@Composable
private fun CraChart(terms: List<TermCra>, fill: () -> Float) {
    val colors = AppTheme.colors
    val shown = terms.takeLast(if (isLargeText()) MAX_TERMS_LARGE_TEXT else MAX_TERMS)
    ListCard(listOf(shown)) { columns ->
        Row(
            Modifier.fillMaxWidth().padding(16.dp),
            Arrangement.spacedBy(12.dp),
            Alignment.Bottom
        ) {
            columns.forEach { term ->
                val isLast = term == columns.last()
                Column(
                    Modifier.weight(1f).semantics(mergeDescendants = true) {},
                    Arrangement.spacedBy(6.dp),
                    Alignment.CenterHorizontally
                ) {
                    Text(term.cra.asCra(), color = colors.text, style = AppType.bodyStrong, maxLines = 1)
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .height((term.cra * DP_PER_POINT).dp)
                            .graphicsLayer {
                                scaleY = fill()
                                transformOrigin = TransformOrigin(0.5f, 1f)
                            }
                            .background(
                                if (isLast) colors.accent else colors.accent.copy(alpha = ONGOING_ALPHA),
                                RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp)
                            )
                    )
                    Text(
                        term.term,
                        color = if (isLast) colors.text else colors.secondaryText,
                        style = if (isLast) AppType.captionStrong else AppType.caption,
                        textAlign = TextAlign.Center,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
private fun SignOutRow(onClick: () -> Unit) {
    val colors = AppTheme.colors
    Row(
        Modifier
            .padding(top = 24.dp)
            .fillMaxWidth()
            .clip(CardShape)
            .background(colors.surface)
            .border(1.dp, colors.border, CardShape)
            .clickable(role = Role.Button, onClick = onClick)
            .heightIn(min = 52.dp)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        Arrangement.spacedBy(12.dp),
        Alignment.CenterVertically
    ) {
        Icon(painterResource(R.drawable.ic_sign_out), null, Modifier.size(22.dp), colors.error)
        Text(stringResource(R.string.sign_out), color = colors.error, style = AppType.bodyStrong)
    }
}

@Composable
private fun Skeleton() {
    Column(Modifier.padding(top = 24.dp), Arrangement.spacedBy(10.dp)) {
        SkeletonBlock(170.dp, 14.dp)
        SkeletonBlock(220.dp, 12.dp)
    }
    Box(
        Modifier
            .padding(vertical = 20.dp)
            .fillMaxWidth()
            .height(290.dp)
            .background(AppTheme.colors.skeleton, CourseShape)
    )
    ListCard(List(2) { it }) { SkeletonRow() }
}
