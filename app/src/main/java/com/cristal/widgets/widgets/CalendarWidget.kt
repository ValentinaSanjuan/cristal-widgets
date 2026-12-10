package com.cristal.widgets.widgets

import android.content.Context
import android.content.Intent
import android.provider.CalendarContract
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.LocalContext
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.lazy.LazyColumn
import androidx.glance.appwidget.lazy.items
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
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
import androidx.glance.text.TextAlign
import com.cristal.widgets.MainActivity
import com.cristal.widgets.WidgetSync
import com.cristal.widgets.data.CalEvent
import com.cristal.widgets.data.CalendarRepository
import com.cristal.widgets.data.Prefs
import com.cristal.widgets.glass.GlassStyle
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

class CalendarWidget : GlanceAppWidget() {
    override val sizeMode: SizeMode = SizeMode.Exact

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        provideContent {
            val version by WidgetSync.version.collectAsState()
            key(version) { CalendarContent(Prefs(context)) }
        }
    }
}

class CalendarWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = CalendarWidget()
}

private fun calendarIntent(timeMs: Long): Intent = Intent(
    Intent.ACTION_VIEW,
    CalendarContract.CONTENT_URI.buildUpon().appendPath("time").appendPath(timeMs.toString()).build(),
).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

@Composable
private fun CalendarContent(prefs: Prefs) {
    val context = LocalContext.current
    val s = prefs.glassStyle()

    if (!CalendarRepository.hasPermission(context)) {
        GlassBox(s, onClick = openAppAction(context, MainActivity.TAB_CALENDAR), contentAlignment = Alignment.Center) {
            Text(
                "📅  Toca para permitir el acceso a tu calendario",
                style = textStyle(s, 13f, align = TextAlign.Center),
                modifier = GlanceModifier.padding(14.dp),
            )
        }
        return
    }

    val events = CalendarRepository.upcoming(context, prefs.calendarDays, prefs.calendarMax)
    val today = LocalDate.now()
    val locale = Locale.getDefault()
    val weekday = today.format(DateTimeFormatter.ofPattern("EEEE", locale)).replaceFirstChar { it.uppercase() }
    val month = today.format(DateTimeFormatter.ofPattern("MMMM", locale)).replaceFirstChar { it.uppercase() }

    GlassBox(s, onClick = actionStartActivity(calendarIntent(System.currentTimeMillis()))) {
        Column(modifier = GlanceModifier.fillMaxSize().padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(today.dayOfMonth.toString(), style = textStyle(s, 28f, FontWeight.Medium))
                Spacer(GlanceModifier.width(10.dp))
                Column {
                    Text(weekday, style = textStyle(s, 13f, FontWeight.Medium))
                    Text(month, style = textStyle(s, 11f, alpha = 0.7f))
                }
            }
            Spacer(GlanceModifier.height(8.dp))
            if (events.isEmpty()) {
                Text("Sin eventos próximos ✨", style = textStyle(s, 13f, alpha = 0.8f))
            } else {
                LazyColumn(modifier = GlanceModifier.fillMaxWidth().defaultWeight()) {
                    items(events) { event -> EventRow(event, s, prefs.clock24h) }
                }
            }
        }
    }
}

@Composable
private fun EventRow(e: CalEvent, s: GlassStyle, use24h: Boolean) {
    Row(
        modifier = GlanceModifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
            .clickable(actionStartActivity(calendarIntent(e.begin))),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = GlanceModifier.width(3.dp).height(30.dp)
                .background(Color(e.color)).cornerRadius(2.dp),
        ) {}
        Spacer(GlanceModifier.width(8.dp))
        Column(modifier = GlanceModifier.defaultWeight()) {
            Text(e.title, style = textStyle(s, 13f, FontWeight.Medium), maxLines = 1)
            Text(CalendarRepository.label(e, use24h), style = textStyle(s, 11f, alpha = 0.72f), maxLines = 1)
        }
    }
}
