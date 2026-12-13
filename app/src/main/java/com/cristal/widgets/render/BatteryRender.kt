package com.cristal.widgets.render

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import com.cristal.widgets.data.BatteryInfo
import com.cristal.widgets.data.Prefs
import com.cristal.widgets.glass.GlassRenderer
import kotlin.math.min

object BatteryRender {

    private const val P = 16f
    const val GREEN = 0xFF34C759.toInt()
    const val YELLOW = 0xFFFFD60A.toInt()
    const val RED = 0xFFFF453A.toInt()

    fun render(context: Context, prefs: Prefs, w: Float, h: Float, info: BatteryInfo): Bitmap {
        val f = GlassRenderer.frame(context, w, h)
        drawBackdrop(f, prefs, prefs.battery)
        val ink = Ink.of(context, prefs.battery)
        val pt = Painter(f.canvas, ink)

        // Sobrio por defecto: el anillo usa el estilo del texto; sólo se pinta de rojo con poca carga.
        val levelColor: Int? = when {
            info.level <= 20 && !info.charging -> RED
            !prefs.batteryLevelColors -> null
            info.powerSave -> YELLOW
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
            ring(pt, cx, cy, d, info, levelColor)
            val x = P + d + 18f
            val maxW = w - x - P
            val big = min(44f, h * 0.3f)
            pt.text("Este teléfono", x, cy - big * 0.55f, ink.label(600), 15f, alpha = 0.85f, maxWidth = maxW)
            pt.text(percent, x - 1f, cy + big * 0.42f, ink.display, big, maxWidth = maxW)
            pt.text(status, x, cy + big * 0.42f + 22f, ink.label(500), 13f, alpha = 0.6f, maxWidth = maxW)
        } else {
            // ---- Pequeño: anillo centrado y porcentaje abajo ----
            val textSize = (min(w, h) * 0.13f).coerceIn(14f, 30f)
            val d = (min(w - 2 * P, h - 2 * P - textSize * 1.4f)).coerceAtLeast(30f)
            val cx = w / 2f
            val cy = P + d / 2f
            ring(pt, cx, cy, d, info, levelColor)
            pt.text(percent, cx, h - P - 1f, ink.display, textSize, Align.CENTER)
        }
        return f.bitmap
    }

    private fun ring(pt: Painter, cx: Float, cy: Float, d: Float, info: BatteryInfo, color: Int?) {
        val stroke = d * 0.085f
        val r = d / 2f - stroke / 2f
        val oval = RectF(cx - r, cy - r, cx + r, cy + r)
        val track = Path().apply {
            addCircle(cx, cy, r + stroke / 2f, Path.Direction.CW)
            op(Path().apply { addCircle(cx, cy, r - stroke / 2f, Path.Direction.CW) }, Path.Op.DIFFERENCE)
        }
        pt.shape(track, alpha = 0.16f)

        // El arco se convierte en forma para pintarlo con cristal o color.
        val arc = Path().apply { addArc(oval, -90f, 360f * info.level.coerceAtLeast(1) / 100f) }
        val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE; strokeWidth = stroke; strokeCap = Paint.Cap.ROUND
        }
        val arcShape = Path()
        strokePaint.getFillPath(arc, arcShape)
        pt.shape(arcShape, color = color)

        Icons.phone(pt, cx, cy, d * 0.34f, alpha = 0.9f)
        if (info.charging) {
            Icons.boltShape(pt, cx + d * 0.17f, cy + d * 0.14f, d * 0.2f, color ?: GREEN)
        }
    }
}
