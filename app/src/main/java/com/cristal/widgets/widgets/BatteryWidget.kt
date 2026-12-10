package com.cristal.widgets.widgets

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.LocalContext
import androidx.glance.LocalSize
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.LinearProgressIndicator
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.actionRunCallback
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
import androidx.glance.unit.ColorProvider
import com.cristal.widgets.WidgetSync
import com.cristal.widgets.data.BatteryReader
import com.cristal.widgets.data.Prefs
import kotlin.math.min

class BatteryWidget : GlanceAppWidget() {
    override val sizeMode: SizeMode = SizeMode.Exact

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        provideContent {
            val version by WidgetSync.version.collectAsState()
            key(version) { BatteryContent(Prefs(context)) }
        }
    }
}

class BatteryWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = BatteryWidget()
}

@Composable
private fun BatteryContent(prefs: Prefs) {
    val context = LocalContext.current
    val size = LocalSize.current
    val s = prefs.glassStyle()
    val info = BatteryReader.read(context)
    val h = size.height.value
    val w = size.width.value

    val accent = if (prefs.batteryLevelColors) {
        when {
            info.charging -> 0xFF5EEAD4
            info.level > 50 -> 0xFF4ADE80
            info.level > 20 -> 0xFFFBBF24
            else -> 0xFFF87171
        }.toInt()
    } else {
        s.textColor
    }
    val big = (min(w * 0.22f, h * 0.32f)).coerceIn(20f, 44f)

    GlassBox(s, onClick = actionRunCallback<UpdateAction>()) {
        Column(
            modifier = GlanceModifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(if (info.charging) "⚡" else "🔋", style = textStyle(s, big * 0.6f))
                Spacer(GlanceModifier.width(6.dp))
                Text("${info.level}%", style = textStyle(s, big, FontWeight.Medium))
            }
            Spacer(GlanceModifier.height(8.dp))
            LinearProgressIndicator(
                progress = info.level / 100f,
                modifier = GlanceModifier.fillMaxWidth().height(8.dp),
                color = ColorProvider(Color(accent)),
                backgroundColor = ColorProvider(Color(s.textColor).copy(alpha = 0.18f)),
            )
            if (h >= 100f) {
                Spacer(GlanceModifier.height(6.dp))
                Text(
                    if (info.charging) "Cargando" else "Batería",
                    style = textStyle(s, 12f, alpha = 0.75f),
                )
            }
        }
    }
}
