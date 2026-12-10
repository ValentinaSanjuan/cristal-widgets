package com.cristal.widgets.render

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Paint
import android.graphics.RectF
import com.cristal.widgets.data.CalEvent
import com.cristal.widgets.data.CalendarRepository
import com.cristal.widgets.data.Prefs
import com.cristal.widgets.glass.GlassRenderer
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.TextStyle
import java.time.temporal.WeekFields
import java.util.Locale

object CalendarRender {

    private const val P = 16f

    /** @param events null si no hay permiso para leer el calendario. */
    fun render(context: Context, prefs: Prefs, w: Float, h: Float, events: List<CalEvent>?): Bitmap {
        val f = GlassRenderer.frame(context, w, h)
        GlassRenderer.drawBackground(f, prefs.glassStyle())
        val ink = Ink.of(context, prefs.calendar)
        val pt = Painter(f.canvas, ink)
        val locale = Locale.getDefault()
        val today = LocalDate.now()
        val weekday = today.dayOfWeek.getDisplayName(TextStyle.FULL, locale).uppercase(locale)
        val accent = ink.accent

        if (events == null) {
            pt.text(weekday, P, P + 11f, ink.label(600), 12f, color = accent)
            pt.text(today.dayOfMonth.toString(), P - 1f, P + 11f + 44f, ink.display, 42f)
            pt.text("Toca para permitir el acceso", P, h - P - 1f, ink.label(500), 12f, alpha = 0.7f, maxWidth = w - 2 * P)
            return f.bitmap
        }

        val medium = w >= 250f
        val large = medium && h >= 300f

        if (large) {
            // ---- Grande: mes completo arriba, eventos abajo ----
            val gridBottom = month(f.canvas, pt, today, P, P, w - 2 * P, locale)
            val top = gridBottom + 10f
            f.canvas.drawLine(P, top, w - P, top, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = pt.shapeColor(0.15f); strokeWidth = 0.6f })
            eventList(pt, events, P, top + 8f, w - 2 * P, h - P, prefs.clock24h, emptyText = "Sin eventos próximos")
            return f.bitmap
        }

        if (medium) {
            // ---- Mediano: fecha a la izquierda, eventos a la derecha ----
            val colW = w * 0.34f
            pt.text(weekday, P, P + 11f, ink.label(600), 12f, color = accent, maxWidth = colW)
            val daySize = (h * 0.34f).coerceIn(34f, 56f)
            pt.text(today.dayOfMonth.toString(), P - 1f, P + 11f + daySize * 1.02f, ink.display, daySize)
            val month = today.month.getDisplayName(TextStyle.FULL, locale).replaceFirstChar { it.uppercase() }
            pt.text(month, P, h - P - 1f, ink.label(500), 13f, alpha = 0.6f, maxWidth = colW)
            val x = P + colW + 8f
            eventList(pt, events, x, P - 2f, w - x - P, h - P, prefs.clock24h, emptyText = "Sin eventos próximos")
            return f.bitmap
        }

        // ---- Pequeño ----
        pt.text(weekday, P, P + 11f, ink.label(600), 12f, color = accent, maxWidth = w - 2 * P)
        val daySize = if (h < 150f) 30f else 40f
        val dayBase = P + 11f + daySize * 1.02f
        pt.text(today.dayOfMonth.toString(), P - 1f, dayBase, ink.display, daySize)
        eventList(pt, events, P, dayBase + 6f, w - 2 * P, h - P + 4f, prefs.clock24h, emptyText = "Sin eventos hoy")
        return f.bitmap
    }

    /** Lista de eventos con barra de color, título y hora. */
    private fun eventList(pt: Painter, events: List<CalEvent>, x: Float, top: Float, width: Float, bottom: Float, use24h: Boolean, emptyText: String) {
        if (events.isEmpty()) {
            pt.text(emptyText, x, top + 22f, pt.ink.label(500), 13f, alpha = 0.6f, maxWidth = width)
            return
        }
        val rowH = 38f
        val rows = ((bottom - top) / rowH).toInt().coerceAtLeast(1)
        events.take(rows).forEachIndexed { i, e ->
            val y = top + i * rowH + 4f
            pt.canvas.drawRoundRect(RectF(x, y + 2f, x + 3.5f, y + rowH - 8f), 2f, 2f,
                Paint(Paint.ANTI_ALIAS_FLAG).apply { color = e.color })
            pt.text(e.title, x + 10f, y + 14f, pt.ink.label(600), 13f, maxWidth = width - 10f)
            pt.text(CalendarRepository.label(e, use24h), x + 10f, y + 29f, pt.ink.label(500), 12f, alpha = 0.6f, maxWidth = width - 10f)
        }
    }

    /** Cuadrícula del mes. Devuelve la coordenada y donde termina. */
    private fun month(c: android.graphics.Canvas, pt: Painter, today: LocalDate, x: Float, top: Float, width: Float, locale: Locale): Float {
        val ink = pt.ink
        val title = today.month.getDisplayName(TextStyle.FULL, locale).uppercase(locale)
        pt.text(title, x, top + 11f, ink.label(600), 12f, color = ink.accent)

        val firstDow: DayOfWeek = WeekFields.of(locale).firstDayOfWeek
        val colW = width / 7f
        for (i in 0 until 7) {
            val dow = firstDow.plus(i.toLong())
            val letter = dow.getDisplayName(TextStyle.NARROW, locale).uppercase(locale)
            pt.text(letter, x + colW * (i + 0.5f), top + 32f, ink.label(600), 11f, Align.CENTER, alpha = 0.55f)
        }
        val first = today.withDayOfMonth(1)
        val offset = ((first.dayOfWeek.value - firstDow.value) + 7) % 7
        val days = today.lengthOfMonth()
        val rowH = 22f
        var y = top + 38f
        var cell = 0
        val circle = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = ink.accent }
        while (cell < offset + days) {
            for (col in 0 until 7) {
                val day = cell - offset + 1
                if (cell >= offset && day <= days) {
                    val cx = x + colW * (col + 0.5f)
                    val base = y + rowH / 2f + 4.5f
                    if (day == today.dayOfMonth) {
                        c.drawCircle(cx, y + rowH / 2f, 10.5f, circle)
                        pt.text(day.toString(), cx, base, ink.label(700), 12f, Align.CENTER, color = 0xFFFFFFFF.toInt())
                    } else {
                        pt.text(day.toString(), cx, base, ink.label(500), 12f, Align.CENTER, alpha = 0.9f)
                    }
                }
                cell++
            }
            y += rowH
        }
        return y
    }
}
