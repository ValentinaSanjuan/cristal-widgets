package com.cristal.widgets.widgets

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.ui.unit.dp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.LocalContext
import androidx.glance.action.ActionParameters
import androidx.glance.action.actionParametersOf
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.lazy.LazyColumn
import androidx.glance.appwidget.lazy.items
import androidx.glance.appwidget.provideContent
import androidx.glance.layout.Alignment
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextDecoration
import com.cristal.widgets.MainActivity
import com.cristal.widgets.WidgetSync
import com.cristal.widgets.data.Prefs

class NotesWidget : GlanceAppWidget() {
    override val sizeMode: SizeMode = SizeMode.Exact

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        provideContent {
            val version by WidgetSync.version.collectAsState()
            key(version) { NotesContent(Prefs(context)) }
        }
    }
}

class NotesWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = NotesWidget()
}

val NoteIndexKey = ActionParameters.Key<Int>("note_index")

/** Toque en una nota = marcarla o desmarcarla. */
class ToggleNoteAction : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        val index = parameters[NoteIndexKey] ?: return
        val prefs = Prefs(context)
        val notes = prefs.notes().toMutableList()
        if (index !in notes.indices) return
        notes[index] = notes[index].copy(done = !notes[index].done)
        prefs.saveNotes(notes)
        WidgetSync.updateNow(context)
    }
}

@Composable
private fun NotesContent(prefs: Prefs) {
    val context = LocalContext.current
    val s = prefs.glassStyle()
    val notes = prefs.notes()

    GlassBox(s) {
        Column(modifier = GlanceModifier.fillMaxSize().padding(14.dp)) {
            Row(modifier = GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text("📝 Notas", style = textStyle(s, 14f, FontWeight.Bold), modifier = GlanceModifier.defaultWeight())
                Text(
                    "＋",
                    style = textStyle(s, 20f, FontWeight.Medium),
                    modifier = GlanceModifier.padding(horizontal = 6.dp)
                        .clickable(openAppAction(context, MainActivity.TAB_NOTES)),
                )
            }
            Spacer(GlanceModifier.height(6.dp))
            if (notes.isEmpty()) {
                Text(
                    "Toca ＋ para escribir tu primera nota",
                    style = textStyle(s, 12f, alpha = 0.75f),
                    modifier = GlanceModifier.clickable(openAppAction(context, MainActivity.TAB_NOTES)),
                )
            } else {
                LazyColumn(modifier = GlanceModifier.fillMaxWidth().defaultWeight()) {
                    items(notes.withIndex().toList()) { (i, note) ->
                        Row(
                            modifier = GlanceModifier.fillMaxWidth().padding(vertical = 3.dp)
                                .clickable(actionRunCallback<ToggleNoteAction>(actionParametersOf(NoteIndexKey to i))),
                            verticalAlignment = Alignment.Top,
                        ) {
                            Text(
                                if (note.done) "●" else "○",
                                style = textStyle(s, 13f, alpha = if (note.done) 0.5f else 0.9f),
                            )
                            Spacer(GlanceModifier.width(8.dp))
                            Text(
                                note.text,
                                style = textStyle(
                                    s, 13f,
                                    alpha = if (note.done) 0.5f else 1f,
                                    decoration = if (note.done) TextDecoration.LineThrough else null,
                                ),
                                modifier = GlanceModifier.defaultWeight(),
                                maxLines = 3,
                            )
                        }
                    }
                }
            }
        }
    }
}
