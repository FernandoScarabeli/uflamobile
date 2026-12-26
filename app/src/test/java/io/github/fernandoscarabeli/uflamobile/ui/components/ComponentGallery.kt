package io.github.fernandoscarabeli.uflamobile.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import io.github.fernandoscarabeli.uflamobile.R
import io.github.fernandoscarabeli.uflamobile.domain.AbsenceCount
import io.github.fernandoscarabeli.uflamobile.domain.GradeStanding
import io.github.fernandoscarabeli.uflamobile.ui.theme.AppTheme
import java.time.LocalDate

private val Monday = LocalDate.of(2030, 3, 4)

@Composable
private fun Page(content: @Composable () -> Unit) {
    Column(
        Modifier.fillMaxWidth().background(AppTheme.colors.background).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) { content() }
}

/** Notas, avaliações e faltas, com dados inventados. */
@Composable
fun GradesGallery() = Page {
    RefreshStatus(RefreshState.Updated("15:20"), {})
    SectionHeader("Em aberto", count = 2)
    ListCard(
        listOf(
            Triple("ABC101", "Cálculo Numérico", GradeStanding.InProgress(32.75, 76.5, 67.75, emptyList())),
            Triple("ABC102", "Introdução à Programação Orientada a Objetos", GradeStanding.OutOfReach(12.0, 52.0)),
            Triple("ABC103", "Física Geral", GradeStanding.Passed(95.0)),
            Triple("ABC104", "Estatística", GradeStanding.BelowPassing(41.0)),
            Triple("ABC105", "Química", GradeStanding.NotGraded)
        )
    ) { (code, name, standing) -> SubjectRow(code, name, standing, {}, isNew = standing is GradeStanding.OutOfReach) }
    ListCard(listOf(10.0, 85.5, null)) { grade ->
        AssessmentRow(
            label = if (grade == null) "A3" else "A1",
            name = "Avaliação",
            detail = "vale 30 pts · 05/03",
            grade = grade,
            note = if (grade == null) "tirar 76,5" else "+3 pts"
        )
    }
    ListCard(listOf(Unit)) { SkeletonRow() }
    listOf(AbsenceCount(0, 0, 8), AbsenceCount(2, 1, 8), AbsenceCount(6, 2, 8), AbsenceCount(1, 0, null)).forEach {
        AbsenceHeader(it)
        AbsenceMeter(it)
    }
}

/** Aulas, atividades e materiais. */
@Composable
fun AgendaGallery() = Page {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        repeat(7) { day ->
            val classes = when (day) {
                0, 2 -> DayClasses.IN_PERSON
                1, 3 -> DayClasses.ONLINE_ONLY
                else -> DayClasses.NONE
            }
            WeekDay(Monday.plusDays(day.toLong()), classes, isSelected = day == 0, onClick = {}, Modifier.weight(1f))
        }
    }
    ClassCard("Cálculo Numérico", "PV1-01", "Pavilhão 1 · Sala 01", ClassMoment.Now(0.65f, 35))
    ClassCard("Física Geral", "PV1-02", "Pavilhão 1 · Sala 02", ClassMoment.Soon(15))
    ClassCard("Estatística", "PV1-03", "Pavilhão 1 · Sala 03", ClassMoment.Later)
    ClassCard("Química", "PV1-04", "Pavilhão 1 · Sala 04", ClassMoment.Past)
    ClassCard("Ética", null, null, ClassMoment.Later)
    ListCard(ActivityLook.entries.toList()) { look ->
        val status = when (look) {
            ActivityLook.EXAM_NEAR -> "Hoje"
            ActivityLook.DELIVERY_NEAR -> "Amanhã 23:59"
            ActivityLook.LATE -> "Atrasada"
            ActivityLook.DONE -> null
            else -> "Seg 04/03"
        }
        val tag = if (look == ActivityLook.DELIVERY_NEAR) "Novo" else null
        ActivityRow("Trabalho 2", "Cálculo Numérico", look, Monday, status, {}, value = "25 pts", tag = tag)
    }
    ListCard(listOf(Unit)) {
        ActivityRow("Trabalho", "Física Geral", ActivityLook.DELIVERY, null, "Pôr data", {}, value = "25 pts")
    }
    ListCard(listOf("PDF" to true, "LINK" to false)) { (format, isNew) ->
        MaterialRow(format, "Lista de exercícios", "Cálculo Numérico", {}, isNew = isNew)
    }
}

/** Botões, campos, seletor, avisos e barra de navegação. */
@Composable
fun ControlsGallery() = Page {
    val wide = Modifier.fillMaxWidth()
    AppButton("Entrar", {}, wide)
    AppButton("Entrando…", {}, wide, isLoading = true)
    AppButton("Entrar", {}, wide, isEnabled = false)
    AppButton("Marcar falta", {}, wide, ButtonLook.OUTLINE, icon = R.drawable.ic_check)
    AppButton("Abrir o SIG", {}, wide, ButtonLook.TEXT)
    AppButton("Apagar", {}, wide, ButtonLook.DANGER)
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        itemVerticalAlignment = Alignment.CenterVertically
    ) {
        RoundIconButton(R.drawable.ic_refresh, "Atualizar", {})
        Plate("ABC101")
        NeutralPlate("A1")
        Tag("Novo")
        Tag("sem nota", tone = TagTone.WARNING)
    }
    AppTextField(TextFieldState(), "Usuário", R.drawable.ic_grades, placeholder = "nome.sobrenome")
    AppTextField(TextFieldState("ana.exemplo"), "Usuário", R.drawable.ic_grades)
    AppTextField(
        state = TextFieldState("exemplo"),
        label = "Senha",
        icon = R.drawable.ic_grades,
        errorMessage = "Usuário ou senha incorretos",
        visibility = TextVisibility.SECRET_HIDDEN
    )
    AppTextField(TextFieldState("ana.exemplo"), "Usuário", R.drawable.ic_grades, isEnabled = false)
    SegmentedSelector(listOf("Todas", "Em aberto", "Passou", "Sem nota"), 0, {})
    SegmentedSelector(listOf("Provas e entregas", "Materiais"), 1, {})
    RefreshStatus(RefreshState.Updating, {})
    RefreshStatus(RefreshState.Failed("Sem conexão com o SIG"), {})
    Notice("Falta marcada", "Desfazer", {}, NoticeKind.DONE)
    Notice("Sem conexão com o SIG", "Tentar de novo", {}, NoticeKind.PROBLEM)
    AppNavigationBar(AppTab.GRADES, {})
}
