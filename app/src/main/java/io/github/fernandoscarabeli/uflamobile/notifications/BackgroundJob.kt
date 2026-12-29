package io.github.fernandoscarabeli.uflamobile.notifications

import android.app.job.JobInfo
import android.app.job.JobParameters
import android.app.job.JobScheduler
import android.app.job.JobService
import android.content.ComponentName
import android.content.Context
import io.github.fernandoscarabeli.uflamobile.UflaMobileApp
import io.github.fernandoscarabeli.uflamobile.widget.ClassWidget
import java.time.Duration
import java.time.LocalDateTime
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancelChildren
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

private const val CHECK_JOB = 1
private const val REMINDER_JOB = 2
private val CHECK_INTERVAL = Duration.ofHours(1)
private val REMINDER_DELAY = Duration.ofMinutes(30)

/**
 * O que o app faz fechado. O Android acorda, espera terminar e encerra: nada fica rodando entre uma vez e
 * outra.
 */
class BackgroundJob : JobService() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    override fun onStartJob(params: JobParameters): Boolean {
        val app = application as UflaMobileApp
        scope.launch {
            try {
                if (params.jobId == CHECK_JOB) app.notifier.check()
                app.notifier.remind()
                // O SIG recusou a senha, então o widget também precisa pedir pra entrar.
                if (app.repository.classes.first() == null) ClassWidget.requestUpdate(app)
            } finally {
                jobFinished(params, false)
                // Marcar de novo o mesmo número antes de terminar cancelaria este.
                if (params.jobId == REMINDER_JOB) scheduleReminder(app)
            }
        }
        return true
    }

    /** Sem repetir na hora: a próxima vez já está marcada. */
    override fun onStopJob(params: JobParameters): Boolean {
        scope.coroutineContext.cancelChildren()
        return false
    }

    companion object {
        /** Marca o que está em [enabled] e desmarca o resto. O que já estava marcado não recomeça a contar. */
        fun sync(context: Context, enabled: Set<NotificationKind>) {
            val scheduler = context.getSystemService(JobScheduler::class.java)
            val isChecking = NotificationKind.NEWS in enabled || NotificationKind.MENU in enabled
            sync(scheduler, CHECK_JOB, isChecking) { scheduler.schedule(checkJob(context)) }
            sync(scheduler, REMINDER_JOB, NotificationKind.REMINDERS in enabled) { scheduleReminder(context) }
        }

        private fun sync(scheduler: JobScheduler, id: Int, isEnabled: Boolean, schedule: () -> Unit) {
            val isScheduled = scheduler.getPendingJob(id) != null
            if (isEnabled && !isScheduled) schedule()
            if (!isEnabled && isScheduled) scheduler.cancel(id)
        }

        private fun checkJob(context: Context) = job(context, CHECK_JOB)
            .setPeriodic(CHECK_INTERVAL.toMillis())
            .setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY)
            .setRequiresBatteryNotLow(true)
            .build()

        private fun scheduleReminder(context: Context) {
            val delay = delayToReminder(LocalDateTime.now())
            context.getSystemService(JobScheduler::class.java).schedule(
                job(context, REMINDER_JOB)
                    .setMinimumLatency(delay.toMillis())
                    .setOverrideDeadline((delay + REMINDER_DELAY).toMillis())
                    .build()
            )
        }

        /** Continua marcado depois de reiniciar o celular. */
        private fun job(context: Context, id: Int) =
            JobInfo.Builder(id, ComponentName(context, BackgroundJob::class.java)).setPersisted(true)
    }
}

/** Até as 18h de hoje ou, se já passou, de amanhã. */
internal fun delayToReminder(now: LocalDateTime): Duration {
    val today = now.toLocalDate().atTime(REMINDER_HOUR, 0)
    return Duration.between(now, if (now < today) today else today.plusDays(1))
}
