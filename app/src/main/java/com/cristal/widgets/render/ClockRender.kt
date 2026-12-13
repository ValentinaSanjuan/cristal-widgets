package com.cristal.widgets.render

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Shader
import android.text.format.DateFormat
import com.cristal.widgets.data.Prefs
import com.cristal.widgets.data.TextMode
import com.cristal.widgets.glass.Frame
import com.cristal.widgets.glass.GlassRenderer
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

/** Medidas del reloj de respaldo (TextClock con la fuente del sistema). */
data class TextClockSpec(
    val timePattern: String,
    val datePattern: String,
    val timeSize: Float,
    val dateSize: Float,
    val dateTop: Boolean,
    val dateBottom: Boolean,
    val alignStart: Boolean,
    val timeColor: Int,
    val dateColor: Int,
)

object ClockRender {

    const val ANALOG_PADDING = 12f
    private const val SIDE = 16f

    private fun timePattern(prefs: Prefs, seconds: Boolean) =
        (if (prefs.clock24h) "HH:mm" else "h:mm") + if (seconds) ":ss" else ""

    private fun datePattern() = DateFormat.getBestDateTimePattern(Locale.getDefault(), "EEEEdMMMM")

    /**
     * Reloj digital completo como imagen: aquí sí se aplican tu fuente, el color,
     * el cristal líquido y la altura de los números. Se redibuja cada minuto.
     */
    fun digital(context: Context, prefs: Prefs, w: Float, h: Float, now: Long): Bitmap {
        val f = GlassRenderer.frame(context, w, h)
        drawBackdrop(f, prefs, prefs.clock)
        drawDigital(context, f, prefs, now)
        return f.bitmap
    }

    /** Letras de la hora un poco más juntas, como en iOS y HyperOS. */
    private const val TRACK = -0.03f

    /**
     * Calcula tamaño y estiramiento para que los números llenen la caja [boxW]×[boxH].
     * La altura elegida estira los números hacia arriba; si el widget ya está lleno de
     * alto, se usa todo el alto disponible y los números se vuelven más esbeltos.
     */
    private class Fit(val size: Float, val stretch: Float, val cap: Float)

    private fun fit(widthAt100: Float, capAt100: Float, boxW: Float, boxH: Float, wantStretch: Float, scale: Float): Fit {
        val bySize = boxW / widthAt100 * 100f * scale
        val maxByHeight = boxH / capAt100 * 100f / wantStretch.coerceAtLeast(1f)
        // Por ancho mientras quepa; si el alto manda, los números se hacen más esbeltos
        // para seguir llenando todo el alto con la altura pedida.
        val size = minOf(bySize, maxByHeight * scale).coerceIn(10f, 400f)
        val natural = capAt100 * size / 100f
        val stretch = minOf(wantStretch, boxH / natural).coerceAtLeast(0.5f)
        return Fit(size, stretch, natural * stretch)
    }

    private fun drawDigital(context: Context, f: Frame, prefs: Prefs, now: Long) {
        val look = prefs.clock
        val ink = Ink.of(context, look)
        val pt = Painter(f.canvas, ink)
        val date = Date(now)
        val locale = Locale.getDefault()
        val hours = DateFormat.format(if (prefs.clock24h) "HH" else "h", date).toString()
        val minutes = DateFormat.format("mm", date).toString()
        val longDate = DateFormat.format(datePattern(), date).toString().replaceFirstChar { it.uppercase() }
        val shortDate = DateFormat.format(DateFormat.getBestDateTimePattern(locale, "EEEdMMM"), date)
            .toString().replace(".", "").replaceFirstChar { it.uppercase() }
        val weekday = DateFormat.format("EEEE", date).toString().replaceFirstChar { it.uppercase() }
        val month = DateFormat.format("LLLL", date).toString().replaceFirstChar { it.uppercase() }
        val dayMonth = DateFormat.format(DateFormat.getBestDateTimePattern(locale, "dMMMM"), date).toString()
        val dayNum = DateFormat.format("d", date).toString()
        val w = f.widthDp
        val h = f.heightDp
        val pad = 10f
        val labelTf = ink.label(600)
        val probe = Paint().apply { typeface = ink.display; textSize = 100f; letterSpacing = TRACK }
        fun widthAt100(s: String) = probe.measureText(s.replace(Regex("[0-9]"), "8"))
        val capAt100 = capHeight(probe, "88")
        val alignStart = prefs.clockAlign == 1
        val minAlpha = if (prefs.clockTwoTone) 0.5f else 1f

        /** Dibuja "HH:mm" con los minutos opcionalmente en otro tono. */
        fun drawTime(x: Float, base: Float, fit: Fit, align: Align) {
            val head = "$hours:"
            val wHead = probe.measureText(head) * fit.size / 100f
            val wAll = probe.measureText("$head$minutes") * fit.size / 100f
            val left = when (align) {
                Align.LEFT -> x
                Align.CENTER -> x - wAll / 2f
                Align.RIGHT -> x - wAll
            }
            pt.text(head, left, base, ink.display, fit.size, stretch = fit.stretch, scaled = false, tracking = TRACK)
            pt.text(minutes, left + wHead, base, ink.display, fit.size, alpha = minAlpha, stretch = fit.stretch, scaled = false, tracking = TRACK)
        }

        when (prefs.clockLayout) {
            // ---- Vertical: horas encima de minutos (HyperOS) ----
            1 -> {
                val dateSize = (min(15f, h * 0.075f) * look.textScale).coerceIn(9f, 24f)
                val showDate = h >= 120f && prefs.clockDatePosition != 2
                val dateBlock = if (showDate) dateSize * 1.7f else 0f
                val gap = 0.08f
                val lineW = maxOf(widthAt100(hours), widthAt100(minutes))
                val fit = fit(lineW, capAt100, w - pad * 2, (h - pad * 2 - dateBlock) / (2f + gap), look.heightScale, look.textScale)
                val block = fit.cap * (2f + gap) + dateBlock
                val top = (h - block) / 2f
                val align = if (alignStart) Align.LEFT else Align.CENTER
                val x = if (alignStart) pad + 4f else w / 2f
                var y = top
                if (showDate) {
                    pt.text(shortDate, x, y + dateSize * 0.78f, labelTf, dateSize, align, alpha = 0.85f, maxWidth = w - pad * 2, scaled = false)
                    y += dateBlock
                }
                pt.text(hours, x, y + fit.cap, ink.display, fit.size, align, stretch = fit.stretch, scaled = false, tracking = TRACK)
                pt.text(minutes, x, y + fit.cap * (2f + gap), ink.display, fit.size, align, alpha = minAlpha, stretch = fit.stretch, scaled = false, tracking = TRACK)
            }

            // ---- Lateral: hora a la izquierda, día y fecha a la derecha ----
            2 -> {
                val split = w * 0.62f
                val fit = fit(widthAt100("$hours:$minutes"), capAt100, split - pad - 8f, h - pad * 2, look.heightScale, look.textScale)
                val base = (h + fit.cap) / 2f
                drawTime(pad + 2f, base, fit, Align.LEFT)
                val timeW = probe.measureText("$hours:$minutes") * fit.size / 100f
                val lineX = pad + 2f + timeW + 12f
                val line = Path().apply { addRoundRect(android.graphics.RectF(lineX, base - fit.cap, lineX + 1.6f, base), 1f, 1f, Path.Direction.CW) }
                pt.shape(line, alpha = 0.45f)
                val tx = lineX + 12f
                val colW = w - tx - pad
                val big = (min(18f, fit.cap * 0.36f) * look.textScale).coerceIn(10f, 26f)
                pt.text(weekday, tx, base - fit.cap + big, labelTf, big, maxWidth = colW, scaled = false)
                pt.text(dayMonth, tx, base - fit.cap + big * 2.3f, ink.label(500), big * 0.82f, alpha = 0.75f, maxWidth = colW, scaled = false)
            }

            // ---- Sólo la hora, lo más grande posible ----
            3 -> {
                val fit = fit(widthAt100("$hours:$minutes"), capAt100, w - pad * 2, h - pad * 2, look.heightScale, look.textScale)
                val align = if (alignStart) Align.LEFT else Align.CENTER
                drawTime(if (alignStart) pad else w / 2f, (h + fit.cap) / 2f, fit, align)
            }

            // ---- Póster: números escalonados con mes, día de la semana y fecha alrededor ----
            4 -> {
                val small = (min(16f, h * 0.09f) * look.textScale).coerceIn(9f, 24f)
                val fitBox = fit(
                    widthAt100(hours) + widthAt100(minutes) + 30f,
                    capAt100, w - pad * 2, (h - pad * 2 - small * 2.4f) / 1.32f, look.heightScale, look.textScale,
                )
                val cap = fitBox.cap
                val wh = probe.measureText(hours) * fitBox.size / 100f
                val total = wh + probe.measureText(minutes) * fitBox.size / 100f + fitBox.size * 0.12f
                val left = (w - total) / 2f
                val top = (h - cap * 1.32f) / 2f
                val baseH = top + cap
                val baseM = top + cap * 1.32f
                pt.text(hours, left, baseH, ink.display, fitBox.size, stretch = fitBox.stretch, scaled = false, tracking = TRACK)
                val mx = left + wh + fitBox.size * 0.12f
                pt.text(minutes, mx, baseM, ink.display, fitBox.size, alpha = minAlpha, stretch = fitBox.stretch, scaled = false, tracking = TRACK)
                // Palabras alrededor
                pt.text(month.uppercase(locale), mx, top + cap * 0.32f - small * 0.2f, labelTf, small, maxWidth = w - mx - pad, scaled = false)
                pt.text(weekday.uppercase(locale), left, baseM + small * 1.3f, labelTf, small, alpha = 0.9f, maxWidth = w / 2f, scaled = false)
                // Día del mes en un círculo
                val r = small * 1.15f
                val cx = (w - pad - r).coerceAtLeast(mx + r)
                val cy = (top - small * 0.4f).coerceAtLeast(pad + r)
                val ring = Path().apply {
                    addCircle(cx, cy, r, Path.Direction.CW)
                    op(Path().apply { addCircle(cx, cy, r - 1.6f, Path.Direction.CW) }, Path.Op.DIFFERENCE)
                }
                pt.shape(ring, alpha = 0.9f)
                pt.text(dayNum, cx, cy + small * 0.36f, labelTf, small, Align.CENTER, scaled = false)
            }

            // ---- Horizontal (iOS): fecha arriba o abajo y la hora grande ----
            else -> {
                val showDate = prefs.clockDatePosition != 2 && h >= 64f
                val dateSize = (min(16f, h * 0.11f) * look.textScale).coerceIn(9f, 28f)
                val dateBlock = if (showDate) dateSize * 1.6f else 0f
                val fit = fit(widthAt100("$hours:$minutes"), capAt100, w - pad * 2, h - pad * 2 - dateBlock, look.heightScale, look.textScale)
                val align = if (alignStart) Align.LEFT else Align.CENTER
                val x = if (alignStart) pad + 4f else w / 2f
                val top = (h - fit.cap - dateBlock) / 2f
                var timeBase = top + fit.cap
                if (showDate && prefs.clockDatePosition == 0) {
                    pt.text(longDate, x, top + dateSize * 0.74f, labelTf, dateSize, align, alpha = 0.85f, maxWidth = w - pad * 2, scaled = false)
                    timeBase += dateBlock
                }
                drawTime(x, timeBase, fit, align)
                if (showDate && prefs.clockDatePosition == 1) {
                    pt.text(longDate, x, timeBase + dateBlock - dateSize * 0.3f, labelTf, dateSize, align, alpha = 0.85f, maxWidth = w - pad * 2, scaled = false)
                }
            }
        }
    }

    /** Altura real de los números (sin el espacio de acentos de la fuente). */
    private fun capHeight(p: Paint, text: String): Float {
        val r = android.graphics.Rect()
        p.getTextBounds(text, 0, text.length, r)
        return r.height().toFloat().coerceAtLeast(p.textSize * 0.5f)
    }

    /** Medidas para el reloj de respaldo (cuando Android no permite alarmas exactas). */
    fun textClockSpec(prefs: Prefs, w: Float, h: Float): TextClockSpec {
        val look = prefs.clock
        val pattern = timePattern(prefs, prefs.clockSeconds)
        val showDate = prefs.clockDatePosition != 2 && h >= 70f
        val dateSize = (min(15f, h * 0.11f) * look.textScale).coerceIn(9f, 26f)
        val chars = pattern.length * 0.6f
        val byWidth = (w - SIDE * 2) / chars
        val byHeight = (h - 18f - if (showDate) dateSize * 1.5f else 0f) * 0.8f
        val timeSize = (min(byWidth, byHeight) * look.textScale).coerceIn(12f, 220f)
        val glass = look.textMode == TextMode.GLASS
        val base = if (glass) Color.WHITE else look.textColor
        return TextClockSpec(
            timePattern = pattern,
            datePattern = datePattern(),
            timeSize = timeSize,
            dateSize = dateSize,
            dateTop = showDate && prefs.clockDatePosition == 0,
            dateBottom = showDate && prefs.clockDatePosition == 1,
            alignStart = prefs.clockAlign == 1,
            timeColor = GlassRenderer.fade(base, if (glass) 0.86f else 1f),
            dateColor = GlassRenderer.fade(base, 0.8f),
        )
    }

    /** Fondo del reloj analógico: cristal (o nada) y la esfera. Las manecillas las pone Android. */
    fun analogBackground(context: Context, prefs: Prefs, w: Float, h: Float): Bitmap {
        val f = GlassRenderer.frame(context, w, h)
        drawBackdrop(f, prefs, prefs.clock)
        drawDial(context, f, prefs)
        return f.bitmap
    }

    /** Fondo para el reloj de respaldo con TextClock. */
    fun plainBackground(context: Context, prefs: Prefs, w: Float, h: Float): Bitmap {
        val f = GlassRenderer.frame(context, w, h, maxScale = 2f)
        drawBackdrop(f, prefs, prefs.clock)
        return f.bitmap
    }

    /** Vista previa para la app. */
    fun preview(context: Context, prefs: Prefs, w: Float, h: Float, now: Long): Bitmap {
        if (prefs.clockStyle != 1) return digital(context, prefs, w, h, now)
        val f = GlassRenderer.frame(context, w, h)
        drawBackdrop(f, prefs, prefs.clock)
        val (cx, cy, d) = drawDial(context, f, prefs)
        drawHands(f, prefs, cx, cy, d, now)
        return f.bitmap
    }

    /** Dibuja la esfera y devuelve (centroX, centroY, diámetro). Coincide con dónde Android pone las manecillas. */
    private fun drawDial(context: Context, f: Frame, prefs: Prefs): Triple<Float, Float, Float> {
        val c = f.canvas
        val d = min(200f, min(f.widthDp, f.heightDp) - ANALOG_PADDING * 2)
        val r = d / 2f
        val cx = f.widthDp / 2f
        val cy = f.heightDp / 2f
        val ink = Ink.of(context, prefs.clock)
        val pt = Painter(c, ink)

        val markColor: Int? = when (prefs.clockDial) {
            1 -> {
                c.drawCircle(cx, cy, r, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xF2FFFFFF.toInt() })
                0xFF1C1C1E.toInt()
            }
            2 -> {
                c.drawCircle(cx, cy, r, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xEB1C1C1E.toInt() })
                Color.WHITE
            }
            else -> {
                c.drawCircle(cx, cy, r, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0x12FFFFFF })
                c.drawCircle(cx, cy, r - 0.5f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    strokeWidth = 1f
                    shader = LinearGradient(cx, cy - r, cx, cy + r, 0x99FFFFFF.toInt(), 0x22FFFFFF, Shader.TileMode.CLAMP)
                })
                null
            }
        }

        // Marcas de minutos y horas
        val ticks = Path()
        val major = Path()
        for (i in 0 until 60) {
            val a = Math.toRadians(i * 6.0 - 90)
            val isHour = i % 5 == 0
            val r1 = r * (if (isHour) 0.85f else 0.9f)
            val r2 = r * 0.94f
            val w = r * (if (isHour) 0.028f else 0.012f)
            val x1 = cx + (cos(a) * r1).toFloat()
            val y1 = cy + (sin(a) * r1).toFloat()
            val x2 = cx + (cos(a) * r2).toFloat()
            val y2 = cy + (sin(a) * r2).toFloat()
            val seg = Path()
            val len = kotlin.math.hypot(x2 - x1, y2 - y1)
            seg.addRoundRect(android.graphics.RectF(-w / 2, -w / 2, len + w / 2, w / 2), w / 2, w / 2, Path.Direction.CW)
            seg.transform(android.graphics.Matrix().apply {
                setRotate(Math.toDegrees(kotlin.math.atan2((y2 - y1).toDouble(), (x2 - x1).toDouble())).toFloat())
                postTranslate(x1, y1)
            })
            (if (isHour) major else ticks).op(seg, Path.Op.UNION)
        }
        pt.shape(ticks, alpha = 0.45f, color = markColor)
        pt.shape(major, color = markColor)

        val numSize = r * 0.21f
        val fm = pt.paintFor(ink.display, numSize / ink.scale).fontMetrics
        val mid = -(fm.ascent + fm.descent) / 2f
        for (n in 1..12) {
            val a = Math.toRadians(n * 30.0 - 90)
            val nx = cx + (cos(a) * r * 0.68f).toFloat()
            val ny = cy + (sin(a) * r * 0.68f).toFloat()
            pt.text(n.toString(), nx, ny + mid, ink.display, numSize, Align.CENTER, color = markColor, scaled = false)
        }
        return Triple(cx, cy, d)
    }

    /** Manecillas para la vista previa (en el widget real las pone el sistema). */
    private fun drawHands(f: Frame, prefs: Prefs, cx: Float, cy: Float, d: Float, now: Long) {
        val c = f.canvas
        val k = d / 200f
        val cal = Calendar.getInstance().apply { timeInMillis = now }
        val sec = cal.get(Calendar.SECOND)
        val min = cal.get(Calendar.MINUTE) + sec / 60f
        val hour = cal.get(Calendar.HOUR) + min / 60f
        val handColor = when {
            prefs.clockDial == 1 -> 0xFF1C1C1E.toInt()
            prefs.clockDial == 0 && prefs.clock.textMode == TextMode.COLOR -> prefs.clock.textColor
            else -> Color.WHITE
        }
        fun hand(angle: Float, length: Float, tail: Float, width: Float, color: Int) {
            val a = Math.toRadians(angle - 90.0)
            val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = color; strokeWidth = width * k; strokeCap = Paint.Cap.ROUND }
            c.drawLine(
                cx - (cos(a) * tail * k).toFloat(), cy - (sin(a) * tail * k).toFloat(),
                cx + (cos(a) * length * k).toFloat(), cy + (sin(a) * length * k).toFloat(), p,
            )
        }
        hand(hour * 30f, 46f, 10f, 7f, handColor)
        hand(min * 6f, 74f, 10f, 5f, handColor)
        c.drawCircle(cx, cy, 6f * k, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = handColor })
        val orange = 0xFFFF9F0A.toInt()
        hand(sec * 6f, 84f, 20f, 2f, orange)
        c.drawCircle(cx, cy, 3.5f * k, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = orange })
        c.drawCircle(cx, cy, 1.4f * k, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF1C1C1E.toInt() })
    }
}
