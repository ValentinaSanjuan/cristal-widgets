package com.cristal.widgets.render

import android.graphics.Matrix
import android.graphics.Path
import android.graphics.RectF
import com.cristal.widgets.data.WeatherCodes
import com.cristal.widgets.data.WeatherCodes.Kind
import kotlin.math.atan2
import kotlin.math.hypot

/**
 * Iconos sobrios al estilo de SF Symbols. Cada icono es una forma que se pinta
 * con el mismo estilo que el texto (cristal o color); con "iconos a color" usan
 * una paleta discreta. Todo en dp.
 */
object Icons {

    private const val SUN = 0xFFFFCC33.toInt()
    private const val MOON = 0xFFE5E5EA.toInt()
    private const val CLOUD = 0xFFF2F2F7.toInt()
    private const val RAIN = 0xFF7DCFFF.toInt()
    private const val BOLT = 0xFFFFD60A.toInt()

    // ---------- Formas básicas ----------

    private fun circle(cx: Float, cy: Float, r: Float) = Path().apply { addCircle(cx, cy, r, Path.Direction.CW) }

    /** Cápsula (línea con puntas redondas) de (x1,y1) a (x2,y2). */
    private fun capsule(x1: Float, y1: Float, x2: Float, y2: Float, w: Float): Path {
        val len = hypot(x2 - x1, y2 - y1)
        val p = Path().apply { addRoundRect(RectF(-w / 2f, -w / 2f, len + w / 2f, w / 2f), w / 2f, w / 2f, Path.Direction.CW) }
        val m = Matrix()
        m.setRotate(Math.toDegrees(atan2((y2 - y1).toDouble(), (x2 - x1).toDouble())).toFloat())
        m.postTranslate(x1, y1)
        p.transform(m)
        return p
    }

    private fun union(a: Path, b: Path): Path = Path(a).apply { op(b, Path.Op.UNION) }
    private fun minus(a: Path, b: Path): Path = Path(a).apply { op(b, Path.Op.DIFFERENCE) }

    /** Copia agrandada desde su centro: sirve para dejar un hueco entre formas que se tocan. */
    private fun grown(p: Path, f: Float): Path {
        val b = RectF()
        p.computeBounds(b, true)
        return Path(p).apply { transform(Matrix().apply { setScale(f, f, b.centerX(), b.centerY()) }) }
    }

    fun sun(cx: Float, cy: Float, d: Float): Path {
        var p = circle(cx, cy, d * 0.22f)
        for (i in 0 until 8) {
            val a = Math.toRadians(i * 45.0)
            val c = Math.cos(a).toFloat()
            val s = Math.sin(a).toFloat()
            p = union(p, capsule(cx + c * d * 0.34f, cy + s * d * 0.34f, cx + c * d * 0.44f, cy + s * d * 0.44f, d * 0.075f))
        }
        return p
    }

    fun moon(cx: Float, cy: Float, d: Float): Path =
        minus(circle(cx, cy, d * 0.38f), circle(cx + d * 0.2f, cy - d * 0.16f, d * 0.31f))

    /** Nube de ancho [w] centrada en (cx, cy), con la base plana. */
    fun cloud(cx: Float, cy: Float, w: Float): Path {
        val h = w * 0.62f
        val left = cx - w / 2f
        val bottom = cy + h / 2f
        var p = Path().apply {
            addRoundRect(RectF(left + w * 0.06f, bottom - h * 0.52f, left + w * 0.94f, bottom), h * 0.26f, h * 0.26f, Path.Direction.CW)
        }
        p = union(p, circle(left + w * 0.3f, bottom - h * 0.5f, w * 0.19f))
        p = union(p, circle(left + w * 0.56f, bottom - h * 0.62f, w * 0.27f))
        p = union(p, circle(left + w * 0.78f, bottom - h * 0.42f, w * 0.17f))
        return p
    }

    fun bolt(cx: Float, cy: Float, h: Float): Path = Path().apply {
        val w = h * 0.6f
        moveTo(cx + w * 0.14f, cy - h / 2f)
        lineTo(cx - w * 0.42f, cy + h * 0.07f)
        lineTo(cx - w * 0.02f, cy + h * 0.07f)
        lineTo(cx - w * 0.16f, cy + h / 2f)
        lineTo(cx + w * 0.42f, cy - h * 0.09f)
        lineTo(cx + w * 0.02f, cy - h * 0.09f)
        close()
    }

    private fun drop(cx: Float, cy: Float, r: Float): Path {
        val p = circle(cx, cy, r)
        val tip = Path().apply {
            moveTo(cx - r * 0.98f, cy - r * 0.2f)
            lineTo(cx + r * 0.35f, cy - r * 2.3f)
            lineTo(cx + r * 0.98f, cy - r * 0.05f)
            close()
        }
        return union(p, tip)
    }

    private fun flake(cx: Float, cy: Float, r: Float): Path {
        var p = Path()
        for (i in 0 until 3) {
            val a = Math.toRadians(i * 60.0 + 90)
            val c = Math.cos(a).toFloat() * r
            val s = Math.sin(a).toFloat() * r
            p = union(p, capsule(cx - c, cy - s, cx + c, cy + s, r * 0.32f))
        }
        return p
    }

    // ---------- Iconos compuestos ----------

    /** Icono del clima centrado en (cx, cy) dentro de un cuadrado de lado [size]. */
    fun weather(pt: Painter, code: Int, isDay: Boolean, cx: Float, cy: Float, size: Float) {
        val s = size
        val colored = pt.ink.colorIcons
        fun draw(p: Path, c: Int, alpha: Float = 1f) {
            if (colored) pt.shape(p, alpha, color = c) else pt.shape(p, alpha)
        }
        when (WeatherCodes.kind(code)) {
            Kind.CLEAR -> if (isDay) draw(sun(cx, cy, s), SUN) else draw(moon(cx, cy, s * 0.95f), MOON)
            Kind.PARTLY -> {
                val front = cloud(cx + s * 0.08f, cy + s * 0.12f, s * 0.8f)
                val behind = if (isDay) sun(cx - s * 0.17f, cy - s * 0.15f, s * 0.62f)
                else moon(cx - s * 0.15f, cy - s * 0.15f, s * 0.6f)
                draw(minus(behind, grown(front, 1.16f)), if (isDay) SUN else MOON)
                draw(front, CLOUD)
            }
            Kind.CLOUDY -> {
                val front = cloud(cx - s * 0.06f, cy + s * 0.1f, s * 0.84f)
                val back = cloud(cx + s * 0.18f, cy - s * 0.14f, s * 0.6f)
                draw(minus(back, grown(front, 1.14f)), CLOUD, 0.55f)
                draw(front, CLOUD)
            }
            Kind.FOG -> {
                draw(cloud(cx, cy - s * 0.14f, s * 0.8f), CLOUD)
                draw(capsule(cx - s * 0.36f, cy + s * 0.24f, cx + s * 0.28f, cy + s * 0.24f, s * 0.07f), CLOUD, 0.7f)
                draw(capsule(cx - s * 0.24f, cy + s * 0.38f, cx + s * 0.38f, cy + s * 0.38f, s * 0.07f), CLOUD, 0.7f)
            }
            Kind.DRIZZLE, Kind.RAIN -> {
                draw(cloud(cx, cy - s * 0.14f, s * 0.84f), CLOUD)
                val n = if (WeatherCodes.kind(code) == Kind.RAIN) 3 else 2
                for (i in 0 until n) {
                    val x = cx - s * 0.2f + i * s * 0.2f + if (n == 2) s * 0.1f else 0f
                    draw(drop(x, cy + s * 0.36f, s * 0.055f), RAIN)
                }
            }
            Kind.SNOW -> {
                draw(cloud(cx, cy - s * 0.14f, s * 0.84f), CLOUD)
                for (i in 0 until 3) {
                    val x = cx - s * 0.2f + i * s * 0.2f
                    draw(flake(x, cy + s * 0.3f + (i % 2) * s * 0.08f, s * 0.07f), CLOUD)
                }
            }
            Kind.STORM -> {
                val b = bolt(cx + s * 0.02f, cy + s * 0.25f, s * 0.44f)
                draw(minus(cloud(cx, cy - s * 0.14f, s * 0.84f), grown(b, 1.25f)), CLOUD)
                draw(b, BOLT)
            }
        }
    }

    /** Silueta de teléfono (contorno). */
    fun phone(pt: Painter, cx: Float, cy: Float, h: Float, alpha: Float = 1f) {
        val w = h * 0.52f
        val t = h * 0.085f
        val outer = Path().apply { addRoundRect(RectF(cx - w / 2f, cy - h / 2f, cx + w / 2f, cy + h / 2f), w * 0.28f, w * 0.28f, Path.Direction.CW) }
        val inner = Path().apply { addRoundRect(RectF(cx - w / 2f + t, cy - h / 2f + t, cx + w / 2f - t, cy + h / 2f - t), w * 0.2f, w * 0.2f, Path.Direction.CW) }
        val notch = Path().apply {
            addRoundRect(RectF(cx - w * 0.14f, cy - h / 2f + t * 1.8f, cx + w * 0.14f, cy - h / 2f + t * 2.5f), h, h, Path.Direction.CW)
        }
        pt.shape(union(minus(outer, inner), notch), alpha)
    }

    fun boltShape(pt: Painter, cx: Float, cy: Float, h: Float, color: Int?) {
        pt.shape(bolt(cx, cy, h), color = color)
    }

    /** Círculo de recordatorio: aro vacío o relleno con ✓ calado. */
    fun checkCircle(pt: Painter, cx: Float, cy: Float, d: Float, done: Boolean, accent: Int) {
        if (done) {
            val check = Path().apply {
                op(capsule(cx - d * 0.21f, cy + d * 0.01f, cx - d * 0.05f, cy + d * 0.17f, d * 0.12f), Path.Op.UNION)
                op(capsule(cx - d * 0.05f, cy + d * 0.17f, cx + d * 0.23f, cy - d * 0.15f, d * 0.12f), Path.Op.UNION)
            }
            pt.shape(minus(circle(cx, cy, d / 2f), check), color = accent)
        } else {
            pt.shape(minus(circle(cx, cy, d / 2f), circle(cx, cy, d / 2f - d * 0.09f)), alpha = 0.5f)
        }
    }

    /** Botón + calado dentro de un círculo. */
    fun plusCircle(pt: Painter, cx: Float, cy: Float, d: Float, color: Int?) {
        val plus = union(
            capsule(cx - d * 0.2f, cy, cx + d * 0.2f, cy, d * 0.11f),
            capsule(cx, cy - d * 0.2f, cx, cy + d * 0.2f, d * 0.11f),
        )
        pt.shape(minus(circle(cx, cy, d / 2f), plus), color = color)
    }

    /** Pequeña ✕ para borrar. */
    fun cross(pt: Painter, cx: Float, cy: Float, d: Float, alpha: Float) {
        val r = d * 0.32f
        pt.shape(
            union(capsule(cx - r, cy - r, cx + r, cy + r, d * 0.12f), capsule(cx - r, cy + r, cx + r, cy - r, d * 0.12f)),
            alpha,
        )
    }
}
