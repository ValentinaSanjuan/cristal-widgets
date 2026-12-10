package com.cristal.widgets.render

import android.content.Context
import android.graphics.BlurMaskFilter
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Shader
import android.graphics.Typeface
import android.text.TextPaint
import android.text.TextUtils
import com.cristal.widgets.data.FontCatalog
import com.cristal.widgets.data.TextMode
import com.cristal.widgets.data.WidgetLook
import com.cristal.widgets.glass.GlassRenderer
import kotlin.math.max

/** La apariencia del texto de un widget, ya resuelta (fuentes cargadas). */
class Ink(
    val display: Typeface,
    private val labelFamily: String?,
    val mode: Int,
    val color: Int,
    val scale: Float,
    val accent: Int,
    private val context: Context,
) {
    val isGlass get() = mode == TextMode.GLASS

    /** Fuente de los textos pequeños: la del sistema tipo iOS o la elegida si se pidió en todo. */
    fun label(weight: Int): Typeface =
        if (labelFamily != null) FontCatalog.typeface(context, labelFamily, weight)
        else FontCatalog.ui(context, weight)

    /** Color "principal" del texto en modo color, o blanco en modo cristal. */
    val solid: Int get() = if (isGlass) Color.WHITE else color

    companion object {
        fun of(context: Context, look: WidgetLook) = Ink(
            display = FontCatalog.typeface(context, look.fontFamily, look.fontWeight),
            labelFamily = if (look.fontEverywhere) look.fontFamily else null,
            mode = look.textMode,
            color = look.textColor,
            scale = look.textScale,
            accent = look.accent,
            context = context,
        )
    }
}

enum class Align { LEFT, CENTER, RIGHT }

/** Dibuja texto en dp, en modo "cristal" o de color. */
class Painter(val canvas: Canvas, val ink: Ink) {

    private val paint = TextPaint(Paint.ANTI_ALIAS_FLAG or Paint.SUBPIXEL_TEXT_FLAG)

    fun paintFor(tf: Typeface, size: Float): TextPaint {
        paint.reset()
        paint.flags = Paint.ANTI_ALIAS_FLAG or Paint.SUBPIXEL_TEXT_FLAG
        paint.typeface = tf
        paint.textSize = size * ink.scale
        return paint
    }

    fun measure(text: String, tf: Typeface, size: Float): Float = paintFor(tf, size).measureText(text)

    /**
     * Dibuja [text] con su línea base en [baseline].
     * @param alpha opacidad relativa (1 = texto principal, ~0.65 = secundario)
     * @param color si se indica, usa este color sólido aunque el modo sea cristal (acentos).
     * @return el ancho dibujado
     */
    fun text(
        text: String,
        x: Float,
        baseline: Float,
        tf: Typeface,
        size: Float,
        align: Align = Align.LEFT,
        alpha: Float = 1f,
        maxWidth: Float = 0f,
        color: Int? = null,
    ): Float {
        val p = paintFor(tf, size)
        val str = if (maxWidth > 0f) TextUtils.ellipsize(text, p, maxWidth, TextUtils.TruncateAt.END).toString() else text
        if (str.isEmpty()) return 0f
        val width = p.measureText(str)
        val left = when (align) {
            Align.LEFT -> x
            Align.CENTER -> x - width / 2f
            Align.RIGHT -> x - width
        }
        when {
            color != null -> {
                p.color = GlassRenderer.fade(color, alpha)
                canvas.drawText(str, left, baseline, p)
            }
            ink.isGlass -> drawGlass(str, left, baseline, p, alpha)
            else -> {
                p.color = GlassRenderer.fade(ink.color, alpha)
                canvas.drawText(str, left, baseline, p)
            }
        }
        return width
    }

    /** Texto de cristal: relleno escarchado, sombra suave y un filo de luz arriba. */
    private fun drawGlass(str: String, x: Float, baseline: Float, p: TextPaint, alpha: Float) {
        val size = p.textSize
        val fm = p.fontMetrics
        val top = baseline + fm.ascent * 0.72f
        val bottom = baseline + fm.descent * 0.4f

        val shadow = TextPaint(p)
        shadow.color = GlassRenderer.withAlpha(Color.BLACK, 0.20f * alpha)
        shadow.maskFilter = BlurMaskFilter(max(0.8f, size * 0.07f), BlurMaskFilter.Blur.NORMAL)
        canvas.drawText(str, x, baseline + size * 0.025f, shadow)

        val fill = TextPaint(p)
        fill.shader = LinearGradient(
            0f, top, 0f, bottom,
            intArrayOf(white(0.97f * alpha), white(0.74f * alpha)),
            null, Shader.TileMode.CLAMP,
        )
        canvas.drawText(str, x, baseline, fill)

        if (size >= 20f) {
            val rim = TextPaint(p)
            rim.style = Paint.Style.STROKE
            rim.strokeWidth = max(0.35f, size * 0.016f)
            rim.shader = LinearGradient(
                0f, top, 0f, bottom,
                intArrayOf(white(0.95f * alpha), white(0.05f * alpha)),
                null, Shader.TileMode.CLAMP,
            )
            canvas.drawText(str, x, baseline, rim)
        }
    }

    /** Color para formas (barras, iconos) que siguen el estilo del texto. */
    fun shapeColor(alpha: Float = 1f): Int = GlassRenderer.fade(ink.solid, if (ink.isGlass) alpha * 0.9f else alpha)

    private fun white(a: Float) = GlassRenderer.withAlpha(Color.WHITE, a)
}
