package io.github.fernandoscarabeli.uflamobile.widget

import android.app.PendingIntent
import android.content.Context
import android.os.Build
import android.util.TypedValue
import android.view.View
import android.widget.RemoteViews
import androidx.annotation.IdRes
import androidx.annotation.LayoutRes
import io.github.fernandoscarabeli.uflamobile.R
import io.github.fernandoscarabeli.uflamobile.domain.UpcomingClass
import io.github.fernandoscarabeli.uflamobile.ui.asHour
import io.github.fernandoscarabeli.uflamobile.ui.capitalized
import io.github.fernandoscarabeli.uflamobile.ui.shortWeekday
import java.time.LocalDate

/** O que o widget mostra. */
internal sealed interface WidgetContent {
    data class Lesson(
        val label: String,
        val name: String,
        val code: String,
        val group: String,
        val room: String,
        val place: String?,
        /** "Hoje 17:00" ou "Até 18:40". */
        val time: String,
        /** No largo, a hora e o dia ficam em linhas separadas. Sem [day], a aula é agora. */
        val hour: String,
        val day: String?
    ) : WidgetContent

    /** Férias, ou nenhuma aula com hora marcada. */
    data object NoClasses : WidgetContent

    data object SignedOut : WidgetContent
}

internal fun widgetContent(
    context: Context,
    isSignedIn: Boolean,
    next: UpcomingClass?,
    today: LocalDate
): WidgetContent {
    if (!isSignedIn) return WidgetContent.SignedOut
    val session = next?.session ?: return WidgetContent.NoClasses
    val until = context.getString(R.string.class_until, session.end.asHour())
    val day = context.dayName(next.startsAt.toLocalDate(), today)
    val start = session.start.asHour()
    return WidgetContent.Lesson(
        label = context.getString(if (next.isNow) R.string.class_now else R.string.class_next),
        name = session.subjectName,
        code = session.subjectCode,
        group = context.getString(R.string.subject_class_group, session.classGroup),
        room = session.room,
        place = session.place,
        time = if (next.isNow) until else "$day $start",
        hour = if (next.isNow) until else start,
        day = if (next.isNow) null else context.getString(R.string.class_day_until, day, session.end.asHour())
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
    /** Letra da sala, e da matéria no quadrado. */
    val large: Float,
    /** Letra de quando o nome da matéria é comprido. */
    val small: Float,
    /** Tamanho da praia de quando não tem aula. */
    val beachScale: Float
) {
    /** O [NARROW] em grades de linhas baixas, com menos margem. */
    MINI(110, 40, R.layout.widget_strip, 18f, 16f, beachScale = 0.52f),

    /** Dois quadradinhos por um: não cabe a hora do lado da sala, então ela vai pra linha de cima. */
    NARROW(110, 90, R.layout.widget_strip, 18f, 16f, beachScale = 0.42f),
    STRIP(300, 96, R.layout.widget_strip, 22f, 18f, beachScale = 0.52f),
    SMALL(110, 180, R.layout.widget_small, 22f, 17f, beachScale = 0.55f),
    LARGE(320, 180, R.layout.widget_large, 24f, 20f, beachScale = 0.98f);

    val isTall: Boolean get() = this == SMALL || this == LARGE
    val isCompact: Boolean get() = this == MINI || this == NARROW

    companion object {
        /** A mesma escolha que o Android 12 faz sozinho: o maior que cabe. */
        fun fitting(width: Int, height: Int): WidgetSize =
            entries.filter { it.minWidth <= width && it.minHeight <= height }.maxByOrNull { it.minWidth * it.minHeight }
                ?: MINI
    }
}

private const val MAX_FONT_SCALE = 1.15f

/** O que cabe em duas linhas da letra maior do quadrado. */
private const val LONG_NAME = 20

/** No largo, o que cabe em uma linha de [HUGE_SIZE]. */
private const val SHORT_NAME = 16

internal fun WidgetContent.views(context: Context, size: WidgetSize): RemoteViews {
    val views = when (this) {
        is WidgetContent.Lesson -> lessonViews(context, size)
        WidgetContent.NoClasses -> noClassesViews(context, size)
        WidgetContent.SignedOut -> signedOutViews(context, size)
    }
    openApp(context)?.let { views.setOnClickPendingIntent(android.R.id.background, it) }
    return views
}

private fun WidgetContent.Lesson.lessonViews(context: Context, size: WidgetSize): RemoteViews {
    val views = RemoteViews(context.packageName, size.layout)
    val scale = context.widgetFontScale(size)
    val isLong = name.length > LONG_NAME
    val textSize = if (isLong && size.isTall) size.small else size.large
    // O Android reaproveita o que já está na tela, que pode ser o aviso de entrar no app.
    views.setViewVisibility(R.id.widget_place, View.VISIBLE)
    views.setText(R.id.widget_label, if (size.isCompact) time else label, LABEL_SIZE * scale)
    views.setText(R.id.widget_room, room, textSize * scale)
    when (size) {
        WidgetSize.LARGE -> {
            val nameSize = when {
                name.length <= SHORT_NAME -> HUGE_SIZE
                isLong -> size.small
                else -> size.large
            }
            views.setViewVisibility(R.id.widget_divider, View.VISIBLE)
            views.setText(R.id.widget_title, name, nameSize * scale)
            views.setText(R.id.widget_code, code, CODE_SIZE * scale)
            views.setText(R.id.widget_group, group, CODE_SIZE * scale)
            // Nome em duas linhas ocupa o lugar da linha de baixo, então o dia vai junto da hora.
            views.setText(R.id.widget_time, if (isLong) time else hour, textSize * scale)
            views.setText(R.id.widget_where, place.takeUnless { isLong }, LABEL_SIZE * scale)
            views.setText(R.id.widget_day, day.takeUnless { isLong }, LABEL_SIZE * scale)
        }

        WidgetSize.SMALL -> {
            views.setText(R.id.widget_title, name, textSize * scale)
            views.setText(R.id.widget_code, code.takeUnless { isLong || scale > 1f }, LABEL_SIZE * scale)
            views.setText(R.id.widget_time, time, TIME_SIZE * scale)
        }

        WidgetSize.STRIP, WidgetSize.NARROW, WidgetSize.MINI -> {
            // Letra fixa numa linha só: o que não cabe termina em reticências.
            val isSmall = isLong || size.isCompact || scale > 1f
            views.setStripTitle(context, size, name, if (isSmall) size.small else size.large, lines = 1)
            views.setText(R.id.widget_code, code.takeUnless { size.isCompact }, LABEL_SIZE * scale)
            views.setText(R.id.widget_time, time.takeUnless { size.isCompact }, TIME_SIZE * scale)
        }
    }
    return views
}

private fun RemoteViews.setStripTitle(context: Context, size: WidgetSize, text: String, dp: Float, lines: Int) {
    setText(R.id.widget_title, text, dp)
    setInt(R.id.widget_title, "setMaxLines", lines)
    val density = context.resources.displayMetrics.density
    val horizontal = (20 * density).toInt()
    val vertical = ((if (size == WidgetSize.MINI) 9 else 12) * density).toInt()
    setViewPadding(android.R.id.background, horizontal, vertical, horizontal, vertical)
}

private fun noClassesViews(context: Context, size: WidgetSize): RemoteViews {
    val views = RemoteViews(context.packageName, R.layout.widget_no_classes)
    val scale = context.widgetFontScale(size)
    // Nos estreitos, a frase só cabe inteira no tamanho normal.
    val supportSize = if (size.minWidth < WidgetSize.STRIP.minWidth) LABEL_SIZE else LABEL_SIZE * scale
    val titleSize = if (size.isCompact) size.large else TITLE_SIZE
    // Quando quebra, "à vista" fica junto na segunda linha.
    views.setText(R.id.widget_title, context.getString(R.string.no_classes).replace("à ", "à\u00A0"), titleSize * scale)
    views.setText(R.id.widget_label, context.getString(R.string.no_classes_support), supportSize)
    // Antes do Android 12, o widget não muda o tamanho do desenho nem corta os cantos dele.
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        fun dp(value: Float) = value * size.beachScale
        for (id in BEACH_LAYERS) views.setViewVisibility(id, View.VISIBLE)
        views.setInt(R.id.widget_text, "setBackgroundColor", context.getColor(R.color.sign_green))
        views.setViewLayoutWidth(R.id.widget_beach, dp(BEACH_WIDTH), TypedValue.COMPLEX_UNIT_DIP)
        views.setViewLayoutHeight(R.id.widget_beach, dp(BEACH_HEIGHT), TypedValue.COMPLEX_UNIT_DIP)
        views.setViewLayoutMargin(
            R.id.widget_beach,
            RemoteViews.MARGIN_BOTTOM,
            -dp(BEACH_SIDEWALK),
            TypedValue.COMPLEX_UNIT_DIP
        )
    }
    return views
}

private fun signedOutViews(context: Context, size: WidgetSize): RemoteViews {
    val views = RemoteViews(context.packageName, size.layout)
    val scale = context.widgetFontScale(size)
    val title = context.getString(R.string.widget_signed_out)
    views.setText(R.id.widget_label, context.getString(R.string.app_name), LABEL_SIZE * scale)
    if (size.isTall) {
        views.setText(R.id.widget_title, title, size.small * scale)
    } else {
        views.setStripTitle(context, size, title, size.small, lines = 2)
    }
    views.setViewVisibility(R.id.widget_place, View.GONE)
    views.setViewVisibility(R.id.widget_code, View.GONE)
    views.setViewVisibility(R.id.widget_time, View.GONE)
    if (size == WidgetSize.LARGE) {
        views.setViewVisibility(R.id.widget_group, View.GONE)
        views.setViewVisibility(R.id.widget_divider, View.GONE)
    }
    return views
}

/** O widget não cresce com a letra do celular, então ela só aumenta até onde ainda cabe. */
private fun Context.widgetFontScale(size: WidgetSize) =
    resources.configuration.fontScale.coerceAtMost(if (size == WidgetSize.MINI) 1f else MAX_FONT_SCALE)

/** Sem [text], some e não ocupa espaço. */
private fun RemoteViews.setText(@IdRes id: Int, text: String?, dp: Float) {
    setViewVisibility(id, if (text == null) View.GONE else View.VISIBLE)
    setTextViewText(id, text.orEmpty())
    setTextViewTextSize(id, TypedValue.COMPLEX_UNIT_DIP, dp)
}

private const val HUGE_SIZE = 28f
private const val TITLE_SIZE = 22f
private const val TIME_SIZE = 16f
private const val CODE_SIZE = 14f
private const val LABEL_SIZE = 13f

/** Do desenho `home_beach`, em dp. O calçadão fica pra fora do widget. */
private const val BEACH_WIDTH = 744f
private const val BEACH_HEIGHT = 250f
private const val BEACH_SIDEWALK = 30f

private val BEACH_LAYERS =
    listOf(R.id.widget_beach, R.id.widget_fade_end, R.id.widget_fade_bottom, R.id.widget_fade_corner)

/** O mesmo que tocar no ícone: se o app já está aberto, volta pra ele. */
private fun openApp(context: Context): PendingIntent? =
    context.packageManager.getLaunchIntentForPackage(context.packageName)?.let {
        PendingIntent.getActivity(context, 0, it, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
    }
