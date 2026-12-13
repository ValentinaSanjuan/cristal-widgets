package com.cristal.widgets.render

import android.content.Context
import android.graphics.BlurMaskFilter
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.text.TextPaint
import android.text.TextUtils
import com.cristal.widgets.data.Background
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
    /** Sin cristal detrás: una sombra suave ayuda a leer sobre cualquier fondo. */
    val floating: Boolean,
    val colorIcons: Boolean,
    val heightScale: Float,
    private val context: Context,
    /** Color del cristal del widget: tiñe un poco el texto escarchado. */
    val tint: Int = Color.WHITE,
) {
    val isGlass get() = mode == TextMode.GLASS || mode == TextMode.LIQUID

    /** Fuente de los textos pequeños: la tipo iOS o la elegida si se pidió en todo. */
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
            floating = look.background == Background.NONE,
            colorIcons = look.colorIcons,
            heightScale = look.heightScale,
            context = context,
            tint = look.tint,
        )
    }
}

enum class Align { LEFT, CENTER, RIGHT }

/** Dibuja texto y formas en dp, en modo "liquid glass" o de un color. */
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
     * @param alpha opacidad relativa (1 = texto principal, ~0.6 = secundario)
     * @param color color sólido fijo (acentos) aunque el modo sea cristal.
     * @param stretch estira el texto hacia arriba desde la línea base (altura de los números).
     * @param scaled false si [size] ya incluye el tamaño elegido por el usuario.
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
        stretch: Float = 1f,
        scaled: Boolean = true,
        tracking: Float = 0f,
    ): Float {
        val p = paintFor(tf, if (scaled) size else size / ink.scale)
        p.letterSpacing = tracking
        val str = if (maxWidth > 0f) TextUtils.ellipsize(text, p, maxWidth, TextUtils.TruncateAt.END).toString() else text
        if (str.isEmpty()) return 0f
        val width = p.measureText(str)
        val left = when (align) {
            Align.LEFT -> x
            Align.CENTER -> x - width / 2f
            Align.RIGHT -> x - width
        }
        val path = Path()
        p.getTextPath(str, 0, str.length, left, baseline, path)
        if (stretch != 1f) {
            path.transform(Matrix().apply { setScale(1f, stretch, left, baseline) })
        }
        when {
            color != null -> solidShape(path, GlassRenderer.fade(color, alpha), p.textSize)
            ink.mode == TextMode.LIQUID -> glassShape(path, alpha, p.textSize)
            ink.isGlass -> frostShape(path, alpha, p.textSize)
            else -> solidShape(path, GlassRenderer.fade(ink.color, alpha), p.textSize)
        }
        return width
    }

    /** Rellena una forma (iconos, barras) con el mismo estilo que el texto. */
    fun shape(path: Path, alpha: Float = 1f, color: Int? = null) {
        val b = RectF()
        path.computeBounds(b, true)
        val size = max(b.height(), b.width()).coerceAtLeast(1f)
        when {
            color != null -> solidShape(path, GlassRenderer.fade(color, alpha), size)
            ink.mode == TextMode.LIQUID -> glassShape(path, alpha, size)
            ink.isGlass -> frostShape(path, alpha, size)
            else -> solidShape(path, GlassRenderer.fade(ink.color, alpha), size)
        }
    }

    /**
     * Cristal escarchado: cuerpo blanco lechoso (más claro arriba), brillo suave en
     * los bordes de arriba, sombra interna abajo y una sombra exterior difusa.
     * Es el look de los relojes de cristal de iOS y HyperOS.
     */
    private fun frostShape(path: Path, alpha: Float, size: Float) {
        val b = RectF()
        path.computeBounds(b, true)
        if (b.isEmpty) return
        val t = ((size - 12f) / 40f).coerceIn(0f, 1f)

        // 1. Sombra exterior difusa
        val sh = Paint(Paint.ANTI_ALIAS_FLAG)
        sh.color = GlassRenderer.withAlpha(Color.BLACK, (0.14f + 0.12f * t) * alpha)
        sh.maskFilter = BlurMaskFilter(max(0.8f, size * 0.08f), BlurMaskFilter.Blur.NORMAL)
        canvas.save()
        canvas.translate(0f, max(0.5f, size * 0.035f))
        canvas.drawPath(path, sh)
        canvas.restore()

        // 2. Cuerpo lechoso
        val top = lerp(0.96f, 0.84f, t) * alpha
        val bottom = lerp(0.88f, 0.60f, t) * alpha
        val body = Paint(Paint.ANTI_ALIAS_FLAG)
        body.shader = LinearGradient(0f, b.top, 0f, b.bottom, frost(top), frost(bottom), Shader.TileMode.CLAMP)
        canvas.drawPath(path, body)

        if (t > 0f) {
            canvas.save()
            canvas.clipPath(path)
            // 3. Sombra interna en el borde de abajo (da grosor)
            val inner = Paint(Paint.ANTI_ALIAS_FLAG)
            inner.style = Paint.Style.STROKE
            inner.strokeWidth = size * 0.07f
            inner.color = GlassRenderer.withAlpha(0xFF4A4458.toInt(), 0.30f * t * alpha)
            inner.maskFilter = BlurMaskFilter(max(0.6f, size * 0.03f), BlurMaskFilter.Blur.NORMAL)
            canvas.save()
            canvas.translate(0f, -size * 0.035f)
            canvas.drawPath(path, inner)
            canvas.restore()
            // 4. Brillo suave en los bordes de arriba
            val glow = Paint(Paint.ANTI_ALIAS_FLAG)
            glow.style = Paint.Style.STROKE
            glow.strokeWidth = size * 0.06f
            glow.color = white(0.85f * t * alpha)
            glow.maskFilter = BlurMaskFilter(max(0.6f, size * 0.02f), BlurMaskFilter.Blur.NORMAL)
            canvas.save()
            canvas.translate(0f, size * 0.03f)
            canvas.drawPath(path, glow)
            canvas.restore()
            canvas.restore()
        }
    }

    /** Blanco con un toque del color del cristal del widget (si lo hay). */
    private fun frost(a: Float): Int {
        val tint = ink.tint
        val r = 255 - ((255 - Color.red(tint)) * 0.18f).toInt()
        val g = 255 - ((255 - Color.green(tint)) * 0.18f).toInt()
        val bl = 255 - ((255 - Color.blue(tint)) * 0.18f).toInt()
        return GlassRenderer.withAlpha(Color.rgb(r, g, bl), a)
    }

    private fun solidShape(path: Path, color: Int, size: Float) {
        if (ink.floating) softShadow(path, size, 0.22f * (Color.alpha(color) / 255f))
        canvas.drawPath(path, Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = color })
    }

    private fun softShadow(path: Path, size: Float, strength: Float) {
        val sh = Paint(Paint.ANTI_ALIAS_FLAG)
        sh.color = GlassRenderer.withAlpha(Color.BLACK, strength)
        sh.maskFilter = BlurMaskFilter(max(0.8f, size * 0.07f), BlurMaskFilter.Blur.NORMAL)
        canvas.save()
        canvas.translate(0f, max(0.4f, size * 0.03f))
        canvas.drawPath(path, sh)
        canvas.restore()
    }

    /**
     * Cristal líquido: cuerpo translúcido, filo de luz arriba, refracción abajo,
     * un reflejo diagonal y una sombra suave. En tamaños pequeños se vuelve más
     * opaco para que se pueda leer.
     */
    private fun glassShape(path: Path, alpha: Float, size: Float) {
        val b = RectF()
        path.computeBounds(b, true)
        if (b.isEmpty) return
        // 0 = texto pequeño (casi sólido), 1 = número grande (muy cristalino)
        val t = ((size - 14f) / 46f).coerceIn(0f, 1f)
        val bodyTop = lerp(0.95f, 0.46f, t) * alpha
        val bodyBottom = lerp(0.80f, 0.16f, t) * alpha

        // 1. Sombra suave
        softShadow(path, size, (0.16f + 0.14f * t) * alpha)

        // 2. Cuerpo translúcido
        val body = Paint(Paint.ANTI_ALIAS_FLAG)
        body.shader = LinearGradient(0f, b.top, 0f, b.bottom, white(bodyTop), white(bodyBottom), Shader.TileMode.CLAMP)
        canvas.drawPath(path, body)

        if (t > 0f) {
            canvas.save()
            canvas.clipPath(path)
            // 3. Refracción: zona oscura a lo largo del borde inferior interno
            val inner = Paint(Paint.ANTI_ALIAS_FLAG)
            inner.style = Paint.Style.STROKE
            inner.strokeWidth = size * 0.07f
            inner.color = GlassRenderer.withAlpha(Color.BLACK, 0.16f * t * alpha)
            inner.maskFilter = BlurMaskFilter(max(0.5f, size * 0.025f), BlurMaskFilter.Blur.NORMAL)
            canvas.save()
            canvas.translate(0f, -size * 0.035f)
            canvas.drawPath(path, inner)
            canvas.restore()

            // 4. Brillo interior en los bordes de arriba
            val spec = Paint(Paint.ANTI_ALIAS_FLAG)
            spec.style = Paint.Style.STROKE
            spec.strokeWidth = size * 0.05f
            spec.color = white(0.55f * t * alpha)
            spec.maskFilter = BlurMaskFilter(max(0.5f, size * 0.015f), BlurMaskFilter.Blur.NORMAL)
            canvas.save()
            canvas.translate(0f, size * 0.03f)
            canvas.drawPath(path, spec)
            canvas.restore()

            // 5. Reflejo diagonal
            val sheen = Paint(Paint.ANTI_ALIAS_FLAG)
            sheen.shader = LinearGradient(
                b.left, b.top, b.left + b.height() * 1.2f, b.bottom,
                intArrayOf(Color.TRANSPARENT, white(0.28f * t * alpha), Color.TRANSPARENT),
                floatArrayOf(0.25f, 0.42f, 0.6f),
                Shader.TileMode.CLAMP,
            )
            canvas.drawRect(b, sheen)
            canvas.restore()
        }

        // 6. Filo: brillante arriba, más tenue al centro y otra vez claro abajo (refracción)
        if (size >= 12f) {
            val rim = Paint(Paint.ANTI_ALIAS_FLAG)
            rim.style = Paint.Style.STROKE
            rim.strokeWidth = max(0.35f, size * 0.016f)
            rim.strokeJoin = Paint.Join.ROUND
            rim.shader = LinearGradient(
                0f, b.top, 0f, b.bottom,
                intArrayOf(white(0.95f * alpha), white(0.30f * alpha), white(0.65f * alpha)),
                floatArrayOf(0f, 0.55f, 1f),
                Shader.TileMode.CLAMP,
            )
            canvas.drawPath(path, rim)
        }
    }

    /** Color para trazos finos (separadores, pistas) que siguen el estilo del texto. */
    fun shapeColor(alpha: Float = 1f): Int = GlassRenderer.fade(ink.solid, if (ink.isGlass) alpha * 0.9f else alpha)

    private fun white(a: Float) = GlassRenderer.withAlpha(Color.WHITE, a)
    private fun lerp(a: Float, b: Float, t: Float) = a + (b - a) * t
}
