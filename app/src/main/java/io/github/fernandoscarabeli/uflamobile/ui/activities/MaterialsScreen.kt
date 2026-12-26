package io.github.fernandoscarabeli.uflamobile.ui.activities

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import io.github.fernandoscarabeli.uflamobile.R
import io.github.fernandoscarabeli.uflamobile.data.StudentData
import io.github.fernandoscarabeli.uflamobile.domain.Material
import io.github.fernandoscarabeli.uflamobile.domain.MaterialKind
import io.github.fernandoscarabeli.uflamobile.domain.isNewOn
import io.github.fernandoscarabeli.uflamobile.ui.UpdateState
import io.github.fernandoscarabeli.uflamobile.ui.asFileSize
import io.github.fernandoscarabeli.uflamobile.ui.components.BackButton
import io.github.fernandoscarabeli.uflamobile.ui.components.EmptyCard
import io.github.fernandoscarabeli.uflamobile.ui.components.ListCard
import io.github.fernandoscarabeli.uflamobile.ui.components.MaterialRow
import io.github.fernandoscarabeli.uflamobile.ui.components.NameWithTag
import io.github.fernandoscarabeli.uflamobile.ui.components.Plate
import io.github.fernandoscarabeli.uflamobile.ui.components.ScreenColumn
import io.github.fernandoscarabeli.uflamobile.ui.components.SectionTitle
import io.github.fernandoscarabeli.uflamobile.ui.components.SkeletonRow
import io.github.fernandoscarabeli.uflamobile.ui.theme.AppTheme
import io.github.fernandoscarabeli.uflamobile.ui.theme.AppType
import java.net.URI
import java.net.URISyntaxException
import java.time.LocalDate

private fun StudentData.subjectName(code: String) = subjects.find { it.code == code }?.name ?: code

/** O segmento "Materiais": o que chegou nos últimos dias e as matérias que têm material. */
@Composable
fun MaterialsOverview(
    student: StudentData,
    update: UpdateState,
    today: LocalDate,
    onSubject: (String) -> Unit,
    onOpenUrl: (String) -> Unit
) {
    if (student.materials.isEmpty()) {
        if (student.moodleUpdatedAt != null) {
            EmptyCard(stringResource(R.string.materials_none), Modifier.padding(top = 20.dp))
        } else if (update.moodleError == null) {
            ListCard(List(4) { it }, Modifier.padding(top = 20.dp)) { SkeletonRow() }
        }
        return
    }
    val new = student.materials.filter { it.firstSeenOn.isNewOn(today) }.sortedByDescending { it.firstSeenOn }
    if (new.isNotEmpty()) {
        SectionTitle(stringResource(R.string.materials_new))
        ListCard(new) {
            MaterialRow(it.format(), it.title, student.subjectName(it.subjectCode), { onOpenUrl(it.url) }, isNew = true)
        }
    }
    SectionTitle(stringResource(R.string.materials_subjects))
    val newCodes = new.mapTo(mutableSetOf()) { it.subjectCode }
    val codes = student.materials.map { it.subjectCode }.distinct().sortedBy { student.subjectName(it) }
    ListCard(codes) { code -> SubjectLink(code, student.subjectName(code), code in newCodes) { onSubject(code) } }
}

@Composable
private fun SubjectLink(code: String, name: String, hasNew: Boolean, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(role = Role.Button, onClick = onClick)
            .heightIn(min = 54.dp)
            .padding(start = 16.dp, top = 12.dp, end = 12.dp, bottom = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Plate(code)
        NameWithTag(name, hasNew, Modifier.weight(1f))
        Icon(painterResource(R.drawable.ic_forward), null, Modifier.size(18.dp), AppTheme.colors.tertiaryText)
    }
}

/** Os materiais de uma matéria, nas seções do Campus Virtual. */
@Composable
fun SubjectMaterialsScreen(
    student: StudentData,
    subjectCode: String,
    today: LocalDate,
    onBack: () -> Unit,
    onOpenUrl: (String) -> Unit
) {
    val materials = student.materials.filter { it.subjectCode == subjectCode }
    ScreenColumn {
        BackButton(onBack)
        Column(Modifier.padding(top = 20.dp), Arrangement.spacedBy(10.dp)) {
            Plate(subjectCode)
            Text(
                student.subjectName(subjectCode),
                Modifier.semantics { heading() },
                AppTheme.colors.text,
                style = AppType.titleLarge
            )
        }
        if (materials.isEmpty()) EmptyCard(stringResource(R.string.materials_none), Modifier.padding(top = 20.dp))
        materials.groupBy { it.section }.forEach { (section, items) ->
            SectionTitle(section.ifEmpty { stringResource(R.string.materials) })
            ListCard(items) {
                MaterialRow(
                    it.format(),
                    it.title,
                    it.detail(),
                    { onOpenUrl(it.url) },
                    isNew = it.firstSeenOn.isNewOn(today)
                )
            }
        }
    }
}

@Composable
private fun Material.format(): String = when (kind) {
    MaterialKind.FILE -> extension?.uppercase() ?: stringResource(R.string.material_file)
    MaterialKind.FOLDER -> stringResource(R.string.material_folder)
    MaterialKind.LINK -> stringResource(R.string.material_link)
    MaterialKind.PAGE -> stringResource(R.string.material_page)
}

/** O tamanho do arquivo ou o site do link. */
@Composable
private fun Material.detail(): String =
    sizeBytes?.asFileSize() ?: hostOf(url).takeIf { kind == MaterialKind.LINK } ?: stringResource(R.string.moodle)

private fun hostOf(url: String): String? = try {
    URI(url).host?.removePrefix("www.")
} catch (_: URISyntaxException) {
    null
}
