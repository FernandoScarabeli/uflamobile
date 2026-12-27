@file:UseSerializers(LocalTimeSerializer::class)

package io.github.fernandoscarabeli.uflamobile.domain

import java.time.DayOfWeek
import java.time.LocalDate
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

    /** "Pavilhão 6 · 1º andar · Sala 06". Descrição fora desse padrão aparece como veio. */
    val place: String?
        get() {
            val text = roomDescription ?: return null
            val pavilion = PAVILION.find(text)?.value ?: return text
            val number = ROOM_NUMBER.find(text)?.groupValues?.get(1) ?: return text
            val floor = FLOOR.find(text)?.groupValues?.get(1)?.let { "$it andar" }
            return listOfNotNull(pavilion, floor, "Sala $number").joinToString(" · ")
        }
}

data class UpcomingClass(val session: ClassSession, val startsAt: LocalDateTime, val isNow: Boolean) {
    val endsAt: LocalDateTime get() = startsAt.toLocalDate().atTime(session.end)
}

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

/**
 * Quando o que [currentOrNext] mostra deixa de valer: a aula começa, a aula acaba ou o dia vira, e "amanhã" passa a
 * ser "hoje".
 */
fun UpcomingClass?.nextChangeAfter(now: LocalDateTime): LocalDateTime? {
    if (this == null) return null
    val midnight = now.toLocalDate().plusDays(1).atStartOfDay()
    return minOf(if (isNow) endsAt else startsAt, midnight)
}

/** Os últimos [count] dias com aula até [today], do mais recente pro mais antigo, com a primeira aula de cada um. */
fun List<ClassSession>.lastClassDays(
    today: LocalDate,
    except: Set<LocalDate> = emptySet(),
    count: Int = 3
): List<Pair<LocalDate, ClassSession>> {
    if (isEmpty()) return emptyList()
    val firstOfDay = sortedBy { it.start }.distinctBy { it.dayOfWeek }.associateBy { it.dayOfWeek }
    return generateSequence(today) { it.minusDays(1) }
        .filter { it !in except }
        .mapNotNull { day -> firstOfDay[day.dayOfWeek]?.let { day to it } }
        .take(count)
        .toList()
}

private val PAVILION = Regex("Pavilhão \\w+")
private val ROOM_NUMBER = Regex("Sala (?:de Aula )?(\\w*\\d\\w*)")
private val FLOOR = Regex("(\\d+º) [Aa]ndar")

private const val DAYS_IN_WEEK = 7
