package io.github.fernandoscarabeli.uflamobile.ui.activities

import io.github.fernandoscarabeli.uflamobile.domain.Activity
import io.github.fernandoscarabeli.uflamobile.domain.ActivityKind
import io.github.fernandoscarabeli.uflamobile.domain.ActivityList
import io.github.fernandoscarabeli.uflamobile.domain.ActivityOrigin
import io.github.fernandoscarabeli.uflamobile.domain.DueDate
import io.github.fernandoscarabeli.uflamobile.domain.Submission
import io.github.fernandoscarabeli.uflamobile.ui.SampleNow
import io.github.fernandoscarabeli.uflamobile.ui.SampleStudent
import java.time.LocalTime

private val Today = SampleNow.toLocalDate()

private val LateWork = Activity(
    "late",
    ActivityKind.DELIVERY,
    "Lista 3",
    "ABC103",
    DueDate(Today.minusDays(2), LocalTime.of(23, 59)),
    ActivityOrigin.MOODLE,
    submission = Submission.NOT_SENT,
    url = "https://exemplo.invalid/late"
)
private val Exam = LateWork.copy(
    id = "exam",
    kind = ActivityKind.EXAM,
    title = "Prova 3",
    subjectCode = "ABC101",
    due = DueDate(Today),
    origin = ActivityOrigin.SYLLABUS,
    weightPercent = 25.0,
    hasSigWeight = true,
    submission = null,
    url = null
)
private val Work = LateWork.copy(
    id = "work",
    title = "Trabalho Prático 2",
    subjectCode = "ABC102",
    due = DueDate(Today.plusDays(1), LocalTime.of(23, 59)),
    weightPercent = 35.0,
    hasSigWeight = true,
    firstSeenOn = Today
)
private val Undated = Exam.copy(
    id = "undated",
    kind = ActivityKind.DELIVERY,
    title = "Trabalho Prático",
    due = null,
    origin = ActivityOrigin.SIG,
    suggestedDates = listOf(Today.plusDays(10), Today.plusDays(15), Today.plusDays(17))
)

/** Um item de cada tipo que a tela mostra. */
val BusyStudent = SampleStudent.copy(
    activities = ActivityList(
        active = listOf(
            Exam.copy(
                id = "graded",
                title = "Prova 1",
                due = DueDate(Today.minusDays(40)),
                grade = 85.0,
                isGraded = true
            ),
            Exam.copy(id = "past", title = "Prova 2", due = DueDate(Today.minusDays(3))),
            LateWork,
            LateWork.copy(id = "handed-in", title = "Relatório", due = DueDate(Today.minusDays(37)), isHandedIn = true),
            LateWork.copy(id = "missed", title = "Lista 2", due = DueDate(Today.minusDays(35)), isGraded = true),
            Exam,
            Work,
            LateWork.copy(id = "own", title = "PROG3", due = DueDate(Today.plusDays(9), LocalTime.of(18, 0))),
            Exam.copy(id = "far", title = "Prova Adicional", due = DueDate(Today.plusDays(20)), weightPercent = null),
            Undated
        ),
        deleted = listOf(Exam.copy(id = "deleted", title = "Prova substitutiva", due = DueDate(Today.plusDays(25))))
    )
)

fun activity(id: String): Activity = BusyStudent.activities.active.single { it.id == id }
