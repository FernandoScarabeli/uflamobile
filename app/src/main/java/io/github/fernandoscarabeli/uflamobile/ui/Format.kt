package io.github.fernandoscarabeli.uflamobile.ui

import java.math.BigDecimal
import java.math.RoundingMode
import java.time.LocalDate
import java.time.format.TextStyle
import java.util.Locale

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
