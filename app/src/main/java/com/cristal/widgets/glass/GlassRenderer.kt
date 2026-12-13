package com.cristal.widgets.glass

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sqrt

/** Aspecto del cristal de fondo. Lo comparten todos los widgets. */
data class GlassStyle(
    val tint: Int,
    val opacity: Float,
    val borderOpacity: Float,
    val sheen: Float,
    val cornerRadiusDp: Float,
)

/** Un lienzo del tamaño del widget. Se dibuja en dp: [scale] convierte a píxeles. */
class Frame(val bitmap: Bitmap, val canvas: Canvas, val scale: Float, val widthDp: Float, val heightDp: Float)

/**
 * Dibuja el fondo "liquid glass".
 *
 * Android no permite que un widget desenfoque el fondo de pantalla que tiene detrás,
 * así que el efecto se construye con capas: cuerpo translúcido, reflejo diagonal,
 * luz superior, sombra interior y un borde que brilla más en las esquinas.
 */
object GlassRenderer {

    private const val MAX_PIXELS = 1_000_000f

    fun frame(context: Context, widthDp: Float, heightDp: Float, maxScale: Float = 4f): Frame {
        val wDp = widthDp.coerceAtLeast(20f)
        val hDp = heightDp.coerceAtLeast(20f)
        var scale = context.resources.displayMetrics.density.coerceAtMost(maxScale)
        if (wDp * hDp * scale * scale > MAX_PIXELS) scale = sqrt(MAX_PIXELS / (wDp * hDp))
        val w = (wDp * scale).roundToInt().coerceAtLeast(1)
        val h = (hDp * scale).roundToInt().coerceAtLeast(1)
        val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        canvas.scale(scale, scale) // A partir de aquí, todo en dp.
        return Frame(bitmap, canvas, scale, wDp, hDp)
    }

    /**
     * @param sky si no es null, dos colores (arriba, abajo) que se pintan debajo del cristal.
     */
    fun drawBackground(f: Frame, s: GlassStyle, sky: IntArray? = null) {
        val canvas = f.canvas
        val w = f.widthDp
        val h = f.heightDp
        val stroke = 1.1f
        val rect = RectF(stroke / 2f, stroke / 2f, w - stroke / 2f, h - stroke / 2f)
        val radius = min(s.cornerRadiusDp, min(rect.width(), rect.height()) / 2f)
        val shape = Path().apply { addRoundRect(rect, radius, radius, Path.Direction.CW) }

        // 0. Cielo (clima)
        if (sky != null) {
            val p = Paint(Paint.ANTI_ALIAS_FLAG)
            p.shader = LinearGradient(0f, 0f, 0f, h, sky[0], sky[1], Shader.TileMode.CLAMP)
            canvas.drawPath(shape, p)
        }

        // 1. Cuerpo translúcido
        val body = Paint(Paint.ANTI_ALIAS_FLAG)
        body.color = withAlpha(s.tint, s.opacity)
        canvas.drawPath(shape, body)

        canvas.save()
        canvas.clipPath(shape)
        if (s.sheen > 0f) {
            // 2. Reflejo diagonal
            val sheen = Paint(Paint.ANTI_ALIAS_FLAG)
            sheen.shader = LinearGradient(
                0f, 0f, w * 0.55f, h,
                intArrayOf(white(0.26f * s.sheen), white(0.05f * s.sheen), Color.TRANSPARENT),
                floatArrayOf(0f, 0.5f, 1f),
                Shader.TileMode.CLAMP,
            )
            canvas.drawRect(0f, 0f, w, h, sheen)

            // 3. Luz que entra por arriba
            val glow = Paint(Paint.ANTI_ALIAS_FLAG)
            glow.shader = RadialGradient(
                w * 0.25f, -h * 0.15f, max(w, h) * 0.75f,
                intArrayOf(white(0.20f * s.sheen), Color.TRANSPARENT),
                null,
                Shader.TileMode.CLAMP,
            )
            canvas.drawRect(0f, 0f, w, h, glow)
        }
        // 4. Sombra interior abajo: da volumen
        val shade = Paint(Paint.ANTI_ALIAS_FLAG)
        shade.shader = LinearGradient(
            0f, h * 0.55f, 0f, h,
            Color.TRANSPARENT,
            withAlpha(Color.BLACK, 0.06f + 0.14f * s.opacity),
            Shader.TileMode.CLAMP,
        )
        canvas.drawRect(0f, 0f, w, h, shade)
        canvas.restore()

        // 5. Borde refractivo
        if (s.borderOpacity > 0f) {
            val b = s.borderOpacity
            val rim = Paint(Paint.ANTI_ALIAS_FLAG)
            rim.style = Paint.Style.STROKE
            rim.strokeWidth = stroke
            rim.shader = LinearGradient(
                0f, 0f, w, h,
                intArrayOf(white(0.95f * b), white(0.22f * b), white(0.08f * b), white(0.50f * b)),
                floatArrayOf(0f, 0.35f, 0.65f, 1f),
                Shader.TileMode.CLAMP,
            )
            canvas.drawPath(shape, rim)

            val inset = stroke * 1.8f
            val innerRect = RectF(rect.left + inset, rect.top + inset, rect.right - inset, rect.bottom - inset)
            val innerRadius = max(0f, radius - inset)
            val inner = Paint(Paint.ANTI_ALIAS_FLAG)
            inner.style = Paint.Style.STROKE
            inner.strokeWidth = stroke * 0.8f
            inner.shader = LinearGradient(
                0f, 0f, 0f, h,
                intArrayOf(white(0.28f * b), Color.TRANSPARENT),
                floatArrayOf(0f, 0.4f),
                Shader.TileMode.CLAMP,
            )
            canvas.drawRoundRect(innerRect, innerRadius, innerRadius, inner)
        }
    }

    fun withAlpha(color: Int, alpha: Float): Int =
        (color and 0x00FFFFFF) or ((alpha.coerceIn(0f, 1f) * 255f).roundToInt() shl 24)

    /** Multiplica la transparencia que ya tiene el color. */
    fun fade(color: Int, alpha: Float): Int =
        withAlpha(color, (Color.alpha(color) / 255f) * alpha)

    private fun white(alpha: Float) = withAlpha(Color.WHITE, alpha)
}
