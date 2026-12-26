package io.github.fernandoscarabeli.uflamobile.domain

import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ActivityTest {
    private fun date(month: Int, day: Int) = LocalDate.of(2030, month, day)

    private fun due(month: Int, day: Int) = DueDate(date(month, day))

    private fun subject(assessments: List<Assessment>, planned: List<SyllabusAssessment> = emptyList()) = Subject(
        enrollmentId = "77",
        code = "ABC123",
        name = "Matéria",
        classGroup = "10A",
        assessments = assessments,
        syllabus = Syllabus(planned, emptyList())
    )

    private fun exam(examDate: LocalDate?) = subject(
        listOf(Assessment("Prova 1", 50.0)),
        listOf(SyllabusAssessment("Prova 1", 50.0, examDate, emptyList()))
    )

    private val delivery = Delivery(
        id = 9,
        title = "Lista 1",
        subjectCode = "ABC123",
        due = DueDate(date(3, 10), LocalTime.of(23, 59)),
        url = "https://exemplo.test/9"
    )

    private val savedExam = SavedActivity(
        id = "sig:77:Prova 1",
        kind = ActivityKind.EXAM,
        title = "Prova de cálculo",
        subjectCode = "ABC123",
        due = due(3, 15),
        sourceDue = due(3, 12)
    )

    @Test
    fun `joins exams and deliveries by date, undated last`() {
        val subject = subject(
            listOf(Assessment("Prova 1", 40.0), Assessment("Trabalho", 30.0), Assessment("P2", 30.0)),
            listOf(
                SyllabusAssessment("PROVA 1", 40.0, date(3, 12), emptyList()),
                SyllabusAssessment("P2", 30.0, date(3, 1), emptyList())
            )
        )

        val active = buildActivities(listOf(subject), listOf(delivery), emptyList()).active

        assertEquals(listOf("P2", "Lista 1", "Prova 1", "Trabalho"), active.map { it.title })
        assertEquals(
            listOf(ActivityKind.EXAM, ActivityKind.DELIVERY, ActivityKind.EXAM, ActivityKind.DELIVERY),
            active.map { it.kind }
        )
        assertNull(active.last().due)
    }

    @Test
    fun `the SIG date is only a suggestion`() {
        val assessments = listOf(Assessment("Trabalho", 50.0, sigDate = date(4, 1)))
        val planned = SyllabusAssessment("Trabalho", 50.0, null, listOf(date(4, 3)))

        val undated = buildActivities(listOf(subject(assessments, listOf(planned))), emptyList(), emptyList())
        val dated = buildActivities(
            listOf(subject(assessments, listOf(planned.copy(date = date(4, 3), suggestedDates = emptyList())))),
            emptyList(),
            emptyList()
        )

        assertNull(undated.active.single().due)
        assertEquals(listOf(date(4, 1), date(4, 3)), undated.active.single().suggestedDates)
        assertEquals(due(4, 3), dated.active.single().due)
        assertEquals(emptyList<LocalDate>(), dated.active.single().suggestedDates)
    }

    @Test
    fun `uses the syllabus while SIG has no assessments`() {
        val subject = subject(emptyList(), listOf(SyllabusAssessment("Prova 1", 100.0, date(3, 12), emptyList())))

        assertEquals("sig:77:Prova 1", buildActivities(listOf(subject), emptyList(), emptyList()).active.single().id)
    }

    @Test
    fun `a graded assessment keeps the grade and the SIG date`() {
        val graded = subject(listOf(Assessment("Prova 1", 50.0, grade = 0.0, sigDate = date(3, 9))))

        val plain = buildActivities(listOf(graded), emptyList(), emptyList()).active.single()
        val edited = buildActivities(listOf(graded), emptyList(), listOf(savedExam)).active.single()

        assertEquals(due(3, 9), plain.due)
        assertEquals(0.0, plain.grade)
        assertEquals(true, plain.isGraded)
        assertEquals(due(3, 15), edited.due)
        assertEquals(0.0, edited.grade)
        assertNull("Depois da nota, a data nova não importa", edited.changedDue)
    }

    private fun stage(
        kind: ActivityKind,
        time: String,
        due: DueDate? = DueDate(date(3, 10), LocalTime.of(18, 0)),
        submission: Submission? = null,
        isGraded: Boolean = false
    ) = Activity("1", kind, "x", null, due, submission = submission, isGraded = isGraded)
        .stageAt(LocalDateTime.parse("2030-03-$time"))

    @Test
    fun `an exam is done when the date passes or the grade is out`() {
        val allDay = due(3, 10)

        assertEquals(ActivityStage.PENDING, stage(ActivityKind.EXAM, "10T18:00"))
        assertEquals(ActivityStage.DONE, stage(ActivityKind.EXAM, "10T18:01"))
        assertEquals(ActivityStage.PENDING, stage(ActivityKind.EXAM, "10T23:59", allDay))
        assertEquals(ActivityStage.DONE, stage(ActivityKind.EXAM, "11T00:00", allDay))
        assertEquals(ActivityStage.PENDING, stage(ActivityKind.EXAM, "11T00:00", due = null))
        assertEquals(ActivityStage.DONE, stage(ActivityKind.EXAM, "01T00:00", due = null, isGraded = true))
    }

    @Test
    fun `a delivery is late only when we know it was not sent`() {
        val before = "10T10:00"
        val after = "10T20:00"

        assertEquals(ActivityStage.DONE, stage(ActivityKind.DELIVERY, before, submission = Submission.SENT))
        assertEquals(ActivityStage.DONE, stage(ActivityKind.DELIVERY, before, submission = Submission.GRADED))
        assertEquals(ActivityStage.PENDING, stage(ActivityKind.DELIVERY, before, submission = Submission.NOT_SENT))
        assertEquals(ActivityStage.LATE, stage(ActivityKind.DELIVERY, after, submission = Submission.NOT_SENT))
        assertEquals(ActivityStage.DONE, stage(ActivityKind.DELIVERY, after))
    }

    @Test
    fun `nothing is late in a subject with a final grade`() {
        val open = subject(emptyList())
        val notSent = delivery.copy(submission = Submission.NOT_SENT)
        val later = LocalDateTime.parse("2030-04-01T10:00")

        fun activityIn(subject: Subject) =
            buildActivities(listOf(subject), listOf(notSent), emptyList()).active.single()

        assertEquals(ActivityStage.LATE, activityIn(open).stageAt(later))
        val closed = activityIn(open.copy(officialGrade = 70.0))
        assertEquals(ActivityStage.DONE, closed.stageAt(later))
        assertEquals(Submission.NOT_SENT, closed.submission)
    }

    @Test
    fun `a delivery the student handed in is done until unmarked`() {
        val later = LocalDateTime.parse("2030-04-01T10:00")
        fun build(submission: Submission?, handedIn: Set<String>, subject: Subject = subject(emptyList())) =
            buildActivities(listOf(subject), listOf(delivery.copy(submission = submission)), emptyList(), handedIn)
                .active.single()

        val late = build(Submission.NOT_SENT, emptySet())
        assertEquals(true, late.canHandInAt(later))

        val handedIn = build(Submission.NOT_SENT, setOf(late.id))
        assertEquals(ActivityStage.DONE, handedIn.stageAt(later))
        assertEquals(false, handedIn.canHandInAt(later))

        val closed = subject(emptyList()).copy(officialGrade = 70.0)
        val missed = build(Submission.NOT_SENT, emptySet(), closed)
        assertEquals(true to true, missed.isMissedAt(later) to missed.canHandInAt(later))
        assertEquals(false, build(Submission.NOT_SENT, setOf(late.id), closed).isMissedAt(later))

        assertEquals("O Campus Virtual confirmou", false, build(Submission.SENT, setOf(late.id)).isHandedIn)
    }

    @Test
    fun `joins the same work from SIG and Campus Virtual`() {
        val sig = subject(listOf(Assessment("LISTA 1", 20.0), Assessment("Trabalho", 30.0)))
        val sent = delivery.copy(submission = Submission.SENT)

        val joined = buildActivities(listOf(sig), listOf(sent), emptyList()).active.first()

        assertEquals("sig:77:LISTA 1", joined.id)
        assertEquals(20.0, joined.weightPercent)
        assertEquals(delivery.due to Submission.SENT, joined.due to joined.submission)
        assertEquals(delivery.url to ActivityOrigin.MOODLE, joined.url to joined.origin)
    }

    @Test
    fun `does not guess which one is the same work`() {
        val twice = subject(listOf(Assessment("Lista 1", 20.0), Assessment("Lista 1", 30.0)))
        val once = subject(listOf(Assessment("Lista 1", 20.0)))
        val otherSubject = delivery.copy(subjectCode = "XYZ999")

        assertEquals(3, buildActivities(listOf(twice), listOf(delivery), emptyList()).active.size)
        assertEquals(
            3,
            buildActivities(listOf(once), listOf(delivery, delivery.copy(id = 10)), emptyList()).active.size
        )
        assertEquals(2, buildActivities(listOf(once), listOf(otherSubject), emptyList()).active.size)
    }

    @Test
    fun `the SIG value wins over the one the student typed`() {
        val saved = savedExam.copy(weightPercent = 5.0)

        assertEquals(
            50.0,
            buildActivities(listOf(exam(null)), emptyList(), listOf(saved)).active.single().weightPercent
        )
        assertEquals(5.0, buildActivities(emptyList(), emptyList(), listOf(saved)).active.single().weightPercent)
    }

    @Test
    fun `keeps the student's edit and warns when the source date changes`() {
        val same = buildActivities(listOf(exam(date(3, 12))), emptyList(), listOf(savedExam)).active.single()
        val changed = buildActivities(listOf(exam(date(3, 19))), emptyList(), listOf(savedExam)).active.single()

        assertEquals("Prova de cálculo", same.title)
        assertEquals(due(3, 15), same.due)
        assertNull(same.changedDue)
        assertEquals(due(3, 15), changed.due)
        assertEquals(due(3, 19), changed.changedDue)
    }

    @Test
    fun `does not warn when the new date is the one the student chose`() {
        val activity = buildActivities(listOf(exam(date(3, 15))), emptyList(), listOf(savedExam)).active.single()

        assertNull(activity.changedDue)
    }

    @Test
    fun `keeps edits and own activities that are not in the sources`() {
        val own = savedExam.copy(id = "own:1", title = "Estudar", sourceDue = null)

        val active = buildActivities(emptyList(), emptyList(), listOf(savedExam, own)).active

        assertEquals(setOf("Prova de cálculo", "Estudar"), active.mapTo(mutableSetOf()) { it.title })
    }

    @Test
    fun `a deleted item stays deleted after an update`() {
        val deleted = savedExam.copy(isEdited = false, isDeleted = true)

        val list = buildActivities(listOf(exam(date(3, 19))), emptyList(), listOf(deleted))

        assertEquals(emptyList<Activity>(), list.active)
        assertEquals("Prova 1", list.deleted.single().title)
        assertEquals(due(3, 19), list.deleted.single().due)
    }

    @Test
    fun `gives different ids to assessments with the same name`() {
        val subject = subject(listOf(Assessment("Lista", 10.0), Assessment("Lista", 10.0)))

        assertEquals(
            setOf("sig:77:Lista", "sig:77:Lista#2"),
            buildActivities(listOf(subject), emptyList(), emptyList()).active.mapTo(mutableSetOf()) { it.id }
        )
    }

    @Test
    fun `finds the subject code inside a longer text`() {
        assertEquals("ABC123", findSubjectCode("2030/1 - ABC123 - Matéria (10A)"))
        assertEquals("ABC123", findSubjectCode("2030_1_ABC123_10A"))
        assertNull(findSubjectCode("Sala dos calouros"))
    }
}
