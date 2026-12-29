package io.github.fernandoscarabeli.uflamobile.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import io.github.fernandoscarabeli.uflamobile.R
import io.github.fernandoscarabeli.uflamobile.domain.DueDate
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.time.temporal.ChronoUnit
import java.util.Locale
import kotlin.math.ceil

/** O app só existe em português, qualquer que seja o idioma do celular. */
val PtBr: Locale = Locale.forLanguageTag("pt-BR")

// O double guarda 59,5 como 59,49999…, então o ruído sai antes de arredondar de verdade.
private const val NOISE_SCALE = 6

private fun Double.toDecimal(scale: Int, mode: RoundingMode) =
    BigDecimal.valueOf(this).setScale(NOISE_SCALE, RoundingMode.HALF_UP).setScale(scale, mode)

/** Pontos nas listas: "33". Arredonda como a UFLA, então 59,5 aparece como 60. */
fun Double.asRoundedPoints(): String = toDecimal(0, RoundingMode.HALF_UP).toPlainString()

/** Nota completa: "32,75", "10". */
fun Double.asGrade(): String = toDecimal(2, RoundingMode.HALF_UP).asText()

/** Quanto tirar: "76,5". Sempre pra cima, pra nunca prometer com nota de menos. */
fun Double.asNeededGrade(): String = toDecimal(1, RoundingMode.CEILING).asText()

private fun BigDecimal.asText() = if (signum() == 0) "0" else stripTrailingZeros().toPlainString().replace('.', ',')

/** "seg", "ter", "sáb". */
fun LocalDate.shortWeekday(): String = dayOfWeek.getDisplayName(TextStyle.SHORT, PtBr).removeSuffix(".").lowercase(PtBr)

/** "segunda", "sábado". */
fun LocalDate.longWeekday(): String =
    dayOfWeek.getDisplayName(TextStyle.FULL, PtBr).removeSuffix("-feira").lowercase(PtBr)

/** A semana que começa neste dia: "7 – 13 dez" ou "30 nov – 6 dez". */
fun LocalDate.asWeekRange(): String {
    val last = plusDays(6)
    val start = if (month == last.month) "$dayOfMonth" else "$dayOfMonth ${shortMonth()}"
    return "$start – ${last.dayOfMonth} ${last.shortMonth()}"
}

private fun LocalDate.shortMonth() = month.getDisplayName(TextStyle.SHORT, PtBr).removeSuffix(".").lowercase(PtBr)

/** "15:20", ou "04/12 15:20" se não for de [today]. */
fun LocalDateTime.asUpdateTime(today: LocalDate): String =
    if (toLocalDate() == today) toLocalTime().asHour() else "${toLocalDate().asDayMonth()} ${toLocalTime().asHour()}"

fun LocalTime.asHour(): String = HOUR.format(this)

fun LocalDate.asDayMonth(): String = DAY_MONTH.format(this)

fun String.capitalized(): String = replaceFirstChar { it.titlecase(PtBr) }

fun String.uncapitalized(): String = replaceFirstChar { it.lowercase(PtBr) }

/** "Iscas bovinas e frango acebolado". */
fun List<String>.asDishes(): String {
    val dishes = mapIndexed { index, dish -> if (index == 0) dish else dish.uncapitalized() }
    return if (size < 2) dishes.joinToString() else "${dishes.dropLast(1).joinToString()} e ${dishes.last()}"
}

private val NAME_PARTICLES = setOf("da", "das", "de", "do", "dos", "e")

/** O SIG grita: "ANA DE EXEMPLO" vira "Ana de Exemplo". */
fun String.asPersonName(): String = lowercase(PtBr).split(' ').filter(String::isNotEmpty)
    .joinToString(" ") { if (it in NAME_PARTICLES) it else it.capitalized() }

/** "1.768 h". */
fun Int.asHours(): String = String.format(PtBr, "%,d h", this)

/** "78,0", sempre com uma casa. */
fun Double.asCra(): String = toDecimal(1, RoundingMode.HALF_UP).toPlainString().replace('.', ',')

private val HOUR = DateTimeFormatter.ofPattern("HH:mm", PtBr)
private val DAY_MONTH = DateTimeFormatter.ofPattern("dd/MM", PtBr)

/** "Hoje", "Amanhã" ou "Seg 05/03". */
@Composable
fun LocalDate.asDueDay(today: LocalDate): String = when (this) {
    today -> stringResource(R.string.today)
    today.plusDays(1) -> stringResource(R.string.tomorrow)
    else -> "${shortWeekday().capitalized()} ${asDayMonth()}"
}

/** "Hoje", "Amanhã" ou "Seg". Aula se repete toda semana, então não precisa da data. */
@Composable
fun LocalDate.asClassDay(today: LocalDate): String = when (this) {
    today -> stringResource(R.string.today)
    today.plusDays(1) -> stringResource(R.string.tomorrow)
    else -> shortWeekday().capitalized()
}

fun Instant.toLocal(): LocalDateTime = atZone(ZoneId.systemDefault()).toLocalDateTime()

fun LocalDateTime.minutesUntil(end: LocalDateTime) =
    Duration.between(truncatedTo(ChronoUnit.MINUTES), end).toMinutes().toInt()

/** "Hoje 23:59", "Amanhã" ou "Seg 05/03 18:00". */
@Composable
fun DueDate.asText(today: LocalDate): String = listOfNotNull(date.asDueDay(today), time?.asHour()).joinToString(" ")

/** "Outubro", ou "Outubro de 2029" se não for do ano de [today]. */
fun YearMonth.asTitle(today: LocalDate): String {
    val name = month.getDisplayName(TextStyle.FULL_STANDALONE, PtBr).capitalized()
    return if (year == today.year) name else "$name de $year"
}

private const val BYTES_IN_KB = 1024.0

/** "1,2 MB" ou "340 KB". */
fun Long.asFileSize(): String {
    val kilobytes = this / BYTES_IN_KB
    return if (kilobytes < BYTES_IN_KB) {
        "${ceil(kilobytes).toInt()} KB"
    } else {
        "${(kilobytes / BYTES_IN_KB).toDecimal(1, RoundingMode.HALF_UP).asText()} MB"
    }
}
