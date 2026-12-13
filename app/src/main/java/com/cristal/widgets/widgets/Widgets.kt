package com.cristal.widgets.widgets

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.ui.unit.dp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.LocalContext
import androidx.glance.action.Action
import androidx.glance.action.ActionParameters
import androidx.glance.action.actionParametersOf
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.provideContent
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.fillMaxHeight
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.width
import com.cristal.widgets.MainActivity
import com.cristal.widgets.WidgetSync
import com.cristal.widgets.data.BatteryReader
import com.cristal.widgets.data.CalendarRepository
import com.cristal.widgets.data.Crop
import com.cristal.widgets.data.PhotoStore
import com.cristal.widgets.data.Prefs
import com.cristal.widgets.data.WidgetKind
import com.cristal.widgets.render.BatteryRender
import com.cristal.widgets.render.CalendarRender
import com.cristal.widgets.render.NotesRender
import com.cristal.widgets.render.PhotoRender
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
        // Por ahora, tocar cualquier widget abre Cristal Widgets.
        BitmapWidget(bitmap, "Clima", openAppAction(context, WidgetKind.WEATHER))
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
        BitmapWidget(bitmap, "Batería", openAppAction(context, WidgetKind.BATTERY))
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
        BitmapWidget(bitmap, "Calendario", openAppAction(context, WidgetKind.CALENDAR))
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
        // Una sola imagen (como los demás widgets) y zonas táctiles transparentes encima.
        val frame = NotesRender.widget(context, prefs, w, h, notes)
        val open = openAppAction(context, WidgetKind.NOTES)
        BitmapWidget(frame.bitmap, prefs.notesTitle, null) {
            Column(modifier = GlanceModifier.fillMaxSize()) {
                Row(modifier = GlanceModifier.fillMaxWidth().height(NotesRender.HEADER.dp)) {
                    Box(modifier = GlanceModifier.defaultWeight().fillMaxHeight().clickable(open)) {}
                    Box(modifier = GlanceModifier.width(60.dp).fillMaxHeight().clickable(noteEditorAction(context, -1))) {}
                }
                if (frame.rows.isEmpty()) {
                    Box(modifier = GlanceModifier.fillMaxWidth().defaultWeight().clickable(noteEditorAction(context, -1))) {}
                }
                frame.rows.forEach { index ->
                    if (index < 0) {
                        Box(modifier = GlanceModifier.fillMaxWidth().height(NotesRender.ROW.dp).clickable(open)) {}
                    } else {
                        val params = actionParametersOf(NoteIndexKey to index)
                        Row(modifier = GlanceModifier.fillMaxWidth().height(NotesRender.ROW.dp)) {
                            Box(modifier = GlanceModifier.width((NotesRender.P + 26f).dp).fillMaxHeight()
                                .clickable(actionRunCallback<ToggleNoteAction>(params))) {}
                            Box(modifier = GlanceModifier.defaultWeight().fillMaxHeight().clickable(noteEditorAction(context, index))) {}
                            Box(modifier = GlanceModifier.width(NotesRender.TAP.dp).fillMaxHeight()
                                .clickable(actionRunCallback<DeleteNoteAction>(params))) {}
                        }
                    }
                }
            }
        }
    }
}

class NotesWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = NotesWidget()
}

// ---------------------------------------------------------------------------
// Fotos
// ---------------------------------------------------------------------------

class PhotoWidget : GlanceAppWidget() {
    override val sizeMode: SizeMode = SizeMode.Exact

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        // Cada widget de fotos tiene sus propias fotos: necesitamos saber cuál es.
        val appWidgetId = GlanceAppWidgetManager(context).getAppWidgetId(id)
        provideContent {
            val version by WidgetSync.version.collectAsState()
            key(version) { PhotoContent(context, Prefs(context), appWidgetId) }
        }
    }

    @Composable
    private fun PhotoContent(context: Context, prefs: Prefs, appWidgetId: Int) {
        val (w, h) = widgetSize(170f, 170f)
        val file = PhotoStore.current(context, appWidgetId)
        val bitmap = PhotoRender.render(
            context, prefs, w, h, file,
            crop = file?.let { PhotoStore.crop(context, appWidgetId, it) } ?: Crop(),
            frame = PhotoStore.frame(context, appWidgetId),
        )
        BitmapWidget(bitmap, "Foto", openPhotoAction(context, appWidgetId))
    }
}

/** Abre la app en los ajustes de ESTE widget de fotos. */
fun openPhotoAction(context: Context, appWidgetId: Int): Action = actionStartActivity(
    Intent(context, MainActivity::class.java)
        .setData(Uri.parse("cristal://widget/photo/$appWidgetId"))
        .putExtra(MainActivity.EXTRA_WIDGET, WidgetKind.PHOTO.key)
        .putExtra(MainActivity.EXTRA_PHOTO_ID, appWidgetId)
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
)

class PhotoWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = PhotoWidget()

    override fun onDeleted(context: Context, appWidgetIds: IntArray) {
        super.onDeleted(context, appWidgetIds)
        PhotoStore.cleanup(context, appWidgetIds)
    }
}
