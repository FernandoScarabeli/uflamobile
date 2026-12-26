package io.github.fernandoscarabeli.uflamobile.domain

import java.time.LocalDate

/** O que interessa de um plano de ensino. */
data class Syllabus(
    val assessments: List<SyllabusAssessment>,
    /** Provas fora da soma da nota: adicional, de recuperação ou de segunda chamada. */
    val makeUpExams: List<MakeUpExam>
)

data class SyllabusAssessment(
    val name: String,
    val weightPercent: Double,
    /** Só existe quando o cronograma aponta um único dia, sem dúvida. */
    val date: LocalDate?,
    /** Dias prováveis, pro aluno escolher, quando [date] é nulo. */
    val suggestedDates: List<LocalDate>
)

data class MakeUpExam(val name: String, val date: LocalDate)
