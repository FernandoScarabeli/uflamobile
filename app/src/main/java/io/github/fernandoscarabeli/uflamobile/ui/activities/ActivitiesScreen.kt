package io.github.fernandoscarabeli.uflamobile.ui.activities

import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import io.github.fernandoscarabeli.uflamobile.R
import io.github.fernandoscarabeli.uflamobile.data.StudentData
import io.github.fernandoscarabeli.uflamobile.domain.Activity
import io.github.fernandoscarabeli.uflamobile.ui.TabHeader
import io.github.fernandoscarabeli.uflamobile.ui.UpdateState
import io.github.fernandoscarabeli.uflamobile.ui.components.AnimatedSwap
import io.github.fernandoscarabeli.uflamobile.ui.components.CardShape
import io.github.fernandoscarabeli.uflamobile.ui.components.ListCard
import io.github.fernandoscarabeli.uflamobile.ui.components.Loading
import io.github.fernandoscarabeli.uflamobile.ui.components.ScreenColumn
import io.github.fernandoscarabeli.uflamobile.ui.components.SectionTitle
import io.github.fernandoscarabeli.uflamobile.ui.components.SegmentedSelector
import io.github.fernandoscarabeli.uflamobile.ui.components.SkeletonRow
import io.github.fernandoscarabeli.uflamobile.ui.components.dashedBorder
import io.github.fernandoscarabeli.uflamobile.ui.theme.AppMotion
import io.github.fernandoscarabeli.uflamobile.ui.theme.AppTheme
import io.github.fernandoscarabeli.uflamobile.ui.theme.AppType
import io.github.fernandoscarabeli.uflamobile.ui.theme.pressScale
import java.time.LocalDateTime

class ActivitiesActions(
    val onRefresh: () -> Unit,
    val onOpen: (Activity) -> Unit,
    val onAdd: () -> Unit,
    val onDone: () -> Unit,
    val onDeleted: () -> Unit,
    /** Recebe o código da matéria. */
    val onSubjectMaterials: (String) -> Unit,
    val onOpenUrl: (String) -> Unit
)

private const val ADD_BUTTON_SMALL = 0.92f

/** Provas e entregas por data, e os materiais. [hasNotice] sobe o botão pra não ficar embaixo do aviso. */
@Composable
fun ActivitiesScreen(
    student: StudentData,
    update: UpdateState,
    now: LocalDateTime,
    actions: ActivitiesActions,
    hasNotice: Boolean = false
) {
    var segment by rememberSaveable { mutableIntStateOf(0) }
    val today = now.toLocalDate()
    Box(Modifier.fillMaxSize()) {
        ScreenColumn {
            TabHeader(
                stringResource(R.string.tab_activities),
                student,
                update,
                today,
                actions.onRefresh
            )
            SegmentedSelector(
                listOf(stringResource(R.string.activities_due), stringResource(R.string.materials)),
                segment,
                { segment = it },
                Modifier.padding(top = 20.dp)
            )
            AnimatedSwap(segment, direction = { from, to -> to - from }) {
                if (it == 0) {
                    Pending(student, update, now, actions)
                    // O fim da lista não pode ficar embaixo do botão.
                    Spacer(Modifier.height(72.dp))
                } else {
                    MaterialsOverview(student, update, today, actions.onSubjectMaterials, actions.onOpenUrl)
                }
            }
        }
        val bottom by animateDpAsState(
            if (hasNotice) 84.dp else 16.dp,
            tween(AppMotion.TAB_MILLIS, 0, AppMotion.enter),
            label = "addButton"
        )
        AnimatedVisibility(
            segment == 0,
            Modifier.align(Alignment.BottomEnd),
            enter = AppMotion.fadeIn() +
                scaleIn(tween(AppMotion.TAB_MILLIS, 0, AppMotion.enter), ADD_BUTTON_SMALL),
            exit = AppMotion.fadeOut() +
                scaleOut(tween(AppMotion.TAB_MILLIS, 0, AppMotion.enter), ADD_BUTTON_SMALL)
        ) {
            AddButton(actions.onAdd, Modifier.padding(end = 20.dp, bottom = bottom))
        }
    }
}

@Composable
private fun Pending(student: StudentData, update: UpdateState, now: LocalDateTime, actions: ActivitiesActions) {
    val active = student.activities.active
    val periods = remember(active, now) { active.pendingByPeriod(now) }
    val doneCount = active.size - periods.values.sumOf { it.size }
    val hasNoData = student.sigUpdatedAt == null && student.moodleUpdatedAt == null

    val isLoading = periods.isEmpty() && hasNoData && update.sigError == null && update.moodleError == null
    AnimatedSwap(isLoading) {
        if (it) {
            Loading(Modifier.padding(top = 20.dp)) { ListCard(List(4) { it }) { SkeletonRow() } }
        } else {
            Periods(student, periods, now, actions)
            if (periods.isEmpty() && !hasNoData) NothingPending()
        }
    }
    val archives = listOf(
        Archive(R.drawable.ic_check, stringResource(R.string.activities_done), doneCount, actions.onDone),
        Archive(
            R.drawable.ic_delete,
            stringResource(R.string.activities_deleted),
            student.activities.deleted.size,
            actions.onDeleted
        )
    ).filter { it.count > 0 }
    if (archives.isNotEmpty()) ListCard(archives, Modifier.padding(top = 24.dp)) { ArchiveRow(it) }
}

@Composable
private fun Periods(
    student: StudentData,
    periods: Map<ActivityPeriod, List<Activity>>,
    now: LocalDateTime,
    actions: ActivitiesActions
) {
    periods.forEach { (period, activities) ->
        SectionTitle(stringResource(period.title))
        ListCard(activities) { ActivityItem(it, student.subjectNameOf(it), now, onClick = { actions.onOpen(it) }) }
    }
}

@Composable
private fun NothingPending() {
    val colors = AppTheme.colors
    Row(
        Modifier
            .padding(top = 20.dp)
            .fillMaxWidth()
            .dashedBorder(colors.tertiaryText, 1.dp, 16.dp)
            .heightIn(min = 56.dp)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(painterResource(R.drawable.ic_check), null, Modifier.size(22.dp), colors.secondaryText)
        Text(
            stringResource(R.string.activities_none),
            Modifier.padding(top = 2.dp),
            colors.secondaryText,
            style = AppType.bodyMedium
        )
    }
}

private class Archive(@param:DrawableRes val icon: Int, val title: String, val count: Int, val onOpen: () -> Unit)

@Composable
private fun ArchiveRow(archive: Archive) {
    val colors = AppTheme.colors
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(role = Role.Button, onClick = archive.onOpen)
            .heightIn(min = 50.dp)
            .padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(painterResource(archive.icon), null, Modifier.size(22.dp), colors.secondaryText)
        Text(archive.title, Modifier.weight(1f).padding(top = 2.dp), colors.text, style = AppType.bodyStrong)
        Text(archive.count.toString(), Modifier.padding(top = 2.dp), colors.secondaryText, style = AppType.labelStrong)
        Icon(painterResource(R.drawable.ic_forward), null, Modifier.size(18.dp), colors.tertiaryText)
    }
}

@Composable
private fun AddButton(onClick: () -> Unit, modifier: Modifier = Modifier) {
    val colors = AppTheme.colors
    val interactionSource = remember { MutableInteractionSource() }
    Row(
        modifier
            .pressScale(interactionSource)
            .shadow(6.dp, CardShape)
            .background(colors.sign)
            .clickable(interactionSource, ripple(), role = Role.Button, onClick = onClick)
            .heightIn(min = 52.dp)
            .padding(start = 16.dp, end = 20.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(painterResource(R.drawable.ic_add), null, Modifier.size(22.dp), colors.onSign)
        Text(
            stringResource(R.string.activity_add),
            Modifier.padding(top = 2.dp),
            colors.onSign,
            style = AppType.titleCard
        )
    }
}
