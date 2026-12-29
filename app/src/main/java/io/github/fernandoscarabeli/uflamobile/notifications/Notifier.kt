package io.github.fernandoscarabeli.uflamobile.notifications

import android.app.Notification
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import io.github.fernandoscarabeli.uflamobile.MainActivity
import io.github.fernandoscarabeli.uflamobile.R
import io.github.fernandoscarabeli.uflamobile.data.StudentData
import io.github.fernandoscarabeli.uflamobile.domain.DatedMeal
import io.github.fernandoscarabeli.uflamobile.domain.MealKind
import io.github.fernandoscarabeli.uflamobile.domain.News
import io.github.fernandoscarabeli.uflamobile.domain.dueTomorrow
import java.time.Clock
import java.time.LocalDate
import java.time.LocalDateTime
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first

/** De madrugada o app não checa nem avisa. */
private val AWAKE_HOURS = 7..22

/** Hora do lembrete de amanhã. */
internal const val REMINDER_HOUR = 18
private const val REMINDER_ID = 1
private const val SIGN_IN_ID = 2

/** Um só: o jantar toma o lugar do almoço, que já passou. */
private const val MENU_ID = 3
private const val SUBJECT_EXTRA = "subject"
private const val ACTIVITIES_EXTRA = "activities"
private const val MENU_DATE_EXTRA = "menu_date"
private const val MENU_DINNER_EXTRA = "menu_dinner"

/** Decide se é hora de avisar e mostra o aviso. */
class Notifier(
    private val context: Context,
    private val settings: NotificationSettings,
    private val student: Flow<StudentData?>,
    /** Usuário que o SIG recusou, ou nulo. */
    private val expiredUsername: Flow<String?>,
    private val findNews: suspend () -> List<News>,
    private val findMenus: suspend () -> List<DatedMeal>,
    private val clock: Clock = Clock.systemDefaultZone()
) {
    private val manager = context.getSystemService(NotificationManager::class.java)

    /** Confere os sites e avisa o que mudou ou, se o SIG recusou a senha, que precisa entrar de novo. */
    suspend fun check() {
        val now = LocalDateTime.now(clock)
        if (now.hour !in AWAKE_HOURS) return
        // Quem já não estava dentro não é avisado de novo.
        if (student.first() == null) return
        if (settings.isOn(NotificationKind.MENU)) checkMenus(now.toLocalDate())
        if (settings.isOn(NotificationKind.NEWS)) checkNews(now.toLocalDate())
    }

    private suspend fun checkMenus(today: LocalDate) {
        val meals = findMenus()
        // O aluno pode ter saído enquanto baixava.
        if (meals.isEmpty() || student.first() == null) return
        show(MENU_ID, NotificationKind.MENU, menuContent(context, meals, today))
    }

    private suspend fun checkNews(today: LocalDate) {
        val news = findNews()
        val current = student.first()
        if (current == null) {
            if (expiredUsername.first() != null) show(SIGN_IN_ID, NotificationKind.NEWS, signInContent(context))
            return
        }
        if (news.isEmpty()) return
        // Um número por checagem, pra não apagar um aviso que o aluno ainda não viu.
        val id = clock.instant().epochSecond.toInt()
        show(id, NotificationKind.NEWS, newsContent(context, news, current, today))
    }

    /** Avisa o que é pra amanhã, uma vez por dia e só com o que já está salvo. */
    suspend fun remind() {
        val now = LocalDateTime.now(clock)
        val today = now.toLocalDate()
        val isTime = now.hour in REMINDER_HOUR..AWAKE_HOURS.last
        if (!isTime || settings.remindedOn == today || !settings.isOn(NotificationKind.REMINDERS)) return
        val current = student.first() ?: return
        settings.remindedOn = today
        val activities = current.activities.dueTomorrow(now)
        if (activities.isEmpty()) return
        show(REMINDER_ID, NotificationKind.REMINDERS, reminderContent(context, activities, current))
    }

    /** Quem saiu não deixa nota nem prova na tela. */
    fun clear() = manager.cancelAll()

    private fun show(id: Int, kind: NotificationKind, content: NotificationContent) =
        manager.notify(id, buildNotification(context, id, kind, content))
}

internal fun buildNotification(
    context: Context,
    id: Int,
    kind: NotificationKind,
    content: NotificationContent
): Notification {
    fun builder(title: String) = NotificationCompat.Builder(context, kind.channelId)
        .setSmallIcon(R.drawable.ic_notification)
        .setColor(context.getColor(R.color.sign_green))
        .setContentTitle(title)

    val style = if (content.lines.size > 1) {
        NotificationCompat.InboxStyle().also { content.lines.forEach(it::addLine) }
    } else {
        NotificationCompat.BigTextStyle()
    }
    return builder(content.title)
        .setContentText(content.lines.joinToString())
        .setStyle(style)
        .setAutoCancel(true)
        .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
        .setPublicVersion(builder(content.publicTitle).build())
        .setContentIntent(openIntent(context, id, content.target))
        .build()
}

private fun openIntent(context: Context, id: Int, target: NotificationTarget?): PendingIntent {
    val intent = Intent(context, MainActivity::class.java)
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
    when (target) {
        null -> Unit

        NotificationTarget.Activities -> intent.putExtra(ACTIVITIES_EXTRA, true)

        is NotificationTarget.SubjectGrades -> intent.putExtra(SUBJECT_EXTRA, target.enrollmentId)

        is NotificationTarget.Menu ->
            intent.putExtra(MENU_DATE_EXTRA, target.date.toString())
                .putExtra(MENU_DINNER_EXTRA, target.kind == MealKind.DINNER)
    }
    return PendingIntent.getActivity(
        context,
        id,
        intent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )
}

/** Nulo se o app não foi aberto por um aviso. Reabrir pelos recentes repete o intent, e aí não vale. */
internal fun Intent.notificationTarget(): NotificationTarget? = when {
    flags and Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY != 0 -> null

    getBooleanExtra(ACTIVITIES_EXTRA, false) -> NotificationTarget.Activities

    hasExtra(MENU_DATE_EXTRA) -> NotificationTarget.Menu(
        LocalDate.parse(getStringExtra(MENU_DATE_EXTRA)),
        if (getBooleanExtra(MENU_DINNER_EXTRA, false)) MealKind.DINNER else MealKind.LUNCH
    )

    else -> getStringExtra(SUBJECT_EXTRA)?.let(NotificationTarget::SubjectGrades)
}
