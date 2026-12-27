package io.github.fernandoscarabeli.uflamobile.notifications

import android.Manifest
import android.app.Application
import android.app.Notification
import android.app.NotificationManager
import android.app.job.JobScheduler
import io.github.fernandoscarabeli.uflamobile.data.StudentData
import io.github.fernandoscarabeli.uflamobile.domain.ActivityKind
import io.github.fernandoscarabeli.uflamobile.domain.News
import io.github.fernandoscarabeli.uflamobile.ui.SampleStudent
import java.time.Clock
import java.time.Duration
import java.time.LocalDateTime
import java.time.ZoneId
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf

@RunWith(RobolectricTestRunner::class)
class NotificationsTest {
    private val context: Application = RuntimeEnvironment.getApplication()
    private val manager = context.getSystemService(NotificationManager::class.java)
    private val settings = NotificationSettings(context)
    private val subject = SampleStudent.subjects.first()
    private val grade = News.Grade(subject, subject.assessments.first())
    private val delivery = SampleStudent.activities.active.first { it.kind == ActivityKind.DELIVERY }
    private var checks = 0

    @Before
    fun allow() = shadowOf(context).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)

    private fun notifierAt(time: String, news: List<News> = listOf(grade)): Notifier {
        val zone = ZoneId.systemDefault()
        val clock = Clock.fixed(LocalDateTime.parse(time).atZone(zone).toInstant(), zone)
        return Notifier(context, settings, flowOf(SampleStudent), flowOf(null), { news.also { checks++ } }, clock)
    }

    /** O aluno sai no meio da checagem. */
    private fun signedOutDuringCheck(expiredUsername: String?): Notifier {
        val student = MutableStateFlow<StudentData?>(SampleStudent)
        val zone = ZoneId.systemDefault()
        val clock = Clock.fixed(LocalDateTime.parse("2030-03-04T15:00").atZone(zone).toInstant(), zone)
        val check = suspend { emptyList<News>().also { student.value = null } }
        return Notifier(context, settings, student, flowOf(expiredUsername), check, clock)
    }

    @Test
    fun `a refused password asks to sign in, once`() = runTest {
        val notifier = signedOutDuringCheck(expiredUsername = SampleStudent.username)
        notifier.check()

        val notification = shown().single()
        assertEquals("Entre de novo", notification.text(Notification.EXTRA_TITLE))
        assertEquals("O SIG recusou a senha salva", notification.text(Notification.EXTRA_TEXT))

        manager.cancelAll()
        notifier.check()
        assertTrue(shown().isEmpty())
    }

    @Test
    fun `signing out by choice stays quiet`() = runTest {
        signedOutDuringCheck(expiredUsername = null).check()

        assertTrue(shown().isEmpty())
    }

    private fun shown() = shadowOf(manager).allNotifications

    private fun Notification.text(key: String) = extras.getCharSequence(key).toString()

    @Test
    fun `a grade shows its value, hides it on the lock screen and opens the subject`() = runTest {
        notifierAt("2030-03-04T15:00").check()

        val notification = shown().single()
        assertEquals("Saiu nota: Prova 1", notification.text(Notification.EXTRA_TITLE))
        assertEquals("70 em Cálculo Numérico", notification.text(Notification.EXTRA_TEXT))
        assertEquals(Notification.VISIBILITY_PRIVATE, notification.visibility)
        assertEquals("Saiu nota", notification.publicVersion.text(Notification.EXTRA_TITLE))
        assertNull(notification.publicVersion.extras.getCharSequence(Notification.EXTRA_TEXT))
        val intent = shadowOf(notification.contentIntent).savedIntent
        assertEquals(NotificationTarget.SubjectGrades(subject.enrollmentId), intent.notificationTarget())
    }

    @Test
    fun `several news become one notification`() {
        val news = listOf(grade, News.NewDelivery(delivery), News.ChangedDue(delivery, delivery.due!!))

        val content = newsContent(context, news, SampleStudent, LocalDateTime.parse("2030-03-04T15:00").toLocalDate())

        assertEquals("3 novidades", content.title)
        assertEquals("Entrega nova: ${delivery.title}", content.lines[1])
        assertEquals("Data mudou: ${delivery.title}", content.lines[2])
        assertNull(content.target)
    }

    @Test
    fun `sleeps at night and does not check when news are off`() = runTest {
        notifierAt("2030-03-04T23:10").check()
        notifierAt("2030-03-04T06:50").check()
        settings.choose(setOf(NotificationKind.REMINDERS))
        notifierAt("2030-03-04T15:00").check()

        assertEquals(0, checks)
        assertTrue(shown().isEmpty())
    }

    @Test
    fun `without the permission nothing is checked`() = runTest {
        shadowOf(manager).setNotificationsEnabled(false)

        notifierAt("2030-03-04T15:00").check()

        assertEquals(0, checks)
    }

    @Test
    fun `reminds once, from 18h on`() = runTest {
        notifierAt("2030-03-04T17:59").remind()
        assertTrue(shown().isEmpty())

        notifierAt("2030-03-04T18:00").remind()
        assertEquals("Amanhã: Trabalho 2", shown().single().text(Notification.EXTRA_TITLE))

        manager.cancelAll()
        notifierAt("2030-03-04T19:00").remind()
        assertTrue(shown().isEmpty())
    }

    @Test
    fun `schedules only what is on and keeps the count`() {
        val scheduler = context.getSystemService(JobScheduler::class.java)
        fun jobs() = scheduler.allPendingJobs.sortedBy { it.id }

        BackgroundJob.sync(context, NotificationKind.entries.toSet())
        val (check, reminder) = jobs()
        assertEquals(Duration.ofHours(1).toMillis(), check.intervalMillis)
        assertTrue(check.isRequireBatteryNotLow && check.isPersisted)
        assertTrue(reminder.isPersisted && !reminder.isPeriodic)

        BackgroundJob.sync(context, setOf(NotificationKind.NEWS))
        assertEquals(listOf(check), jobs())
        BackgroundJob.sync(context, emptySet())
        assertTrue(jobs().isEmpty())
    }

    @Test
    fun `the reminder waits for the next 18h`() {
        assertEquals(Duration.ofMinutes(30), delayToReminder(LocalDateTime.parse("2030-03-04T17:30")))
        assertEquals(Duration.ofHours(24), delayToReminder(LocalDateTime.parse("2030-03-04T18:00")))
    }
}
