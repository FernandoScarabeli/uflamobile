package io.github.fernandoscarabeli.uflamobile.widget

import android.app.AlarmManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.util.SizeF
import android.widget.RemoteViews
import io.github.fernandoscarabeli.uflamobile.UflaMobileApp
import io.github.fernandoscarabeli.uflamobile.domain.currentOrNext
import io.github.fernandoscarabeli.uflamobile.domain.nextChangeAfter
import java.time.LocalDateTime
import java.time.ZoneId
import kotlin.time.Duration.Companion.minutes
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/** Widget da tela inicial com a aula de agora ou a próxima. Lê só o que já está salvo no celular. */
class ClassWidget : AppWidgetProvider() {
    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            AppWidgetManager.ACTION_APPWIDGET_UPDATE,
            AppWidgetManager.ACTION_APPWIDGET_OPTIONS_CHANGED,
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED -> updateAll(context)

            else -> super.onReceive(context, intent)
        }
    }

    /** Tiraram o último widget da tela. */
    override fun onDisabled(context: Context) = context.getSystemService(AlarmManager::class.java)
        .cancel(updateIntent(context))

    private fun updateAll(context: Context) {
        val manager = AppWidgetManager.getInstance(context)
        val ids = manager.getAppWidgetIds(ComponentName(context, ClassWidget::class.java))
        if (ids.isEmpty()) return
        val pending = goAsync()
        CoroutineScope(Dispatchers.Default).launch {
            try {
                val student = (context.applicationContext as UflaMobileApp).repository.student.first()
                val now = LocalDateTime.now()
                val next = student?.classes?.currentOrNext(now)
                val content = widgetContent(context, isSignedIn = student != null, next, now.toLocalDate())
                for (id in ids) {
                    manager.updateAppWidget(id, content.views(context, manager.getAppWidgetOptions(id)))
                }
                next.nextChangeAfter(now)?.let { scheduleUpdate(context, it) }
            } finally {
                pending.finish()
            }
        }
    }

    companion object {
        /** O menor atraso que o Android aceita sem a permissão de alarme exato. */
        private val WINDOW = 10.minutes

        fun requestUpdate(context: Context) = context.sendBroadcast(intent(context))

        private fun intent(context: Context) =
            Intent(context, ClassWidget::class.java).setAction(AppWidgetManager.ACTION_APPWIDGET_UPDATE)

        private fun updateIntent(context: Context) = PendingIntent.getBroadcast(
            context,
            0,
            intent(context),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        /** Não acorda o celular: com a tela apagada, ninguém está vendo o widget. */
        internal fun scheduleUpdate(context: Context, time: LocalDateTime) =
            context.getSystemService(AlarmManager::class.java).setWindow(
                AlarmManager.RTC,
                time.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli(),
                WINDOW.inWholeMilliseconds,
                updateIntent(context)
            )
    }
}

/** Do Android 12 em diante, o próprio celular troca de tamanho. Antes, o app escolhe pelo espaço que tem. */
private fun WidgetContent.views(context: Context, options: Bundle): RemoteViews =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        RemoteViews(
            WidgetSize.entries.associate {
                SizeF(it.minWidth.toFloat(), it.minHeight.toFloat()) to
                    views(context, it)
            }
        )
    } else {
        // Com o celular em pé, valem a menor largura e a maior altura.
        val width = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH)
        val height = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT)
        views(context, WidgetSize.fitting(width, height))
    }
