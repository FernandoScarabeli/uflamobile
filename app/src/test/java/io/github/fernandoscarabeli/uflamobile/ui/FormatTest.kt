package io.github.fernandoscarabeli.uflamobile.ui

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Test

class FormatTest {
    @Test
    fun `points round like UFLA does`() {
        assertEquals("33", 32.75.asRoundedPoints())
        assertEquals("60", 59.5.asRoundedPoints())
        assertEquals("60", (59.5 - 1e-9).asRoundedPoints())
        assertEquals("59", 59.49.asRoundedPoints())
    }

    @Test
    fun `grades keep only the decimals they need`() {
        assertEquals("32,75", 32.75.asGrade())
        assertEquals("10", 10.0.asGrade())
        assertEquals("100", 100.0.asGrade())
        assertEquals("0", 0.0.asGrade())
    }

    @Test
    fun `needed grade never rounds down`() {
        assertEquals("76,5", 76.4286.asNeededGrade())
        assertEquals("48", 48.0.asNeededGrade())
        assertEquals("48", (48 + 1e-9).asNeededGrade())
    }

    @Test
    fun `weekdays are short and in Portuguese`() {
        val monday = LocalDate.of(2030, 3, 4)

        assertEquals(
            listOf("seg", "ter", "qua", "qui", "sex", "sáb", "dom"),
            List(7) { monday.plusDays(it.toLong()).shortWeekday() }
        )
    }
}
