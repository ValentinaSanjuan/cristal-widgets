package com.cristal.widgets.render

import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import com.cristal.widgets.data.WeatherCodes
import com.cristal.widgets.data.WeatherCodes.Kind
import kotlin.math.cos
import kotlin.math.sin

/** Iconos dibujados a mano, al estilo de los símbolos multicolor de iOS. Todo en dp. */
object Icons {

    private const val SUN = 0xFFFFD60A.toInt()
    private const val MOON = 0xFFF2F2F7.toInt()
    private const val CLOUD = 0xFFFFFFFF.toInt()
    private const val CLOUD_DARK = 0xFFD1D5DB.toInt()
    private const val RAIN = 0xFF5AC8FA.toInt()
    private const val BOLT = 0xFFFFD60A.toInt()

    private fun fill(color: Int) = Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = color }
    private fun line(color: Int, width: Float) = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        this.color = color
        style = Paint.Style.STROKE
        strokeWidth = width
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }

    /** Icono del clima centrado en (cx, cy) dentro de un cuadrado de lado [size]. */
    fun weather(c: Canvas, code: Int, isDay: Boolean, cx: Float, cy: Float, size: Float) {
        val s = size
        when (WeatherCodes.kind(code)) {
            Kind.CLEAR -> if (isDay) sun(c, cx, cy, s * 0.5f) else moon(c, cx, cy, s * 0.42f)
            Kind.PARTLY -> {
                if (isDay) sun(c, cx - s * 0.16f, cy - s * 0.14f, s * 0.36f)
                else moon(c, cx - s * 0.14f, cy - s * 0.14f, s * 0.3f)
                cloud(c, cx + s * 0.06f, cy + s * 0.1f, s * 0.72f, CLOUD)
            }
            Kind.CLOUDY -> {
                cloud(c, cx + s * 0.12f, cy - s * 0.1f, s * 0.6f, CLOUD_DARK)
                cloud(c, cx - s * 0.04f, cy + s * 0.06f, s * 0.8f, CLOUD)
            }
            Kind.FOG -> {
                cloud(c, cx, cy - s * 0.12f, s * 0.72f, CLOUD)
                val p = line(CLOUD_DARK, s * 0.07f)
                c.drawLine(cx - s * 0.36f, cy + s * 0.24f, cx + s * 0.3f, cy + s * 0.24f, p)
                c.drawLine(cx - s * 0.26f, cy + s * 0.38f, cx + s * 0.38f, cy + s * 0.38f, p)
            }
            Kind.DRIZZLE, Kind.RAIN -> {
                cloud(c, cx, cy - s * 0.12f, s * 0.8f, CLOUD)
                val p = line(RAIN, s * 0.07f)
                val n = if (WeatherCodes.kind(code) == Kind.RAIN) 3 else 2
                for (i in 0 until n) {
                    val x = cx - s * 0.2f + i * s * 0.2f + (if (n == 2) s * 0.1f else 0f)
                    c.drawLine(x, cy + s * 0.2f, x - s * 0.07f, cy + s * 0.4f, p)
                }
            }
            Kind.SNOW -> {
                cloud(c, cx, cy - s * 0.12f, s * 0.8f, CLOUD)
                val p = fill(CLOUD)
                for (i in 0 until 3) {
                    val x = cx - s * 0.2f + i * s * 0.2f
                    c.drawCircle(x, cy + s * 0.27f + (i % 2) * s * 0.1f, s * 0.05f, p)
                }
            }
            Kind.STORM -> {
                cloud(c, cx, cy - s * 0.14f, s * 0.8f, CLOUD_DARK)
                bolt(c, cx + s * 0.02f, cy + s * 0.26f, s * 0.42f, BOLT)
            }
        }
    }

    fun sun(c: Canvas, cx: Float, cy: Float, d: Float) {
        c.drawCircle(cx, cy, d * 0.42f, fill(SUN))
        val p = line(SUN, d * 0.09f)
        for (i in 0 until 8) {
            val a = Math.toRadians(i * 45.0)
            val r1 = d * 0.62f
            val r2 = d * 0.8f
            c.drawLine(
                cx + (cos(a) * r1).toFloat(), cy + (sin(a) * r1).toFloat(),
                cx + (cos(a) * r2).toFloat(), cy + (sin(a) * r2).toFloat(), p,
            )
        }
    }

    fun moon(c: Canvas, cx: Float, cy: Float, d: Float) {
        val outer = Path().apply { addCircle(cx, cy, d * 0.6f, Path.Direction.CW) }
        val cut = Path().apply { addCircle(cx + d * 0.32f, cy - d * 0.26f, d * 0.5f, Path.Direction.CW) }
        outer.op(cut, Path.Op.DIFFERENCE)
        c.drawPath(outer, fill(MOON))
    }

    /** Nube de ancho [w] centrada en (cx, cy). */
    fun cloud(c: Canvas, cx: Float, cy: Float, w: Float, color: Int) {
        val h = w * 0.58f
        val left = cx - w / 2f
        val bottom = cy + h / 2f
        val path = Path()
        path.addRoundRect(RectF(left, bottom - h * 0.5f, left + w, bottom), h * 0.25f, h * 0.25f, Path.Direction.CW)
        path.op(Path().apply { addCircle(left + w * 0.32f, bottom - h * 0.48f, h * 0.32f, Path.Direction.CW) }, Path.Op.UNION)
        path.op(Path().apply { addCircle(left + w * 0.6f, bottom - h * 0.58f, h * 0.42f, Path.Direction.CW) }, Path.Op.UNION)
        c.drawPath(path, fill(color))
    }

    fun bolt(c: Canvas, cx: Float, cy: Float, h: Float, color: Int) {
        val w = h * 0.62f
        val p = Path().apply {
            moveTo(cx + w * 0.12f, cy - h / 2f)
            lineTo(cx - w * 0.45f, cy + h * 0.06f)
            lineTo(cx - w * 0.02f, cy + h * 0.06f)
            lineTo(cx - w * 0.14f, cy + h / 2f)
            lineTo(cx + w * 0.45f, cy - h * 0.08f)
            lineTo(cx + w * 0.02f, cy - h * 0.08f)
            close()
        }
        c.drawPath(p, fill(color))
    }

    /** Silueta de teléfono (contorno) centrada en (cx, cy). */
    fun phone(c: Canvas, cx: Float, cy: Float, h: Float, color: Int) {
        val w = h * 0.52f
        val r = RectF(cx - w / 2f, cy - h / 2f, cx + w / 2f, cy + h / 2f)
        val p = line(color, h * 0.085f)
        c.drawRoundRect(r, w * 0.26f, w * 0.26f, p)
        val notch = fill(color)
        c.drawRoundRect(RectF(cx - w * 0.16f, r.top + h * 0.1f, cx + w * 0.16f, r.top + h * 0.15f), h, h, notch)
    }

    /** Círculo de recordatorio: vacío o marcado con ✓. */
    fun checkCircle(c: Canvas, cx: Float, cy: Float, d: Float, done: Boolean, accent: Int, outline: Int) {
        if (done) {
            c.drawCircle(cx, cy, d / 2f, fill(accent))
            val p = line(0xFFFFFFFF.toInt(), d * 0.12f)
            val path = Path().apply {
                moveTo(cx - d * 0.22f, cy + d * 0.01f)
                lineTo(cx - d * 0.05f, cy + d * 0.18f)
                lineTo(cx + d * 0.24f, cy - d * 0.16f)
            }
            c.drawPath(path, p)
        } else {
            c.drawCircle(cx, cy, d / 2f - d * 0.05f, line(outline, d * 0.09f))
        }
    }

    /** Signo + dentro de un círculo. */
    fun plusCircle(c: Canvas, cx: Float, cy: Float, d: Float, color: Int) {
        c.drawCircle(cx, cy, d / 2f, fill(color))
        val p = line(0xFFFFFFFF.toInt(), d * 0.12f)
        c.drawLine(cx - d * 0.22f, cy, cx + d * 0.22f, cy, p)
        c.drawLine(cx, cy - d * 0.22f, cx, cy + d * 0.22f, p)
    }
}
