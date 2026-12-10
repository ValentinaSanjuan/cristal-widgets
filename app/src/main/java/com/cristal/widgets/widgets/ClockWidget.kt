package com.cristal.widgets.widgets

import android.content.Context
import android.content.Intent
import android.provider.AlarmClock
import android.text.format.DateFormat
import android.util.TypedValue
import android.view.View
import android.widget.RemoteViews
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.LocalContext
import androidx.glance.LocalSize
import androidx.glance.appwidget.AndroidRemoteViews
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.provideContent
import androidx.glance.layout.Alignment
import androidx.glance.layout.fillMaxWidth
import com.cristal.widgets.R
import com.cristal.widgets.WidgetSync
import com.cristal.widgets.data.Prefs
import com.cristal.widgets.glass.GlassRenderer
import java.util.Locale
import kotlin.math.min

class ClockWidget : GlanceAppWidget() {
    override val sizeMode: SizeMode = SizeMode.Exact

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        provideContent {
            val version by WidgetSync.version.collectAsState()
            key(version) { ClockContent(Prefs(context)) }
        }
    }
}

class ClockWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = ClockWidget()
}

@Composable
private fun ClockContent(prefs: Prefs) {
    val context = LocalContext.current
    val size = LocalSize.current
    val s = prefs.glassStyle()
    val w = size.width.value.takeIf { it > 1f } ?: 250f
    val h = size.height.value.takeIf { it > 1f } ?: 110f

    val pattern = (if (prefs.clock24h) "HH:mm" else "h:mm") + (if (prefs.clockSeconds) ":ss" else "")
    val showDate = prefs.clockShowDate && h >= 70f
    val datePattern = DateFormat.getBestDateTimePattern(Locale.getDefault(), "EEEEdMMMM")

    // La hora ocupa lo más que pueda sin salirse del cristal.
    val byWidth = (w - 28f) / (pattern.length * 0.62f)
    val byHeight = (h - 16f) * if (showDate) 0.58f else 0.78f
    val timeSize = (min(byWidth, byHeight) * s.textScale).coerceIn(14f, 160f)
    val dateSize = (timeSize * 0.22f).coerceIn(11f, 24f)

    val layout = when (prefs.clockWeight) {
        0 -> R.layout.rv_clock_light
        2 -> R.layout.rv_clock_bold
        else -> R.layout.rv_clock_regular
    }
    // TextClock se actualiza solo cada segundo/minuto sin despertar la app.
    val views = RemoteViews(context.packageName, layout).apply {
        setCharSequence(R.id.clock_time, "setFormat24Hour", pattern)
        setCharSequence(R.id.clock_time, "setFormat12Hour", pattern)
        setCharSequence(R.id.clock_date, "setFormat24Hour", datePattern)
        setCharSequence(R.id.clock_date, "setFormat12Hour", datePattern)
        setTextViewTextSize(R.id.clock_time, TypedValue.COMPLEX_UNIT_DIP, timeSize)
        setTextViewTextSize(R.id.clock_date, TypedValue.COMPLEX_UNIT_DIP, dateSize)
        setTextColor(R.id.clock_time, s.textColor)
        setTextColor(R.id.clock_date, GlassRenderer.withAlpha(s.textColor, 0.8f))
        setViewVisibility(R.id.clock_date, if (showDate) View.VISIBLE else View.GONE)
    }

    val openClock = Intent(AlarmClock.ACTION_SHOW_ALARMS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    GlassBox(s, onClick = actionStartActivity(openClock), contentAlignment = Alignment.Center) {
        AndroidRemoteViews(remoteViews = views, modifier = GlanceModifier.fillMaxWidth())
    }
}
