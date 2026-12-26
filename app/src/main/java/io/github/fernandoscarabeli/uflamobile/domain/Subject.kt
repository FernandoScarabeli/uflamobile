@file:UseSerializers(LocalDateSerializer::class)

package io.github.fernandoscarabeli.uflamobile.domain

import java.time.LocalDate
import kotlinx.serialization.Serializable
import kotlinx.serialization.UseSerializers

/** Uma matéria do período atual. */
@Serializable
data class Subject(
    /** Matrícula na turma. Muda se o aluno repetir a matéria. */
    val enrollmentId: String,
    val code: String,
    val name: String,
    val classGroup: String,
    /** Da matriz curricular. Nulo se a matéria não estiver nela. */
    val credits: Int? = null,
    /** Só aparece quando o semestre fecha, já arredondada. */
    val officialGrade: Double? = null,
    val assessments: List<Assessment> = emptyList(),
    val syllabus: Syllabus? = null
)

/** Uma avaliação da tabela de notas do SIG. */
@Serializable
data class Assessment(
    val name: String,
    val weightPercent: Double,
    /** De 0 a 100. Nula enquanto o professor não lança. */
    val grade: Double? = null,
    /** Faltas lançadas junto com esta avaliação, em horas-aula. */
    val absentClassHours: Int = 0,
    /** Data digitada pelo professor no SIG. Nem sempre bate com o plano de ensino. */
    val sigDate: LocalDate? = null,
    /** Dia em que o professor lançou a nota no SIG. */
    val gradeReleasedOn: LocalDate? = null
)

private const val DAYS_AS_NEW = 3L

/** Se a novidade é de hoje ou dos últimos dias, pra etiqueta "Novo". */
fun LocalDate?.isNewOn(today: LocalDate): Boolean = this != null && this > today.minusDays(DAYS_AS_NEW)

fun Subject.hasNewGrade(today: LocalDate): Boolean = assessments.any {
    it.grade != null &&
        it.gradeReleasedOn.isNewOn(today)
}
