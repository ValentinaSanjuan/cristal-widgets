package com.cristal.widgets.render

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import com.cristal.widgets.data.PhotoStore
import com.cristal.widgets.data.Prefs
import com.cristal.widgets.glass.GlassRenderer
import java.io.File
import kotlin.math.max
import kotlin.math.min

object PhotoRender {

    /** Foto recortada al tamaño del widget, con esquinas redondeadas y un marco de cristal opcional. */
    fun render(context: Context, prefs: Prefs, w: Float, h: Float, file: File?): Bitmap {
        val f = GlassRenderer.frame(context, w, h)
        val c = f.canvas
        val photo = file?.let { PhotoStore.decode(it, (max(w, h) * f.scale).toInt()) }

        if (photo == null) {
            GlassRenderer.drawBackground(f, prefs.glassStyle())
            val pt = Painter(c, Ink.of(context, prefs.photo))
            val cx = w / 2f
            val cy = h / 2f - 10f
            // Icono de foto: marco con montaña y sol
            val frame = Path().apply {
                addRoundRect(RectF(cx - 18f, cy - 14f, cx + 18f, cy + 14f), 5f, 5f, Path.Direction.CW)
                op(Path().apply { addRoundRect(RectF(cx - 15f, cy - 11f, cx + 15f, cy + 11f), 3f, 3f, Path.Direction.CW) }, Path.Op.DIFFERENCE)
            }
            val hill = Path().apply {
                moveTo(cx - 15f, cy + 11f); lineTo(cx - 5f, cy - 1f); lineTo(cx + 3f, cy + 7f)
                lineTo(cx + 8f, cy + 2f); lineTo(cx + 15f, cy + 11f); close()
                addCircle(cx + 7f, cy - 5f, 3f, Path.Direction.CW)
            }
            pt.shape(frame)
            pt.shape(hill, alpha = 0.8f)
            pt.text("Elige fotos en la app", cx, cy + 36f, pt.ink.label(600), 12f, Align.CENTER, alpha = 0.8f, maxWidth = w - 24f)
            return f.bitmap
        }

        val radius = min(prefs.cornerRadius, min(w, h) / 2f)
        val clip = Path().apply { addRoundRect(RectF(0f, 0f, w, h), radius, radius, Path.Direction.CW) }
        c.save()
        c.clipPath(clip)
        // Recorte centrado (como "center crop")
        val scale = max(w / photo.width, h / photo.height)
        val dw = photo.width * scale
        val dh = photo.height * scale
        val dst = RectF((w - dw) / 2f, (h - dh) / 2f, (w + dw) / 2f, (h + dh) / 2f)
        c.drawBitmap(photo, Rect(0, 0, photo.width, photo.height), dst, Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG))

        if (prefs.photoFrame) {
            // Brillo de cristal encima de la foto
            val sheen = Paint(Paint.ANTI_ALIAS_FLAG)
            sheen.shader = LinearGradient(
                0f, 0f, w * 0.6f, h,
                intArrayOf(GlassRenderer.withAlpha(Color.WHITE, 0.22f), Color.TRANSPARENT, Color.TRANSPARENT),
                floatArrayOf(0f, 0.35f, 1f),
                Shader.TileMode.CLAMP,
            )
            c.drawRect(0f, 0f, w, h, sheen)
        }
        c.restore()

        if (prefs.photoFrame) {
            val rim = Paint(Paint.ANTI_ALIAS_FLAG)
            rim.style = Paint.Style.STROKE
            rim.strokeWidth = 1.4f
            rim.shader = LinearGradient(
                0f, 0f, w, h,
                intArrayOf(GlassRenderer.withAlpha(Color.WHITE, 0.9f), GlassRenderer.withAlpha(Color.WHITE, 0.15f), GlassRenderer.withAlpha(Color.WHITE, 0.55f)),
                floatArrayOf(0f, 0.5f, 1f),
                Shader.TileMode.CLAMP,
            )
            c.drawRoundRect(RectF(0.7f, 0.7f, w - 0.7f, h - 0.7f), radius, radius, rim)
        }
        return f.bitmap
    }
}
