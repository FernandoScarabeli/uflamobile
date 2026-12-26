package io.github.fernandoscarabeli.uflamobile.ui.activities

import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import io.github.fernandoscarabeli.uflamobile.R
import io.github.fernandoscarabeli.uflamobile.data.StudentData
import io.github.fernandoscarabeli.uflamobile.domain.Activity
import io.github.fernandoscarabeli.uflamobile.ui.asTitle
import io.github.fernandoscarabeli.uflamobile.ui.components.ActivityLook
import io.github.fernandoscarabeli.uflamobile.ui.components.ActivityRow
import io.github.fernandoscarabeli.uflamobile.ui.components.BackButton
import io.github.fernandoscarabeli.uflamobile.ui.components.EmptyCard
import io.github.fernandoscarabeli.uflamobile.ui.components.ListCard
import io.github.fernandoscarabeli.uflamobile.ui.components.ScreenColumn
import io.github.fernandoscarabeli.uflamobile.ui.components.SectionTitle
import io.github.fernandoscarabeli.uflamobile.ui.theme.AppTheme
import io.github.fernandoscarabeli.uflamobile.ui.theme.AppType
import java.time.LocalDateTime

@Composable
private fun ArchiveScreen(title: String, onBack: () -> Unit, content: @Composable ColumnScope.() -> Unit) =
    ScreenColumn {
        BackButton(onBack)
        Text(
            title,
            Modifier.padding(top = 20.dp).semantics { heading() },
            AppTheme.colors.text,
            style = AppType.titleLarge
        )
        content()
    }

/** Provas que passaram e entregas enviadas, por mês. */
@Composable
fun DoneActivitiesScreen(student: StudentData, now: LocalDateTime, onBack: () -> Unit, onOpen: (Activity) -> Unit) =
    ArchiveScreen(stringResource(R.string.activities_done), onBack) {
        val active = student.activities.active
        val months = remember(active, now) { active.doneByMonth(now) }
        if (months.isEmpty()) {
            EmptyCard(stringResource(R.string.activities_none_done), Modifier.padding(top = 20.dp))
        }
        months.forEach { (month, activities) ->
            SectionTitle(month?.asTitle(now.toLocalDate()) ?: stringResource(R.string.activities_undated))
            ListCard(activities) { ActivityItem(it, student.subjectNameOf(it), now, onClick = { onOpen(it) }) }
        }
    }

/** O que o aluno apagou. Tocar traz de volta. */
@Composable
fun DeletedActivitiesScreen(student: StudentData, onBack: () -> Unit, onRestore: (Activity) -> Unit) =
    ArchiveScreen(stringResource(R.string.activities_deleted), onBack) {
        val deleted = student.activities.deleted
        if (deleted.isEmpty()) {
            EmptyCard(stringResource(R.string.activities_none_deleted), Modifier.padding(top = 20.dp))
            return@ArchiveScreen
        }
        ListCard(deleted, Modifier.padding(top = 20.dp)) {
            ActivityRow(
                title = it.title,
                subject = student.subjectNameOf(it),
                look = ActivityLook.DONE,
                date = it.due?.date,
                status = stringResource(R.string.activity_restore),
                onClick = { onRestore(it) },
                isAction = true
            )
        }
    }
