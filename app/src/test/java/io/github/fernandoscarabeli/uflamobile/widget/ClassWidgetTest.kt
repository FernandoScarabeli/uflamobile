package io.github.fernandoscarabeli.uflamobile.widget

import android.app.AlarmManager
import android.app.Application
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.view.View
import android.view.View.MeasureSpec
import android.widget.FrameLayout
import android.widget.TextView
import com.github.takahirom.roborazzi.captureRoboImage
import io.github.fernandoscarabeli.uflamobile.R
import io.github.fernandoscarabeli.uflamobile.domain.ClassSession
import io.github.fernandoscarabeli.uflamobile.domain.currentOrNext
import io.github.fernandoscarabeli.uflamobile.domain.nextChangeAfter
import io.github.fernandoscarabeli.uflamobile.ui.SampleStudent
import java.time.LocalDateTime
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** As aulas da aluna de exemplo: quarta 17:00–18:40 e quinta 19:00–20:40. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w412dp-h926dp-xhdpi")
class ClassWidgetTest {
    private val context: Application = RuntimeEnvironment.getApplication()

    private fun contentAt(time: String, classes: List<ClassSession> = SampleStudent.classes): WidgetContent {
        val now = LocalDateTime.parse(time)
        return widgetContent(context, isSignedIn = true, classes.currentOrNext(now), now.toLocalDate())
    }

    private fun changeAfter(time: String) = LocalDateTime.parse(time).let { now ->
        SampleStudent.classes.currentOrNext(now).nextChangeAfter(now).toString()
    }

    @Test
    fun `follows the classes along the week`() {
        val expected = mapOf(
            "2030-03-04T10:00" to listOf("Sua próxima aula", "ABC101", "Qua 17:00", "17:00", "Qua, até 18:40"),
            "2030-03-05T10:00" to listOf("Sua próxima aula", "ABC101", "Amanhã 17:00", "17:00", "Amanhã, até 18:40"),
            "2030-03-06T16:59" to listOf("Sua próxima aula", "ABC101", "Hoje 17:00", "17:00", "Hoje, até 18:40"),
            "2030-03-06T17:00" to listOf("Sua aula agora", "ABC101", "Até 18:40", "Até 18:40", null),
            "2030-03-06T18:40" to listOf("Sua próxima aula", "ABC102", "Amanhã 19:00", "19:00", "Amanhã, até 20:40")
        )
        for ((time, content) in expected) {
            val lesson = contentAt(time) as WidgetContent.Lesson
            assertEquals(content, with(lesson) { listOf(label, code, this.time, hour, day) })
        }
    }

    @Test
    fun `changes when a class starts, ends or the day turns`() {
        assertEquals("2030-03-06T00:00", changeAfter("2030-03-05T10:00"))
        assertEquals("2030-03-06T17:00", changeAfter("2030-03-06T10:00"))
        assertEquals("2030-03-06T18:40", changeAfter("2030-03-06T17:00"))
        assertNull(null.nextChangeAfter(LocalDateTime.parse("2030-03-06T17:00")))
    }

    @Test
    fun `schedules the change without waking the phone`() {
        val time = LocalDateTime.parse("2030-03-06T17:00")

        ClassWidget.scheduleUpdate(context, time)

        val alarm = shadowOf(context.getSystemService(AlarmManager::class.java)).scheduledAlarms.single()
        assertEquals(AlarmManager.RTC, alarm.getType())
        assertEquals(time.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli(), alarm.triggerAtMs)
    }

    @Test
    fun `picks the largest layout that fits`() {
        val sizes = mapOf(
            (364 to 196) to WidgetSize.LARGE,
            (364 to 102) to WidgetSize.STRIP,
            (174 to 196) to WidgetSize.SMALL,
            (260 to 196) to WidgetSize.SMALL,
            (174 to 102) to WidgetSize.NARROW,
            (250 to 90) to WidgetSize.NARROW,
            (181 to 76) to WidgetSize.MINI,
            (90 to 30) to WidgetSize.MINI
        )
        for ((space, size) in sizes) assertEquals(size, WidgetSize.fitting(space.first, space.second))
    }

    @Test
    fun `says why there is no class`() {
        val signedOut = widgetContent(context, isSignedIn = false, null, LocalDateTime.now().toLocalDate())

        for ((size, width, height) in spaces) {
            val view = inflate(signedOut, size, width, height)
            assertEquals("Entre no app pra ver suas aulas", view.findViewById<TextView>(R.id.widget_title).text)
            assertEquals(View.GONE, view.findViewById<View>(R.id.widget_place).visibility)
        }
        val holidays = inflate(contentAt("2030-03-06T10:00", emptyList()), WidgetSize.LARGE, 364, 196)
        assertEquals("Sem aulas à\u00A0vista", holidays.findViewById<TextView>(R.id.widget_title).text)
    }

    @Test
    fun `beach follows the size when the widget is resized`() {
        val holidays = contentAt("2030-03-06T10:00", emptyList())
        val resized = inflate(holidays, WidgetSize.LARGE, 364, 196)
        holidays.views(context, WidgetSize.NARROW).reapply(context, resized)

        val expected = inflate(holidays, WidgetSize.NARROW, 181, 101).findViewById<View>(R.id.widget_beach)
        val beach = resized.findViewById<View>(R.id.widget_beach)
        assertEquals(expected.layoutParams.width, beach.layoutParams.width)
        assertEquals(expected.layoutParams.height, beach.layoutParams.height)
        // Passa da borda em vez de espremer.
        assertEquals(expected.layoutParams.width, expected.width)
    }

    @Test
    fun `long name in a short widget ends in an ellipsis without shrinking`() {
        val long = contentAt("2030-03-06T18:50")
        val density = context.resources.displayMetrics.density
        for ((size, width, height) in spaces.filterNot { it.first.isTall }) {
            val title = inflate(long, size, width, height).findViewById<TextView>(R.id.widget_title)
            assertEquals(1, title.lineCount)
            assertEquals(size.small * density, title.textSize)
        }
    }

    @Test
    fun `room comes back after signing in`() {
        for ((size, width, height) in spaces) {
            val view = inflate(WidgetContent.SignedOut, size, width, height)
            contentAt("2030-03-06T10:00").views(context, size).reapply(context, view)
            assertEquals(View.VISIBLE, view.findViewById<View>(R.id.widget_place).visibility)
        }
    }

    @Test
    fun light() = captureAll("light")

    @Test
    @Config(qualifiers = "w412dp-h926dp-night-xhdpi")
    fun dark() = captureAll("dark")

    @Test
    fun largeText() {
        RuntimeEnvironment.setFontScale(1.5f)
        captureAll("large-text")
    }

    private val spaces = listOf(
        Triple(WidgetSize.LARGE, 364, 196),
        Triple(WidgetSize.LARGE, 320, 180),
        Triple(WidgetSize.STRIP, 364, 102),
        Triple(WidgetSize.SMALL, 174, 196),
        Triple(WidgetSize.NARROW, 174, 102),
        Triple(WidgetSize.STRIP, 300, 96),
        Triple(WidgetSize.NARROW, 250, 90),
        Triple(WidgetSize.MINI, 181, 76)
    )

    private fun inflate(content: WidgetContent, size: WidgetSize, width: Int, height: Int): View {
        val density = context.resources.displayMetrics.density
        val view = content.views(context, size).apply(context, FrameLayout(context))
        fun exactly(dp: Int) = MeasureSpec.makeMeasureSpec((dp * density).toInt(), MeasureSpec.EXACTLY)
        view.measure(exactly(width), exactly(height))
        view.layout(0, 0, view.measuredWidth, view.measuredHeight)
        return view
    }

    /** Todos os tamanhos com nome curto, nome comprido e aviso, numa imagem só. Nada pode ficar cortado. */
    private fun captureAll(name: String) {
        val contents = listOf(
            contentAt("2030-03-06T10:00"),
            contentAt("2030-03-06T18:50"),
            contentAt("2030-03-06T17:30"),
            contentAt("2030-03-06T10:00", emptyList()),
            WidgetContent.SignedOut
        )
        val density = context.resources.displayMetrics.density
        val sheet = FrameLayout(context).apply { setBackgroundColor(Color.GRAY) }
        var x = 0
        for ((size, width, height) in spaces) {
            contents.forEachIndexed { index, content ->
                val view = inflate(content, size, width, height)
                assertNothingIsCut(view, size)
                val params = FrameLayout.LayoutParams((width * density).toInt(), (height * density).toInt())
                params.leftMargin = ((x + 8) * density).toInt()
                params.topMargin = ((8 + index * 204) * density).toInt()
                sheet.addView(view, params)
            }
            x += width + 8
        }
        val exact = { dp: Int -> MeasureSpec.makeMeasureSpec((dp * density).toInt(), MeasureSpec.EXACTLY) }
        sheet.measure(exact(x + 8), exact(1030))
        sheet.layout(0, 0, sheet.measuredWidth, sheet.measuredHeight)
        val image = Bitmap.createBitmap(sheet.width, sheet.height, Bitmap.Config.ARGB_8888)
        sheet.draw(Canvas(image))
        image.captureRoboImage("build/screen-images/widget-$name.png")
    }

    private fun assertNothingIsCut(root: View, size: WidgetSize) {
        for (id in TEXTS) {
            val view = root.findViewById<TextView>(id) ?: continue
            if (view.visibility != View.VISIBLE || view.text.isEmpty()) continue
            // Dentro de um bloco escondido, o texto nem é medido.
            val text = view.layout ?: continue
            assertTrue("${view.text} em ${view.height} px", view.height >= text.height)
            // Nos baixos, só o nome comprido da matéria termina em reticências.
            val isLongName = id == R.id.widget_title && view.text.startsWith("Introdução")
            if (size.isTall || !isLongName) {
                assertEquals(view.text.toString(), 0, text.getEllipsisCount(text.lineCount - 1))
            }
        }
    }

    private companion object {
        val TEXTS = listOf(
            R.id.widget_label,
            R.id.widget_title,
            R.id.widget_code,
            R.id.widget_group,
            R.id.widget_room,
            R.id.widget_where,
            R.id.widget_time,
            R.id.widget_day
        )
    }
}
