package io.github.fernandoscarabeli.uflamobile.domain

import java.time.LocalDate
import java.time.LocalDateTime
import org.junit.Assert.assertEquals
import org.junit.Test

class NewsTest {
    private val now = LocalDateTime.parse("2030-03-04T15:00")
    private val today: LocalDate = now.toLocalDate()

    private fun subject(vararg grades: Double?, official: Double? = null) = Subject(
        "1",
        "ABC101",
        "Cálculo",
        "10A",
        officialGrade = official,
        assessments = grades.mapIndexed { index, grade -> Assessment("Prova ${index + 1}", 50.0, grade) }
    )

    private fun delivery(id: Long, day: Long, seen: LocalDate? = null, submission: Submission = Submission.NOT_SENT) =
        Delivery(id, "Lista $id", "ABC101", DueDate(today.plusDays(day)), null, submission, seen)

    private fun news(
        old: List<Subject> = emptyList(),
        new: List<Subject> = old,
        oldDeliveries: List<Delivery> = emptyList(),
        deliveries: List<Delivery> = oldDeliveries,
        saved: List<SavedActivity> = emptyList()
    ) = findNews(
        old,
        new,
        buildActivities(old, oldDeliveries, saved),
        buildActivities(new, deliveries, saved),
        now
    )

    @Test
    fun `tells only the grade that just came out`() {
        val new = subject(70.0, 85.0)

        assertEquals(listOf(News.Grade(new, new.assessments[1])), news(listOf(subject(70.0, null)), listOf(new)))
        assertEquals(emptyList<News>(), news(listOf(new)))
    }

    @Test
    fun `tells the final grade once`() {
        val closed = subject(70.0, official = 70.0)

        assertEquals(listOf(News.FinalGrade(closed)), news(listOf(subject(70.0)), listOf(closed)))
        assertEquals(emptyList<News>(), news(listOf(closed)))
    }

    @Test
    fun `a subject that just appeared is not news`() {
        assertEquals(emptyList<News>(), news(emptyList(), listOf(subject(70.0, official = 70.0))))
    }

    @Test
    fun `tells a new delivery unless it is already sent`() {
        val deliveries = listOf(
            delivery(1, 5),
            delivery(2, 5, seen = today),
            delivery(3, 5, seen = today, submission = Submission.SENT)
        )

        val found = news(oldDeliveries = deliveries.take(1), deliveries = deliveries)

        assertEquals(listOf("Lista 2"), found.map { (it as News.NewDelivery).activity.title })
    }

    @Test
    fun `tells a new due date, even when the student had picked another`() {
        val old = delivery(1, 5)
        val moved = delivery(1, 9)
        fun dues(found: List<News>) = found.map { (it as News.ChangedDue).due }

        assertEquals(listOf(moved.due), dues(news(oldDeliveries = listOf(old), deliveries = listOf(moved))))

        val picked = SavedActivity(
            "moodle:1",
            ActivityKind.DELIVERY,
            "Lista 1",
            "ABC101",
            DueDate(today.plusDays(3)),
            sourceDue = old.due
        )
        val edited = news(oldDeliveries = listOf(old), deliveries = listOf(moved), saved = listOf(picked))
        assertEquals(listOf(moved.due), dues(edited))
        // Enquanto ele não escolhe, não avisa de novo.
        assertEquals(emptyList<News>(), news(oldDeliveries = listOf(moved), saved = listOf(picked)))
    }

    @Test
    fun `a deleted delivery stays quiet`() {
        val deleted = SavedActivity("moodle:1", ActivityKind.DELIVERY, "Lista 1", "ABC101", null, isDeleted = true)

        assertEquals(
            emptyList<News>(),
            news(oldDeliveries = listOf(delivery(1, 5)), deliveries = listOf(delivery(1, 9)), saved = listOf(deleted))
        )
    }

    @Test
    fun `reminds only what is missing for tomorrow`() {
        val deliveries = listOf(
            delivery(1, 0),
            delivery(2, 1),
            delivery(3, 1, submission = Submission.SENT),
            delivery(4, 2)
        )

        val tomorrow = buildActivities(emptyList(), deliveries, emptyList()).dueTomorrow(now)

        assertEquals(listOf("Lista 2"), tomorrow.map { it.title })
    }
}
