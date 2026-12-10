package com.cristal.widgets.widgets

import android.content.Context
import android.content.Intent
import android.content.res.ColorStateList
import android.os.Build
import android.provider.AlarmClock
import android.provider.CalendarContract
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.widget.RemoteViews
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
import androidx.glance.appwidget.AndroidRemoteViews
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.provideContent
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import com.cristal.widgets.R
import com.cristal.widgets.WidgetSync
import com.cristal.widgets.data.BatteryReader
import com.cristal.widgets.data.CalendarRepository
import com.cristal.widgets.data.Prefs
import com.cristal.widgets.data.TextMode
import com.cristal.widgets.data.WidgetKind
import com.cristal.widgets.render.BatteryRender
import com.cristal.widgets.render.CalendarRender
import com.cristal.widgets.render.ClockRender
import com.cristal.widgets.render.NotesRender
import com.cristal.widgets.render.WeatherRender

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
// Reloj
// ---------------------------------------------------------------------------

class ClockWidget : CristalWidget() {
    @Composable
    override fun Content(prefs: Prefs) {
        val context = LocalContext.current
        val (w, h) = widgetSize(250f, 110f)
        val background = ClockRender.widgetBackground(context, prefs, w, h)
        val views = if (prefs.clockStyle == 1) analogViews(context, prefs) else digitalViews(context, prefs, w, h)
        val alarms = Intent(AlarmClock.ACTION_SHOW_ALARMS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        BitmapWidget(background, "Reloj", actionStartActivity(alarms)) {
            AndroidRemoteViews(remoteViews = views, modifier = GlanceModifier.fillMaxSize())
        }
    }

    private fun digitalViews(context: Context, prefs: Prefs, w: Float, h: Float): RemoteViews {
        val spec = ClockRender.digitalSpec(context, prefs, w, h)
        return RemoteViews(context.packageName, spec.face.clockLayout).apply {
            setCharSequence(R.id.clock_time, "setFormat24Hour", spec.timePattern)
            setCharSequence(R.id.clock_time, "setFormat12Hour", spec.timePattern)
            setTextViewTextSize(R.id.clock_time, TypedValue.COMPLEX_UNIT_DIP, spec.timeSize)
            setTextColor(R.id.clock_time, spec.timeColor)
            for (id in intArrayOf(R.id.clock_date_top, R.id.clock_date_bottom)) {
                setCharSequence(id, "setFormat24Hour", spec.datePattern)
                setCharSequence(id, "setFormat12Hour", spec.datePattern)
                setTextViewTextSize(id, TypedValue.COMPLEX_UNIT_DIP, spec.dateSize)
                setTextColor(id, spec.dateColor)
            }
            setViewVisibility(R.id.clock_date_top, if (spec.dateTop) View.VISIBLE else View.GONE)
            setViewVisibility(R.id.clock_date_bottom, if (spec.dateBottom) View.VISIBLE else View.GONE)
            setInt(
                R.id.clock_box, "setGravity",
                if (spec.alignStart) Gravity.START or Gravity.CENTER_VERTICAL else Gravity.CENTER,
            )
        }
    }

    private fun analogViews(context: Context, prefs: Prefs): RemoteViews {
        val layout = if (prefs.clockDial == 1) R.layout.rv_analog_light else R.layout.rv_analog_dark
        return RemoteViews(context.packageName, layout).apply {
            val look = prefs.clock
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && prefs.clockDial == 0 && look.textMode == TextMode.COLOR) {
                val tint = ColorStateList.valueOf(look.textColor)
                setColorStateList(R.id.analog, "setHourHandTintList", tint)
                setColorStateList(R.id.analog, "setMinuteHandTintList", tint)
            }
        }
    }
}

class ClockWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = ClockWidget()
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

class NotesWidget : CristalWidget() {
    @Composable
    override fun Content(prefs: Prefs) {
        val context = LocalContext.current
        val (w, h) = widgetSize(170f, 170f)
        val result = NotesRender.render(context, prefs, w, h, prefs.notes())
        val open = openAppAction(context, WidgetKind.NOTES)
        val layout = result.layout
        BitmapWidget(result.bitmap, "Notas", if (layout.rows.isEmpty()) open else null) {
            // Zonas táctiles encima de cada fila dibujada.
            Column(modifier = GlanceModifier.fillMaxSize()) {
                Box(modifier = GlanceModifier.fillMaxWidth().height(layout.headerHeight.dp).clickable(open)) {}
                layout.rows.forEach { index ->
                    val action = if (index >= 0) {
                        actionRunCallback<ToggleNoteAction>(actionParametersOf(NoteIndexKey to index))
                    } else {
                        open
                    }
                    Box(modifier = GlanceModifier.fillMaxWidth().height(layout.rowHeight.dp).clickable(action)) {}
                }
            }
        }
    }
}

class NotesWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = NotesWidget()
}
