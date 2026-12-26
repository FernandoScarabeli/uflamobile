package io.github.fernandoscarabeli.uflamobile.domain

import java.time.DayOfWeek
import java.time.LocalDateTime
import java.time.LocalTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ClassSessionTest {
    private fun session(code: String, day: DayOfWeek, start: String, end: String, room: String = "PV1-01") =
        ClassSession(code, code, "10A", day, LocalTime.parse(start), LocalTime.parse(end), room)

    private val sessions = listOf(
        session("SEG", DayOfWeek.MONDAY, "19:00", "20:40"),
        session("TER", DayOfWeek.TUESDAY, "19:00", "20:40"),
        session("ONL", DayOfWeek.SATURDAY, "07:00", "07:50", room = "ANP-001")
    )

    /** 04/03/2030 é segunda. */
    private fun at(day: Int, time: String) = LocalDateTime.parse("2030-03-0${day}T$time")

    @Test
    fun `finds the class happening now until it ends`() {
        val first = UpcomingClass(sessions[0], at(4, "19:00"), isNow = true)

        assertEquals(first, sessions.currentOrNext(at(4, "19:00")))
        assertEquals(first, sessions.currentOrNext(at(4, "20:39")))
        assertEquals(
            UpcomingClass(sessions[1], at(5, "19:00"), isNow = false),
            sessions.currentOrNext(at(4, "20:40"))
        )
    }

    @Test
    fun `skips online activities and wraps to the next week`() {
        val next = sessions.currentOrNext(at(6, "10:00"))!!

        assertEquals("SEG", next.session.subjectCode)
        assertEquals(LocalDateTime.parse("2030-03-11T19:00"), next.startsAt)
    }

    @Test
    fun `finds next week's class when the only one just ended`() {
        val next = sessions.take(1).currentOrNext(at(4, "21:00"))!!

        assertEquals(LocalDateTime.parse("2030-03-11T19:00"), next.startsAt)
    }

    @Test
    fun `place reads the two ways SIG writes a room`() {
        fun place(description: String?) = sessions[0].copy(roomDescription = description).place

        assertEquals("Pavilhão 6 · 1º andar · Sala 06", place("Sala de Aula 06 do Pavilhão 6 - 1º Andar"))
        assertEquals("Pavilhão 2 · 1º andar · Sala 107", place("Sala 107 de Aula do Pavilhão 2 - 1º Andar"))
        assertEquals("Laboratório de Física", place("Laboratório de Física"))
        assertNull(place(null))
    }

    @Test
    fun `is null without classes on campus`() {
        assertNull(emptyList<ClassSession>().currentOrNext(at(4, "10:00")))
        assertNull(sessions.takeLast(1).currentOrNext(at(4, "10:00")))
    }
}
