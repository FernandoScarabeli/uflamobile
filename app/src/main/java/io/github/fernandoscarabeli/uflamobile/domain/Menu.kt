@file:UseSerializers(LocalDateSerializer::class)

package io.github.fernandoscarabeli.uflamobile.domain

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.temporal.TemporalAdjusters
import kotlinx.serialization.Serializable
import kotlinx.serialization.UseSerializers

/** Refeição do RU, com a hora em que para de entrar gente. */
enum class MealKind(val endsAt: LocalTime) {
    LUNCH(LocalTime.of(13, 0)),
    DINNER(LocalTime.of(19, 0))
}

/** Os pratos de uma refeição. */
@Serializable
data class Meal(
    val main: List<String> = emptyList(),
    val vegetarian: List<String> = emptyList(),
    val vegan: List<String> = emptyList(),
    val side: List<String> = emptyList(),
    val salad: List<String> = emptyList(),
    val base: List<String> = emptyList()
) {
    /** O que resume a refeição. Quase sempre é o prato principal. */
    val highlight: List<String>
        get() = listOf(main, vegetarian, vegan, side, salad, base).firstOrNull { it.isNotEmpty() }.orEmpty()
}

/** O cardápio de um dia. Sem refeição nenhuma, o RU ainda não lançou ou não abre. */
@Serializable
data class DayMenu(val date: LocalDate, val lunch: Meal? = null, val dinner: Meal? = null) {
    val meals: List<DatedMeal>
        get() = listOfNotNull(
            lunch?.let { DatedMeal(date, MealKind.LUNCH, it) },
            dinner?.let { DatedMeal(date, MealKind.DINNER, it) }
        )
}

data class DatedMeal(val date: LocalDate, val kind: MealKind, val meal: Meal)

/** As refeições que ainda dá pra comer, da mais próxima pra mais distante. */
fun List<DayMenu>.upcomingMeals(now: LocalDateTime): List<DatedMeal> = sortedBy { it.date }
    .flatMap { it.meals }
    .filter { now < it.date.atTime(it.kind.endsAt) }

/** As refeições de [new] que não estavam em [old]. Na primeira vez não há com o que comparar. */
fun releasedMeals(old: List<DayMenu>, new: List<DayMenu>, now: LocalDateTime): List<DatedMeal> {
    if (old.isEmpty()) return emptyList()
    val known = old.flatMap { it.meals }.map { it.date to it.kind }.toSet()
    return new.upcomingMeals(now).filter { (it.date to it.kind) !in known }
}

fun LocalDate.startOfWeek(): LocalDate = with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
