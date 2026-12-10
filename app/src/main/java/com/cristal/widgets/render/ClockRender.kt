package com.cristal.widgets.render

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Shader
import android.text.format.DateFormat
import com.cristal.widgets.data.FontCatalog
import com.cristal.widgets.data.FontFace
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

/** Medidas y colores del reloj digital, compartidos por el widget real y la vista previa. */
data class DigitalSpec(
    val face: FontFace,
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
    private const val SIDE_PADDING = 18f

    fun digitalSpec(context: Context, prefs: Prefs, w: Float, h: Float): DigitalSpec {
        val look = prefs.clock
        val face = FontCatalog.face(look.fontFamily, look.fontWeight)
        val tf = FontCatalog.typeface(context, face)
        val pattern = (if (prefs.clock24h) "HH:mm" else "h:mm") + if (prefs.clockSeconds) ":ss" else ""
        val showDate = prefs.clockDatePosition != 2 && h >= 70f

        val p = Paint().apply { typeface = tf; textSize = 100f }
        val sample = if (prefs.clockSeconds) "00:00:00" else "00:00"
        val widthAt100 = p.measureText(sample)
        val fm = p.fontMetrics
        val heightAt100 = fm.descent - fm.ascent

        val dateSize = (min(15f, h * 0.11f) * look.textScale).coerceIn(9f, 26f)
        val dateSpace = if (showDate) dateSize * 1.5f else 0f
        val byWidth = (w - SIDE_PADDING * 2) / widthAt100 * 100f
        val byHeight = (h - 18f - dateSpace) / heightAt100 * 100f
        val timeSize = (min(byWidth, byHeight) * look.textScale).coerceIn(12f, 220f)

        val glass = look.textMode == TextMode.GLASS
        val base = if (glass) Color.WHITE else look.textColor
        return DigitalSpec(
            face = face,
            timePattern = pattern,
            datePattern = DateFormat.getBestDateTimePattern(Locale.getDefault(), "EEEEdMMMM"),
            timeSize = timeSize,
            dateSize = dateSize,
            dateTop = showDate && prefs.clockDatePosition == 0,
            dateBottom = showDate && prefs.clockDatePosition == 1,
            alignStart = prefs.clockAlign == 1,
            timeColor = GlassRenderer.fade(base, if (glass) 0.86f else 1f),
            dateColor = GlassRenderer.fade(base, if (glass) 0.78f else 0.8f),
        )
    }

    /** Fondo del widget real: el cristal y, si es analógico, la esfera. Las manecillas y los números del reloj digital los pone Android encima. */
    fun widgetBackground(context: Context, prefs: Prefs, w: Float, h: Float): Bitmap {
        val f = GlassRenderer.frame(context, w, h)
        GlassRenderer.drawBackground(f, prefs.glassStyle())
        if (prefs.clockStyle == 1) drawDial(context, f, prefs)
        return f.bitmap
    }

    /** Vista previa completa (con la hora dibujada) para la app. */
    fun preview(context: Context, prefs: Prefs, w: Float, h: Float, now: Long): Bitmap {
        val f = GlassRenderer.frame(context, w, h)
        GlassRenderer.drawBackground(f, prefs.glassStyle())
        if (prefs.clockStyle == 1) {
            val (cx, cy, d) = drawDial(context, f, prefs)
            drawHands(f, prefs, cx, cy, d, now)
        } else {
            drawDigital(context, f, prefs, now)
        }
        return f.bitmap
    }

    private fun drawDigital(context: Context, f: Frame, prefs: Prefs, now: Long) {
        val spec = digitalSpec(context, prefs, f.widthDp, f.heightDp)
        val ink = Ink.of(context, prefs.clock)
        val painter = Painter(f.canvas, ink)
        val timeTf = FontCatalog.typeface(context, spec.face)
        val dateTf = if (spec.face.systemName != null) FontCatalog.typeface(context, "system", 500) else FontCatalog.ui(context, 600)
        val date = Date(now)
        val time = DateFormat.format(spec.timePattern, date).toString()
        val dateText = DateFormat.format(spec.datePattern, date).toString()

        val tp = Paint().apply { typeface = timeTf; textSize = spec.timeSize }
        val tfm = tp.fontMetrics
        val timeH = tfm.descent - tfm.ascent
        val dp = Paint().apply { typeface = dateTf; textSize = spec.dateSize }
        val dfm = dp.fontMetrics
        val dateH = dfm.descent - dfm.ascent
        val total = timeH + (if (spec.dateTop || spec.dateBottom) dateH else 0f)
        var y = (f.heightDp - total) / 2f

        val align = if (spec.alignStart) Align.LEFT else Align.CENTER
        val x = if (spec.alignStart) SIDE_PADDING else f.widthDp / 2f
        val unscale = 1f / ink.scale // las medidas ya incluyen el tamaño elegido
        if (spec.dateTop) {
            painter.text(dateText, x, y - dfm.ascent, dateTf, spec.dateSize * unscale, align, color = spec.dateColor)
            y += dateH
        }
        painter.text(time, x, y - tfm.ascent, timeTf, spec.timeSize * unscale, align, color = spec.timeColor)
        y += timeH
        if (spec.dateBottom) {
            painter.text(dateText, x, y - dfm.ascent, dateTf, spec.dateSize * unscale, align, color = spec.dateColor)
        }
    }

    /** Dibuja la esfera y devuelve (centroX, centroY, diámetro). Debe coincidir con dónde Android pone las manecillas. */
    private fun drawDial(context: Context, f: Frame, prefs: Prefs): Triple<Float, Float, Float> {
        val c = f.canvas
        val w = f.widthDp
        val h = f.heightDp
        val d = min(200f, min(w, h) - ANALOG_PADDING * 2)
        val r = d / 2f
        val cx = w / 2f
        val cy = h / 2f
        val ink = Ink.of(context, prefs.clock)
        val painter = Painter(c, ink)

        val markColor: Int?
        when (prefs.clockDial) {
            1 -> {
                c.drawCircle(cx, cy, r, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xF2FFFFFF.toInt() })
                markColor = 0xFF1C1C1E.toInt()
            }
            2 -> {
                c.drawCircle(cx, cy, r, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xEB1C1C1E.toInt() })
                markColor = Color.WHITE
            }
            else -> {
                c.drawCircle(cx, cy, r, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0x14FFFFFF })
                c.drawCircle(cx, cy, r - 0.5f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    strokeWidth = 1f
                    shader = LinearGradient(cx, cy - r, cx, cy + r, 0x99FFFFFF.toInt(), 0x14FFFFFF, Shader.TileMode.CLAMP)
                })
                markColor = null
            }
        }

        val tickColor = markColor ?: painter.shapeColor()
        val minor = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = GlassRenderer.fade(tickColor, 0.45f); strokeWidth = r * 0.012f; strokeCap = Paint.Cap.ROUND
        }
        val major = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = tickColor; strokeWidth = r * 0.03f; strokeCap = Paint.Cap.ROUND
        }
        for (i in 0 until 60) {
            val a = Math.toRadians(i * 6.0 - 90)
            val isHour = i % 5 == 0
            val r1 = r * (if (isHour) 0.86f else 0.9f)
            val r2 = r * 0.94f
            c.drawLine(
                cx + (cos(a) * r1).toFloat(), cy + (sin(a) * r1).toFloat(),
                cx + (cos(a) * r2).toFloat(), cy + (sin(a) * r2).toFloat(),
                if (isHour) major else minor,
            )
        }
        val numSize = r * 0.21f / ink.scale
        val fm = painter.paintFor(ink.display, numSize).fontMetrics
        val mid = -(fm.ascent + fm.descent) / 2f
        for (n in 1..12) {
            val a = Math.toRadians(n * 30.0 - 90)
            val nx = cx + (cos(a) * r * 0.7f).toFloat()
            val ny = cy + (sin(a) * r * 0.7f).toFloat()
            painter.text(n.toString(), nx, ny + mid, ink.display, numSize, Align.CENTER, color = markColor)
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
        val hour = (cal.get(Calendar.HOUR) + min / 60f)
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
