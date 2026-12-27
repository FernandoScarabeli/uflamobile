package io.github.fernandoscarabeli.uflamobile.widget

import android.app.PendingIntent
import android.content.Context
import android.util.TypedValue
import android.view.View
import android.widget.RemoteViews
import androidx.annotation.LayoutRes
import io.github.fernandoscarabeli.uflamobile.R
import io.github.fernandoscarabeli.uflamobile.domain.UpcomingClass
import io.github.fernandoscarabeli.uflamobile.ui.asHour
import io.github.fernandoscarabeli.uflamobile.ui.capitalized
import io.github.fernandoscarabeli.uflamobile.ui.shortWeekday
import java.time.LocalDate

/** O que o widget mostra. Sem [room] e [time], é um aviso no lugar da aula. */
internal data class WidgetContent(
    val label: String,
    val title: String,
    val room: String? = null,
    val time: String? = null
)

internal fun widgetContent(context: Context, isSignedIn: Boolean, next: UpcomingClass?, today: LocalDate) = when {
    !isSignedIn -> WidgetContent(context.getString(R.string.app_name), context.getString(R.string.widget_signed_out))

    next == null -> WidgetContent(context.getString(R.string.app_name), context.getString(R.string.schedule_empty))

    else -> WidgetContent(
        label = context.getString(if (next.isNow) R.string.class_now else R.string.class_next),
        title = next.session.subjectName,
        room = next.session.room,
        time = if (next.isNow) {
            context.getString(R.string.class_until, next.session.end.asHour())
        } else {
            "${context.dayName(next.startsAt.toLocalDate(), today)} ${next.session.start.asHour()}"
        }
    )
}

private fun Context.dayName(day: LocalDate, today: LocalDate) = when (day) {
    today -> getString(R.string.today)
    today.plusDays(1) -> getString(R.string.tomorrow)
    else -> day.shortWeekday().capitalized()
}

/** Os tamanhos do widget, com o menor espaço em dp de cada um. */
internal enum class WidgetSize(
    val minWidth: Int,
    val minHeight: Int,
    @param:LayoutRes val layout: Int,
    /** Letra da sala, e da matéria nos altos. */
    val large: Float,
    /** Nos altos, a letra de quando o nome da matéria é comprido. Na faixa, o Android ajusta sozinho. */
    val small: Float = large
) {
    /** Dois quadradinhos por um: não cabe a hora do lado da sala, então ela vai pra linha de cima. */
    NARROW(110, 40, R.layout.widget_strip, 18f),
    STRIP(250, 40, R.layout.widget_strip, 22f),
    SMALL(110, 180, R.layout.widget_small, 22f, 17f),
    LARGE(320, 180, R.layout.widget_large, 28f, 20f);

    val isTall: Boolean get() = this == SMALL || this == LARGE

    companion object {
        /** A mesma escolha que o Android 12 faz sozinho: o maior que cabe. */
        fun fitting(width: Int, height: Int): WidgetSize =
            entries.filter { it.minWidth <= width && it.minHeight <= height }.maxByOrNull { it.minWidth * it.minHeight }
                ?: NARROW
    }
}

private const val MAX_FONT_SCALE = 1.15f

/** O que cabe em duas linhas da letra maior. */
private const val LONG_TITLE = 20

internal fun WidgetContent.views(context: Context, size: WidgetSize): RemoteViews {
    val views = RemoteViews(context.packageName, size.layout)
    // O widget não cresce com a letra do celular, então ela só aumenta até onde ainda cabe.
    val scale = context.resources.configuration.fontScale.coerceAtMost(MAX_FONT_SCALE)

    fun set(id: Int, text: String, dp: Float) {
        views.setTextViewText(id, text)
        views.setTextViewTextSize(id, TypedValue.COMPLEX_UNIT_DIP, dp * scale)
    }
    val isNarrow = size == WidgetSize.NARROW
    val textSize = if (title.length > LONG_TITLE) size.small else size.large
    set(R.id.widget_label, if (isNarrow && time != null) time else label, LABEL_SIZE)
    if (size.isTall) set(R.id.widget_title, title, textSize) else views.setTextViewText(R.id.widget_title, title)
    set(R.id.widget_room, room.orEmpty(), textSize)
    set(R.id.widget_time, time.orEmpty(), TIME_SIZE)
    views.setViewVisibility(R.id.widget_place, if (room == null) View.GONE else View.VISIBLE)
    views.setViewVisibility(R.id.widget_time, if (time == null || isNarrow) View.GONE else View.VISIBLE)
    openApp(context)?.let { views.setOnClickPendingIntent(android.R.id.background, it) }
    return views
}

private const val LABEL_SIZE = 13f
private const val TIME_SIZE = 16f

/** O mesmo que tocar no ícone: se o app já está aberto, volta pra ele. */
private fun openApp(context: Context): PendingIntent? =
    context.packageManager.getLaunchIntentForPackage(context.packageName)?.let {
        PendingIntent.getActivity(context, 0, it, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
    }
