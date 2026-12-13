package com.cristal.widgets.widgets

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.CalendarContract
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.ui.unit.dp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalContext
import androidx.glance.action.Action
import androidx.glance.action.ActionParameters
import androidx.glance.action.actionParametersOf
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.lazy.LazyColumn
import androidx.glance.appwidget.lazy.items
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.ContentScale
import androidx.glance.layout.Row
import androidx.glance.layout.fillMaxHeight
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.width
import com.cristal.widgets.WidgetSync
import com.cristal.widgets.data.BatteryReader
import com.cristal.widgets.data.CalendarRepository
import com.cristal.widgets.data.Note
import com.cristal.widgets.data.Prefs
import com.cristal.widgets.data.WidgetKind
import com.cristal.widgets.render.BatteryRender
import com.cristal.widgets.render.CalendarRender
import com.cristal.widgets.render.NotesRender
import com.cristal.widgets.render.WeatherRender
import com.cristal.widgets.ui.QuickNoteActivity

/** Base común: cada vez que cambia algo (WidgetSync.version) el widget se redibuja. */
abstract class CristalWidget : GlanceAppWidget() {
    override val sizeMode: SizeMode = SizeMode.Exact

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        provideContent {
            val version by WidgetSync.version.collectAsState()
            key(version) { Content(Prefs(context)) }
        }
    }

    @Composable
    abstract fun Content(prefs: Prefs)
}

// ---------------------------------------------------------------------------
// Clima
// ---------------------------------------------------------------------------

class WeatherWidget : CristalWidget() {
    @Composable
    override fun Content(prefs: Prefs) {
        val context = LocalContext.current
        val (w, h) = widgetSize(170f, 170f)
        val hasCity = prefs.latitude != null
        val data = if (hasCity) prefs.weatherData() else null
        val message = if (hasCity) "Actualizando el clima…" else "Toca para elegir tu ciudad"
        val bitmap = WeatherRender.render(context, prefs, w, h, data, prefs.cityName ?: "", message)
        val action = if (hasCity) actionRunCallback<RefreshWeatherAction>() else openAppAction(context, WidgetKind.WEATHER)
        BitmapWidget(bitmap, "Clima", action)
    }
}

class WeatherWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = WeatherWidget()
}

// ---------------------------------------------------------------------------
// Batería
// ---------------------------------------------------------------------------

class BatteryWidget : CristalWidget() {
    @Composable
    override fun Content(prefs: Prefs) {
        val context = LocalContext.current
        val (w, h) = widgetSize(170f, 170f)
        val bitmap = BatteryRender.render(context, prefs, w, h, BatteryReader.read(context))
        BitmapWidget(bitmap, "Batería", actionRunCallback<UpdateAction>())
    }
}

class BatteryWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = BatteryWidget()
}

// ---------------------------------------------------------------------------
// Calendario
// ---------------------------------------------------------------------------

class CalendarWidget : CristalWidget() {
    @Composable
    override fun Content(prefs: Prefs) {
        val context = LocalContext.current
        val (w, h) = widgetSize(170f, 170f)
        val allowed = CalendarRepository.hasPermission(context)
        val events = if (allowed) CalendarRepository.upcoming(context, prefs.calendarDays, prefs.calendarMax) else null
        val bitmap = CalendarRender.render(context, prefs, w, h, events)
        val action = if (allowed) {
            val uri = CalendarContract.CONTENT_URI.buildUpon().appendPath("time")
                .appendPath(System.currentTimeMillis().toString()).build()
            actionStartActivity(Intent(Intent.ACTION_VIEW, uri).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        } else {
            openAppAction(context, WidgetKind.CALENDAR)
        }
        BitmapWidget(bitmap, "Calendario", action)
    }
}

class CalendarWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = CalendarWidget()
}

// ---------------------------------------------------------------------------
// Notas
// ---------------------------------------------------------------------------

val NoteIndexKey = ActionParameters.Key<Int>("note_index")

/** Toque en el círculo = marcar o desmarcar. */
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

/** Toque en la ✕ = borrar la nota. */
class DeleteNoteAction : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        val index = parameters[NoteIndexKey] ?: return
        val prefs = Prefs(context)
        val notes = prefs.notes().toMutableList()
        if (index !in notes.indices) return
        notes.removeAt(index)
        prefs.saveNotes(notes)
        WidgetSync.updateNow(context)
    }
}

/** Abre la ventanita flotante para escribir (index = -1) o editar una nota. */
fun noteEditorAction(context: Context, index: Int): Action = actionStartActivity(
    Intent(context, QuickNoteActivity::class.java)
        .setData(Uri.parse("cristal://note/$index"))
        .putExtra(QuickNoteActivity.EXTRA_INDEX, index)
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
)

class NotesWidget : CristalWidget() {
    @Composable
    override fun Content(prefs: Prefs) {
        val context = LocalContext.current
        val (w, h) = widgetSize(170f, 170f)
        val notes = prefs.notes()
        val order = NotesRender.visibleOrder(notes, prefs.notesHideDone).take(NotesRender.MAX_ROWS)
        val background = NotesRender.background(context, prefs, w, h)
        val header = NotesRender.header(context, prefs, w, notes)

        Box(modifier = GlanceModifier.fillMaxSize().background(ImageProvider(background))) {
            Column(modifier = GlanceModifier.fillMaxSize()) {
                // Encabezado: el título abre la app, el + abre la ventana para escribir.
                Box(modifier = GlanceModifier.fillMaxWidth().height(NotesRender.HEADER.dp)) {
                    Image(
                        provider = ImageProvider(header),
                        contentDescription = prefs.notesTitle,
                        modifier = GlanceModifier.fillMaxSize(),
                        contentScale = ContentScale.FillBounds,
                    )
                    Row(modifier = GlanceModifier.fillMaxSize()) {
                        Box(modifier = GlanceModifier.defaultWeight().fillMaxHeight().clickable(openAppAction(context, WidgetKind.NOTES))) {}
                        Box(modifier = GlanceModifier.width(60.dp).fillMaxHeight().clickable(noteEditorAction(context, -1))) {}
                    }
                }
                if (order.isEmpty()) {
                    Image(
                        provider = ImageProvider(NotesRender.emptyHint(context, prefs, w)),
                        contentDescription = "Sin notas. Toca para escribir una",
                        modifier = GlanceModifier.fillMaxWidth().height(56.dp).clickable(noteEditorAction(context, -1)),
                        contentScale = ContentScale.FillBounds,
                    )
                } else {
                    LazyColumn(modifier = GlanceModifier.fillMaxWidth().defaultWeight()) {
                        items(order.withIndex().toList()) { (position, index) ->
                            NoteRow(context, prefs, w, notes[index], index, position == order.size - 1)
                        }
                    }
                }
            }
        }
    }

    @Composable
    private fun NoteRow(context: Context, prefs: Prefs, w: Float, note: Note, index: Int, last: Boolean) {
        val params = actionParametersOf(NoteIndexKey to index)
        Box(modifier = GlanceModifier.fillMaxWidth().height(NotesRender.ROW.dp)) {
            Image(
                provider = ImageProvider(NotesRender.row(context, prefs, w, note, last)),
                contentDescription = note.text,
                modifier = GlanceModifier.fillMaxSize(),
                contentScale = ContentScale.FillBounds,
            )
            Row(modifier = GlanceModifier.fillMaxSize()) {
                Box(modifier = GlanceModifier.width((NotesRender.P + 26f).dp).fillMaxHeight()
                    .clickable(actionRunCallback<ToggleNoteAction>(params))) {}
                Box(modifier = GlanceModifier.defaultWeight().fillMaxHeight().clickable(noteEditorAction(context, index))) {}
                Box(modifier = GlanceModifier.width(NotesRender.TAP.dp).fillMaxHeight()
                    .clickable(actionRunCallback<DeleteNoteAction>(params))) {}
            }
        }
    }
}

class NotesWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = NotesWidget()
}
