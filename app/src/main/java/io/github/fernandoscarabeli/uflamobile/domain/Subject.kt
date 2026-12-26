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
    val sigDate: LocalDate? = null
)
