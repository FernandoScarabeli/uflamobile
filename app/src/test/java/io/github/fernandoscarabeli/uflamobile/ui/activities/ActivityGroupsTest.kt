package io.github.fernandoscarabeli.uflamobile.ui.activities

import io.github.fernandoscarabeli.uflamobile.domain.Activity
import io.github.fernandoscarabeli.uflamobile.domain.ActivityKind
import io.github.fernandoscarabeli.uflamobile.domain.DueDate
import io.github.fernandoscarabeli.uflamobile.domain.Submission
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.YearMonth
import org.junit.Assert.assertEquals
import org.junit.Test

class ActivityGroupsTest {
    /** Quarta-feira. */
    private val now = LocalDateTime.parse("2030-03-06T15:20")

    private fun activity(
        title: String,
        date: String?,
        submission: Submission? = Submission.NOT_SENT,
        isGraded: Boolean = false
    ) = Activity(
        title,
        ActivityKind.DELIVERY,
        title,
        null,
        date?.let { DueDate(LocalDate.parse(it)) },
        submission = submission,
        isGraded = isGraded
    )

    @Test
    fun `separates what is pending by week, late first and undated last`() {
        val groups = listOf(
            activity("sem data", null),
            activity("atrasada", "2030-03-05"),
            activity("hoje", "2030-03-06"),
            activity("domingo", "2030-03-10"),
            activity("segunda", "2030-03-11"),
            activity("outro domingo", "2030-03-17"),
            activity("depois", "2030-03-18"),
            activity("enviada", "2030-03-07", Submission.SENT)
        ).pendingByPeriod(now)

        assertEquals(
            listOf(
                ActivityPeriod.LATE to listOf("atrasada"),
                ActivityPeriod.THIS_WEEK to listOf("hoje", "domingo"),
                ActivityPeriod.NEXT_WEEK to listOf("segunda", "outro domingo"),
                ActivityPeriod.LATER to listOf("depois"),
                ActivityPeriod.UNDATED to listOf("sem data")
            ),
            groups.toList().map { (period, items) -> period to items.map { it.title } }
        )
    }

    @Test
    fun `lists what is done by month, latest first`() {
        val months = listOf(
            activity("com nota", null, isGraded = true),
            activity("dezembro", "2029-12-01", Submission.SENT),
            activity("dia 1", "2030-03-01", Submission.SENT),
            activity("dia 5", "2030-03-05", submission = null),
            activity("falta fazer", "2030-03-07")
        ).doneByMonth(now)

        assertEquals(
            listOf(
                YearMonth.of(2030, 3) to listOf("dia 5", "dia 1"),
                YearMonth.of(2029, 12) to listOf("dezembro"),
                null to listOf("com nota")
            ),
            months.map { (month, items) -> month to items.map { it.title } }
        )
    }
}
