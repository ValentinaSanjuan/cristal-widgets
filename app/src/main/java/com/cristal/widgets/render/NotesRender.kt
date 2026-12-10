package com.cristal.widgets.render

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Paint
import com.cristal.widgets.data.Note
import com.cristal.widgets.data.Prefs
import com.cristal.widgets.glass.GlassRenderer

/** Dónde quedó cada fila, para poner encima las zonas que se pueden tocar. */
data class NotesLayout(
    val headerHeight: Float,
    val rowHeight: Float,
    /** Índice original de la nota en cada fila visible; -1 = fila "+N más". */
    val rows: List<Int>,
)

class NotesResult(val bitmap: Bitmap, val layout: NotesLayout)

object NotesRender {

    private const val P = 16f
    const val HEADER = 44f
    const val ROW = 32f

    /** Orden en pantalla: pendientes primero, luego las hechas (o se ocultan). */
    fun visibleOrder(notes: List<Note>, hideDone: Boolean): List<Int> {
        val pending = notes.indices.filter { !notes[it].done }
        val done = if (hideDone) emptyList() else notes.indices.filter { notes[it].done }
        return pending + done
    }

    fun render(context: Context, prefs: Prefs, w: Float, h: Float, notes: List<Note>): NotesResult {
        val f = GlassRenderer.frame(context, w, h)
        GlassRenderer.drawBackground(f, prefs.glassStyle())
        val ink = Ink.of(context, prefs.notes)
        val pt = Painter(f.canvas, ink)
        val c = f.canvas

        // ---- Encabezado ----
        val pending = notes.count { !it.done }
        val titleW = pt.text(prefs.notesTitle, P, P + 15f, ink.display, 17f, color = ink.accent, maxWidth = w - 2 * P - 60f)
        if (pending > 0) pt.text(pending.toString(), P + titleW + 7f, P + 15f, ink.label(600), 15f, alpha = 0.5f)
        Icons.plusCircle(c, w - P - 11f, P + 9f, 22f, ink.accent)

        val order = visibleOrder(notes, prefs.notesHideDone)
        if (order.isEmpty()) {
            pt.text("Sin notas", w / 2f, h / 2f + 8f, ink.label(600), 15f, Align.CENTER, alpha = 0.8f)
            pt.text("Toca + para añadir", w / 2f, h / 2f + 28f, ink.label(500), 12f, Align.CENTER, alpha = 0.55f)
            return NotesResult(f.bitmap, NotesLayout(HEADER, ROW, emptyList()))
        }

        val fit = ((h - P + 6f - HEADER) / ROW).toInt().coerceAtLeast(1)
        val rows: List<Int> = if (order.size <= fit) order else order.take(fit - 1) + (-1)
        val sep = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = pt.shapeColor(0.14f); strokeWidth = 0.6f }
        val textX = P + 28f

        rows.forEachIndexed { i, index ->
            val top = HEADER + i * ROW
            val mid = top + ROW / 2f
            if (index == -1) {
                pt.text("+${order.size - (fit - 1)} más", textX, mid + 5f, ink.label(600), 13f, alpha = 0.55f)
                return@forEachIndexed
            }
            val note = notes[index]
            Icons.checkCircle(c, P + 9f, mid, 18f, note.done, ink.accent, pt.shapeColor(0.45f))
            pt.text(note.text, textX, mid + 5f, ink.label(500), 14f, alpha = if (note.done) 0.45f else 1f, maxWidth = w - textX - P)
            if (i < rows.size - 1) c.drawLine(textX, top + ROW, w - P, top + ROW, sep)
        }
        return NotesResult(f.bitmap, NotesLayout(HEADER, ROW, rows))
    }
}
