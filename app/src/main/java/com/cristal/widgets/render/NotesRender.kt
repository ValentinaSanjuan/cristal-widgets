package com.cristal.widgets.render

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Path
import android.graphics.RectF
import com.cristal.widgets.data.Note
import com.cristal.widgets.data.Prefs
import com.cristal.widgets.glass.Frame
import com.cristal.widgets.glass.GlassRenderer

/**
 * Notas tipo Recordatorios. En el widget real el encabezado y cada fila son imágenes
 * separadas dentro de una lista desplazable, con zonas táctiles encima:
 * círculo = marcar, texto = editar, ✕ = borrar.
 */
object NotesRender {

    const val P = 14f
    const val HEADER = 46f
    const val ROW = 38f
    const val TAP = 40f
    /** Máximo de filas en el widget (Android limita el tamaño total de las imágenes). */
    const val MAX_ROWS = 15

    /** Orden en pantalla: pendientes primero, luego las hechas (o se ocultan). */
    fun visibleOrder(notes: List<Note>, hideDone: Boolean): List<Int> {
        val pending = notes.indices.filter { !notes[it].done }
        val done = if (hideDone) emptyList() else notes.indices.filter { notes[it].done }
        return pending + done
    }

    /** Fondo de todo el widget (cristal o nada). */
    fun background(context: Context, prefs: Prefs, w: Float, h: Float): Bitmap {
        val f = GlassRenderer.frame(context, w, h, maxScale = 2.5f)
        drawBackdrop(f, prefs, prefs.notes)
        return f.bitmap
    }

    fun header(context: Context, prefs: Prefs, w: Float, notes: List<Note>): Bitmap {
        val f = GlassRenderer.frame(context, w, HEADER, maxScale = 2.5f)
        drawHeader(context, f, prefs, notes, 0f)
        return f.bitmap
    }

    private fun drawHeader(context: Context, f: Frame, prefs: Prefs, notes: List<Note>, top: Float) {
        val ink = Ink.of(context, prefs.notes)
        val pt = Painter(f.canvas, ink)
        val w = f.widthDp
        val base = top + 27f
        val titleW = pt.text(prefs.notesTitle, P, base, ink.display, 18f, color = headerColor(ink), maxWidth = w - 2 * P - 70f)
        val pending = notes.count { !it.done }
        if (pending > 0) pt.text(pending.toString(), P + titleW + 8f, base, ink.label(600), 15f, alpha = 0.5f)
        Icons.plusCircle(pt, w - P - 12f, top + 21f, 24f, headerColor(ink))
    }

    /** El color del encabezado es el acento; blanco puro = seguir el estilo del texto. */
    private fun headerColor(ink: Ink): Int? = if ((ink.accent or 0xFF000000.toInt()) == 0xFFFFFFFF.toInt()) null else ink.accent

    fun row(context: Context, prefs: Prefs, w: Float, note: Note, last: Boolean): Bitmap {
        val f = GlassRenderer.frame(context, w, ROW, maxScale = 2f)
        drawRow(context, f, prefs, note, 0f, last)
        return f.bitmap
    }

    private fun drawRow(context: Context, f: Frame, prefs: Prefs, note: Note, top: Float, last: Boolean) {
        val ink = Ink.of(context, prefs.notes)
        val pt = Painter(f.canvas, ink)
        val w = f.widthDp
        val mid = top + ROW / 2f
        val accent = headerColor(ink) ?: 0xFF8E8E93.toInt()
        Icons.checkCircle(pt, P + 9f, mid, 19f, note.done, accent)
        val textX = P + 28f
        pt.text(note.text, textX, mid + 5f, ink.label(500), 14.5f, alpha = if (note.done) 0.45f else 1f, maxWidth = w - textX - TAP - 4f)
        Icons.cross(pt, w - P - 8f, mid, 14f, alpha = 0.35f)
        if (!last) {
            val sep = Path().apply { addRect(RectF(textX, top + ROW - 0.5f, w - P, top + ROW), Path.Direction.CW) }
            pt.shape(sep, alpha = 0.14f)
        }
    }

    fun emptyHint(context: Context, prefs: Prefs, w: Float): Bitmap {
        val f = GlassRenderer.frame(context, w, 56f, maxScale = 2f)
        val ink = Ink.of(context, prefs.notes)
        val pt = Painter(f.canvas, ink)
        pt.text("Sin notas", P, 22f, ink.label(600), 15f, alpha = 0.8f)
        pt.text("Toca + para escribir una", P, 42f, ink.label(500), 12.5f, alpha = 0.55f)
        return f.bitmap
    }

    /** Todo el widget en una sola imagen + qué nota quedó en cada fila (-1 = fila "+N más"). */
    fun widget(context: Context, prefs: Prefs, w: Float, h: Float, notes: List<Note>): NotesFrame {
        val f = GlassRenderer.frame(context, w, h)
        drawBackdrop(f, prefs, prefs.notes)
        drawHeader(context, f, prefs, notes, 0f)
        val order = visibleOrder(notes, prefs.notesHideDone)
        val fit = ((h - HEADER - 4f) / ROW).toInt().coerceAtLeast(0)
        val rows: List<Int> = if (order.size <= fit) order else order.take((fit - 1).coerceAtLeast(0)) + (-1)
        val ink = Ink.of(context, prefs.notes)
        val pt = Painter(f.canvas, ink)
        rows.forEachIndexed { i, index ->
            val top = HEADER + i * ROW
            if (index == -1) {
                pt.text("+${order.size - (fit - 1)} más · toca para verlas", P + 28f, top + ROW / 2f + 5f, ink.label(600), 13f, alpha = 0.55f, maxWidth = w - 2 * P - 28f)
            } else {
                drawRow(context, f, prefs, notes[index], top, i == rows.size - 1)
            }
        }
        if (order.isEmpty()) {
            pt.text("Toca + para escribir una nota", P, HEADER + 22f, ink.label(500), 13f, alpha = 0.6f, maxWidth = w - 2 * P)
        }
        return NotesFrame(f.bitmap, rows)
    }

    /** Vista previa para la app (igual que el widget). */
    fun preview(context: Context, prefs: Prefs, w: Float, h: Float, notes: List<Note>): Bitmap =
        widget(context, prefs, w, h, notes).bitmap
}

class NotesFrame(val bitmap: Bitmap, val rows: List<Int>)
