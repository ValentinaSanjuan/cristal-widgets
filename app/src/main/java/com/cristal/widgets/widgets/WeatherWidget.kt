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
import androidx.glance.LocalSize
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.provideContent
import androidx.glance.layout.Alignment
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextAlign
import com.cristal.widgets.MainActivity
import com.cristal.widgets.WidgetSync
import com.cristal.widgets.data.Prefs
import com.cristal.widgets.data.WeatherCodes
import kotlin.math.roundToInt

class WeatherWidget : GlanceAppWidget() {
    override val sizeMode: SizeMode = SizeMode.Exact

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        provideContent {
            val version by WidgetSync.version.collectAsState()
            key(version) { WeatherContent(Prefs(context)) }
        }
    }
}

class WeatherWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = WeatherWidget()
}

@Composable
private fun WeatherContent(prefs: Prefs) {
    val context = LocalContext.current
    val size = LocalSize.current
    val s = prefs.glassStyle()
    val w = size.width.value
    val h = size.height.value
    val data = prefs.weather()
    val city = prefs.cityName ?: ""

    if (prefs.latitude == null) {
        GlassBox(s, onClick = openAppAction(context, MainActivity.TAB_WEATHER), contentAlignment = Alignment.Center) {
            Text(
                "🌤️  Toca para elegir tu ciudad",
                style = textStyle(s, 13f, align = TextAlign.Center),
                modifier = GlanceModifier.padding(12.dp),
            )
        }
        return
    }

    GlassBox(s, onClick = actionRunCallback<RefreshWeatherAction>(), contentAlignment = Alignment.CenterStart) {
        if (data == null) {
            Text(
                "Cargando el clima de $city…",
                style = textStyle(s, 13f, alpha = 0.85f),
                modifier = GlanceModifier.padding(16.dp),
            )
        } else {
            val compact = h < 100f
            val wide = w >= 200f
            val unit = if (data.fahrenheit) "mph" else "km/h"
            Column(
                modifier = GlanceModifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(WeatherCodes.emoji(data.code, data.isDay), style = textStyle(s, if (compact) 24f else 32f))
                    Spacer(GlanceModifier.width(10.dp))
                    Text(
                        "${data.temp.roundToInt()}°",
                        style = textStyle(s, if (compact) 28f else 40f, FontWeight.Medium),
                    )
                    if (!compact && wide) {
                        Spacer(GlanceModifier.defaultWeight())
                        Column(horizontalAlignment = Alignment.End) {
                            Text("↑ ${data.max.roundToInt()}°", style = textStyle(s, 12f, alpha = 0.85f))
                            Text("↓ ${data.min.roundToInt()}°", style = textStyle(s, 12f, alpha = 0.7f))
                        }
                    }
                }
                Text(
                    if (compact) city else "${WeatherCodes.describe(data.code)} · $city",
                    style = textStyle(s, 12f, alpha = 0.8f),
                    maxLines = 1,
                )
                if (!compact && prefs.weatherDetails && h >= 140f) {
                    Spacer(GlanceModifier.height(6.dp))
                    Text(
                        "Sensación ${data.feels.roundToInt()}° · 💧 ${data.humidity}% · 💨 ${data.wind.roundToInt()} $unit",
                        style = textStyle(s, 11f, alpha = 0.75f),
                        maxLines = 2,
                    )
                }
            }
        }
    }
}
