package com.cristal.widgets.widgets

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.ImageProvider
import androidx.glance.LocalContext
import androidx.glance.LocalSize
import androidx.glance.action.Action
import androidx.glance.action.ActionParameters
import androidx.glance.action.clickable
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.fillMaxSize
import androidx.glance.text.FontWeight
import androidx.glance.text.TextAlign
import androidx.glance.text.TextDecoration
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.cristal.widgets.MainActivity
import com.cristal.widgets.WidgetSync
import com.cristal.widgets.data.WeatherRepository
import com.cristal.widgets.glass.GlassRenderer
import com.cristal.widgets.glass.GlassStyle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Caja con fondo de cristal del tamaño exacto del widget. */
@Composable
fun GlassBox(
    style: GlassStyle,
    onClick: Action? = null,
    contentAlignment: Alignment = Alignment.TopStart,
    content: @Composable () -> Unit,
) {
    val context = LocalContext.current
    val size = LocalSize.current
    val w = size.width.value.takeIf { it > 1f } ?: 180f
    val h = size.height.value.takeIf { it > 1f } ?: 110f
    val glass = GlassRenderer.render(context, w, h, style)

    var modifier = GlanceModifier.fillMaxSize().background(ImageProvider(glass))
    if (onClick != null) modifier = modifier.clickable(onClick)
    Box(modifier = modifier, contentAlignment = contentAlignment) { content() }
}

fun textStyle(
    s: GlassStyle,
    size: Float,
    weight: FontWeight = FontWeight.Normal,
    alpha: Float = 1f,
    align: TextAlign = TextAlign.Start,
    decoration: TextDecoration? = null,
) = TextStyle(
    color = ColorProvider(Color(s.textColor).copy(alpha = alpha)),
    fontSize = (size * s.textScale).sp,
    fontWeight = weight,
    textAlign = align,
    textDecoration = decoration,
)

/** Abre la app en la pestaña indicada. */
fun openAppAction(context: Context, tab: Int): Action = actionStartActivity(
    Intent(context, MainActivity::class.java)
        .setData(Uri.parse("cristal://tab/$tab"))
        .putExtra(MainActivity.EXTRA_TAB, tab)
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
)

/** Toque = redibujar (batería, calendario). */
class UpdateAction : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        WidgetSync.updateNow(context)
    }
}

/** Toque en el clima = descargarlo otra vez. */
class RefreshWeatherAction : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        withContext(Dispatchers.IO) { runCatching { WeatherRepository.refresh(context) } }
        WidgetSync.updateNow(context)
    }
}
