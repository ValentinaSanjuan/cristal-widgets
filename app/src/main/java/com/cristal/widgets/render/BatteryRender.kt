package com.cristal.widgets.render

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Paint
import android.graphics.RectF
import com.cristal.widgets.data.BatteryInfo
import com.cristal.widgets.data.Prefs
import com.cristal.widgets.glass.GlassRenderer
import kotlin.math.min

object BatteryRender {

    private const val P = 16f
    const val GREEN = 0xFF30D158.toInt()
    const val YELLOW = 0xFFFFD60A.toInt()
    const val RED = 0xFFFF453A.toInt()

    fun render(context: Context, prefs: Prefs, w: Float, h: Float, info: BatteryInfo): Bitmap {
        val f = GlassRenderer.frame(context, w, h)
        GlassRenderer.drawBackground(f, prefs.glassStyle())
        val ink = Ink.of(context, prefs.battery)
        val pt = Painter(f.canvas, ink)

        val levelColor = when {
            !prefs.batteryLevelColors -> pt.shapeColor()
            info.powerSave -> YELLOW
            info.level <= 20 && !info.charging -> RED
            else -> GREEN
        }
        val status = when {
            info.charging && info.level >= 100 -> "Cargada"
            info.charging -> "Cargando"
            info.powerSave -> "Ahorro de energía"
            else -> "Batería"
        }
        val percent = "${info.level}%"

        if (w >= h * 1.6f) {
            // ---- Mediano: anillo a la izquierda, datos a la derecha ----
            val d = (h - 2 * P).coerceAtMost(130f)
            val cx = P + d / 2f
            val cy = h / 2f
            ring(f.canvas, pt, cx, cy, d, info, levelColor)
            val x = P + d + 18f
            val maxW = w - x - P
            val big = min(44f, h * 0.3f)
            pt.text("Este teléfono", x, cy - big * 0.55f, ink.label(600), 15f, maxWidth = maxW)
            pt.text(percent, x - 1f, cy + big * 0.42f, ink.display, big, maxWidth = maxW)
            pt.text(status, x, cy + big * 0.42f + 22f, ink.label(500), 13f, alpha = 0.7f, maxWidth = maxW)
        } else {
            // ---- Pequeño: anillo centrado y porcentaje abajo ----
            val textSize = (min(w, h) * 0.13f).coerceIn(14f, 30f)
            val d = (min(w - 2 * P, h - 2 * P - textSize * 1.4f)).coerceAtLeast(30f)
            val cx = w / 2f
            val cy = P + d / 2f
            ring(f.canvas, pt, cx, cy, d, info, levelColor)
            pt.text(percent, cx, h - P - 1f, ink.display, textSize, Align.CENTER)
        }
        return f.bitmap
    }

    private fun ring(c: android.graphics.Canvas, pt: Painter, cx: Float, cy: Float, d: Float, info: BatteryInfo, color: Int) {
        val stroke = d * 0.1f
        val r = d / 2f - stroke / 2f
        val oval = RectF(cx - r, cy - r, cx + r, cy + r)
        c.drawOval(oval, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE; strokeWidth = stroke; this.color = pt.shapeColor(0.18f)
        })
        c.drawArc(oval, -90f, 360f * info.level / 100f, false, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE; strokeWidth = stroke; strokeCap = Paint.Cap.ROUND; this.color = color
        })
        Icons.phone(c, cx, cy, d * 0.36f, pt.shapeColor())
        if (info.charging) {
            // Rayo sobre el anillo, como en iOS
            val bx = cx + r * 0.71f
            val by = cy - r * 0.71f
            c.drawCircle(bx, by, d * 0.12f, Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = GlassRenderer.withAlpha(0xFF1C1C1E.toInt(), 0.85f) })
            Icons.bolt(c, bx, by, d * 0.16f, color)
        }
    }
}
