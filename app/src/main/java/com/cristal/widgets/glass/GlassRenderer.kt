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

/** Todo lo que define el aspecto del cristal. Lo edita el usuario en la app. */
data class GlassStyle(
    val tint: Int,
    val opacity: Float,
    val borderOpacity: Float,
    val sheen: Float,
    val cornerRadiusDp: Float,
    val textColor: Int,
    val textScale: Float,
)

/**
 * Dibuja el fondo "liquid glass" como imagen.
 *
 * Los widgets de Android no pueden desenfocar el fondo de pantalla que tienen detrás,
 * así que el efecto se construye con capas: cuerpo translúcido, reflejo diagonal,
 * luz superior, sombra interior y un borde que brilla más en las esquinas.
 */
object GlassRenderer {

    private const val MAX_PIXELS = 900_000f

    fun render(context: Context, widthDp: Float, heightDp: Float, s: GlassStyle): Bitmap {
        val wDp = widthDp.coerceAtLeast(24f)
        val hDp = heightDp.coerceAtLeast(24f)
        var scale = context.resources.displayMetrics.density
        if (wDp * hDp * scale * scale > MAX_PIXELS) scale = sqrt(MAX_PIXELS / (wDp * hDp))

        val w = (wDp * scale).roundToInt().coerceAtLeast(1)
        val h = (hDp * scale).roundToInt().coerceAtLeast(1)
        val wf = w.toFloat()
        val hf = h.toFloat()

        val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        val stroke = max(1f, 1.1f * scale)
        val rect = RectF(stroke / 2f, stroke / 2f, wf - stroke / 2f, hf - stroke / 2f)
        val radius = min(s.cornerRadiusDp * scale, min(rect.width(), rect.height()) / 2f)
        val shape = Path().apply { addRoundRect(rect, radius, radius, Path.Direction.CW) }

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
                0f, 0f, wf * 0.55f, hf,
                intArrayOf(white(0.30f * s.sheen), white(0.06f * s.sheen), Color.TRANSPARENT),
                floatArrayOf(0f, 0.5f, 1f),
                Shader.TileMode.CLAMP,
            )
            canvas.drawRect(0f, 0f, wf, hf, sheen)

            // 3. Luz que entra por arriba
            val glow = Paint(Paint.ANTI_ALIAS_FLAG)
            glow.shader = RadialGradient(
                wf * 0.25f, -hf * 0.15f, max(wf, hf) * 0.75f,
                intArrayOf(white(0.22f * s.sheen), Color.TRANSPARENT),
                null,
                Shader.TileMode.CLAMP,
            )
            canvas.drawRect(0f, 0f, wf, hf, glow)
        }

        // 4. Sombra interior abajo: da volumen
        val shade = Paint(Paint.ANTI_ALIAS_FLAG)
        shade.shader = LinearGradient(
            0f, hf * 0.55f, 0f, hf,
            Color.TRANSPARENT,
            withAlpha(Color.BLACK, 0.08f + 0.15f * s.opacity),
            Shader.TileMode.CLAMP,
        )
        canvas.drawRect(0f, 0f, wf, hf, shade)
        canvas.restore()

        // 5. Borde refractivo
        if (s.borderOpacity > 0f) {
            val b = s.borderOpacity
            val rim = Paint(Paint.ANTI_ALIAS_FLAG)
            rim.style = Paint.Style.STROKE
            rim.strokeWidth = stroke
            rim.shader = LinearGradient(
                0f, 0f, wf, hf,
                intArrayOf(white(0.95f * b), white(0.25f * b), white(0.10f * b), white(0.55f * b)),
                floatArrayOf(0f, 0.35f, 0.65f, 1f),
                Shader.TileMode.CLAMP,
            )
            canvas.drawPath(shape, rim)

            // Segundo filo interior, sólo arriba
            val inset = stroke * 1.8f
            val innerRect = RectF(rect.left + inset, rect.top + inset, rect.right - inset, rect.bottom - inset)
            val innerRadius = max(0f, radius - inset)
            val inner = Paint(Paint.ANTI_ALIAS_FLAG)
            inner.style = Paint.Style.STROKE
            inner.strokeWidth = stroke * 0.8f
            inner.shader = LinearGradient(
                0f, 0f, 0f, hf,
                intArrayOf(white(0.30f * b), Color.TRANSPARENT),
                floatArrayOf(0f, 0.4f),
                Shader.TileMode.CLAMP,
            )
            canvas.drawRoundRect(innerRect, innerRadius, innerRadius, inner)
        }
        return bitmap
    }

    fun withAlpha(color: Int, alpha: Float): Int =
        (color and 0x00FFFFFF) or ((alpha.coerceIn(0f, 1f) * 255f).roundToInt() shl 24)

    private fun white(alpha: Float) = withAlpha(Color.WHITE, alpha)
}
