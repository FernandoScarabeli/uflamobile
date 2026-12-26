package io.github.fernandoscarabeli.uflamobile.domain

import java.time.LocalDate

private const val ABSENT_DAYS_PER_CREDIT = 2

/** Um dia de aula de 1h40 são duas horas-aula, e o SIG lança as faltas em horas-aula. */
private const val CLASS_HOURS_PER_DAY = 2

/** Faltas de uma matéria, em dias. */
data class AbsenceCount(
    val fromSig: Int,
    /** Marcadas pelo aluno que o SIG ainda não contou. */
    val notInSig: Int,
    /** Nulo se o SIG não informou os créditos. */
    val limit: Int?
) {
    val total: Int get() = fromSig + notInSig
    val remaining: Int? get() = limit?.let { maxOf(0, it - total) }
}

/**
 * Junta as faltas do SIG com as marcadas pelo aluno, sem contar a mesma duas vezes.
 *
 * O SIG não diz os dias, só o total lançado com cada avaliação. Até a data da última avaliação lançada,
 * vale o maior número entre os dois. As marcadas depois dela somam.
 */
fun Subject.absenceCount(markedDays: Set<LocalDate>): AbsenceCount {
    val classHours = assessments.sumOf { it.absentClassHours }
    // Meia falta conta como inteira: melhor avisar cedo do que tarde.
    val fromSig = (classHours + CLASS_HOURS_PER_DAY - 1) / CLASS_HOURS_PER_DAY
    val countedUntil = assessments.filter { it.grade != null }.mapNotNull { it.sigDate }.maxOrNull()
    val (alreadyCounted, later) = markedDays.partition { countedUntil != null && it <= countedUntil }
    return AbsenceCount(
        fromSig = fromSig,
        notInSig = maxOf(0, alreadyCounted.size - fromSig) + later.size,
        limit = credits?.let { it * ABSENT_DAYS_PER_CREDIT }
    )
}
