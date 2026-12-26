@file:UseSerializers(LocalTimeSerializer::class)

package io.github.fernandoscarabeli.uflamobile.domain

import java.time.DayOfWeek
import java.time.LocalDateTime
import java.time.LocalTime
import kotlinx.serialization.Serializable
import kotlinx.serialization.UseSerializers

/** Uma aula da grade semanal. */
@Serializable
data class ClassSession(
    val subjectCode: String,
    val subjectName: String,
    val classGroup: String,
    val dayOfWeek: DayOfWeek,
    val start: LocalTime,
    val end: LocalTime,
    /** Como no SIG: "PV6-06". */
    val room: String,
    /** Por extenso: "Sala de Aula 06 do Pavilhão 6 - 1º Andar". */
    val roomDescription: String? = null
) {
    /** O SIG usa salas "ANP" pra atividade não presencial, que não tem hora marcada de verdade. */
    val isOnline: Boolean get() = room.startsWith("ANP")
}

data class UpcomingClass(val session: ClassSession, val startsAt: LocalDateTime, val isNow: Boolean)

/** A aula presencial que está acontecendo ou, se não houver, a próxima. */
fun List<ClassSession>.currentOrNext(now: LocalDateTime): UpcomingClass? = filterNot { it.isOnline }
    .map { session ->
        val daysAhead = Math.floorMod(session.dayOfWeek.value - now.dayOfWeek.value, DAYS_IN_WEEK)
        val day = now.toLocalDate().plusDays(daysAhead.toLong())
        val isOver = daysAhead == 0 && !now.toLocalTime().isBefore(session.end)
        val startsAt = (if (isOver) day.plusWeeks(1) else day).atTime(session.start)
        UpcomingClass(session, startsAt, isNow = !startsAt.isAfter(now))
    }
    .minByOrNull { it.startsAt }

private const val DAYS_IN_WEEK = 7
