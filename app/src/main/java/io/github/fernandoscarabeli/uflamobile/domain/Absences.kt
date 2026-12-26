package io.github.fernandoscarabeli.uflamobile.domain

import java.time.LocalDate

private const val ABSENT_DAYS_PER_CREDIT = 2

/** Um dia de aula de 1h40 são duas horas-aula, e o SIG lança as faltas em horas-aula. */
private const val CLASS_HOURS_PER_DAY = 2

/** Faltas de uma matéria, em dias. */
data class AbsenceCount(
    val fromSig: Int,
    val markedByStudent: Int,
    /** Nulo se o SIG não informou os créditos. */
    val limit: Int?
) {
    val total: Int get() = fromSig + markedByStudent
    val remaining: Int? get() = limit?.let { maxOf(0, it - total) }
}

fun Subject.absenceCount(markedDays: Set<LocalDate>): AbsenceCount {
    val classHours = assessments.sumOf { it.absentClassHours }
    return AbsenceCount(
        // Meia falta conta como inteira: melhor avisar cedo do que tarde.
        fromSig = (classHours + CLASS_HOURS_PER_DAY - 1) / CLASS_HOURS_PER_DAY,
        markedByStudent = markedDays.size,
        limit = credits?.let { it * ABSENT_DAYS_PER_CREDIT }
    )
}
