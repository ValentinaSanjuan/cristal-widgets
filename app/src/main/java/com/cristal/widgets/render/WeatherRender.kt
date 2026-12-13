package com.cristal.widgets.render

import android.content.Context
import android.graphics.Bitmap
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import com.cristal.widgets.data.Prefs
import com.cristal.widgets.data.WeatherCodes
import com.cristal.widgets.data.WeatherData
import com.cristal.widgets.glass.GlassRenderer
import java.time.LocalDate
import java.time.format.TextStyle
import java.util.Locale
import kotlin.math.roundToInt

object WeatherRender {

    private const val P = 16f

    /**
     * @param data null si aún no hay datos.
     * @param message texto a mostrar cuando no hay datos (por ejemplo, "Toca para elegir tu ciudad").
     */
    fun render(context: Context, prefs: Prefs, w: Float, h: Float, data: WeatherData?, city: String, message: String?): Bitmap {
        val f = GlassRenderer.frame(context, w, h)
        val sky = if (prefs.weatherSky && data != null) WeatherCodes.sky(data.code, data.isDay) else null
        drawBackdrop(f, prefs, prefs.weather, sky)
        val ink = Ink.of(context, prefs.weather)
        val pt = Painter(f.canvas, ink)

        if (data == null) {
            Icons.weather(pt, 2, true, w / 2f, h / 2f - 18f, 34f)
            pt.text(message ?: "Cargando…", w / 2f, h / 2f + 22f, ink.label(600), 13f, Align.CENTER, alpha = 0.85f, maxWidth = w - 2 * P)
            return f.bitmap
        }

        val medium = w >= 250f
        val large = medium && h >= 300f
        val semibold = ink.label(600)
        val medium500 = ink.label(500)
        val temp = "${data.temp.roundToInt()}°"
        val hl = "Máx.:${data.max.roundToInt()}°  Mín.:${data.min.roundToInt()}°"

        // ---- Arriba a la izquierda: ciudad y temperatura ----
        val cityBase = P + 13f
        pt.text(city, P, cityBase, semibold, 15f, maxWidth = if (medium) w * 0.5f else w - 2 * P)
        val tempSize = if (h < 120f) 30f else 44f
        pt.text(temp, P - 1f, cityBase + tempSize * 1.02f, ink.display, tempSize)

        if (!medium) {
            // ---- Pequeño: icono, estado y máx/mín abajo ----
            val bottom = h - P
            if (h >= 140f) {
                Icons.weather(pt, data.code, data.isDay, P + 9f, bottom - 40f, 18f)
                pt.text(WeatherCodes.describe(data.code), P, bottom - 17f, semibold, 13f, maxWidth = w - 2 * P)
            }
            pt.text(hl, P, bottom - 1f, medium500, 13f, maxWidth = w - 2 * P)
            return f.bitmap
        }

        // ---- Arriba a la derecha: icono, estado y máx/mín ----
        val right = w - P
        Icons.weather(pt, data.code, data.isDay, right - 10f, P + 9f, 20f)
        pt.text(WeatherCodes.describe(data.code), right, P + 41f, semibold, 13f, Align.RIGHT, maxWidth = w * 0.45f)
        pt.text(hl, right, P + 58f, medium500, 13f, Align.RIGHT, maxWidth = w * 0.45f)

        // ---- Pronóstico por horas ----
        // La fila de horas va pegada abajo en el mediano y bajo el encabezado en el grande.
        val hourlyBottom = if (large) P + 142f else h - P
        if (prefs.weatherForecast && data.hours.isNotEmpty() && h >= 150f) {
            val n = data.hours.size.coerceAtMost(6)
            val colW = (w - 2 * P) / n
            data.hours.take(n).forEachIndexed { i, hr ->
                val cx = P + colW * (i + 0.5f)
                val label = if (i == 0) "Ahora" else hourLabel(hr.hour, prefs.clock24h)
                pt.text(label, cx, hourlyBottom - 46f, semibold, 12f, Align.CENTER, alpha = 0.8f)
                Icons.weather(pt, hr.code, hr.isDay, cx, hourlyBottom - 25f, 20f)
                pt.text("${hr.temp.roundToInt()}°", cx, hourlyBottom + 1f, medium500, 15f, Align.CENTER)
            }
        }

        // ---- Grande: pronóstico de varios días ----
        if (large && prefs.weatherForecast && data.days.size > 1) {
            val top = hourlyBottom + 14f
            f.canvas.drawLine(P, top, w - P, top, Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = pt.shapeColor(0.18f); strokeWidth = 0.6f
            })
            val rowH = 30f
            val rows = ((h - P - top - 4f) / rowH).toInt().coerceIn(0, data.days.size)
            val lo = data.days.minOf { it.min }
            val hi = data.days.maxOf { it.max }
            val barL = w * 0.52f
            val barR = w - P - 40f
            data.days.take(rows).forEachIndexed { i, day ->
                val base = top + rowH * (i + 1) - 9f
                pt.text(dayLabel(day.epochDay), P, base, semibold, 15f, maxWidth = w * 0.24f)
                Icons.weather(pt, day.code, true, w * 0.33f, base - 5f, 20f)
                pt.text("${day.min.roundToInt()}°", barL - 10f, base, medium500, 15f, Align.RIGHT, alpha = 0.6f)
                pt.text("${day.max.roundToInt()}°", w - P, base, medium500, 15f, Align.RIGHT)
                rangeBar(pt, barL, barR, base - 5f, lo, hi, day.min, day.max)
            }
        }
        return f.bitmap
    }

    private fun rangeBar(pt: Painter, l: Float, r: Float, cy: Float, lo: Double, hi: Double, min: Double, max: Double) {
        val track = Path().apply { addRoundRect(RectF(l, cy - 2f, r, cy + 2f), 2f, 2f, Path.Direction.CW) }
        pt.shape(track, alpha = 0.18f)
        val span = (hi - lo).takeIf { it > 0 } ?: 1.0
        val a = l + ((min - lo) / span * (r - l)).toFloat()
        val b = (l + ((max - lo) / span * (r - l)).toFloat()).coerceAtLeast(a + 4f)
        val bar = RectF(a, cy - 2f, b, cy + 2f)
        if (pt.ink.colorIcons) {
            val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(l, 0f, r, 0f, intArrayOf(0xFF7DCFFF.toInt(), 0xFFFFD60A.toInt(), 0xFFFF9F0A.toInt()), null, Shader.TileMode.CLAMP)
            }
            pt.canvas.drawRoundRect(bar, 2f, 2f, fill)
        } else {
            pt.shape(Path().apply { addRoundRect(bar, 2f, 2f, Path.Direction.CW) }, alpha = 0.85f)
        }
    }

    fun hourLabel(hour: Int, use24h: Boolean): String =
        if (use24h) "%02d".format(hour)
        else {
            val h12 = if (hour % 12 == 0) 12 else hour % 12
            "$h12 ${if (hour < 12) "a. m." else "p. m."}"
        }

    private fun dayLabel(epochDay: Long): String {
        val d = LocalDate.ofEpochDay(epochDay)
        return if (d == LocalDate.now()) "Hoy"
        else d.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.getDefault()).replace(".", "").replaceFirstChar { it.uppercase() }
    }
}
