package com.cristal.widgets.widgets

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import androidx.compose.runtime.Composable
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalSize
import androidx.glance.action.Action
import androidx.glance.action.ActionParameters
import androidx.glance.action.clickable
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.layout.Box
import androidx.glance.layout.ContentScale
import androidx.glance.layout.fillMaxSize
import com.cristal.widgets.MainActivity
import com.cristal.widgets.WidgetSync
import com.cristal.widgets.data.WeatherRepository
import com.cristal.widgets.data.WidgetKind
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Tamaño real del widget en dp (con valores por defecto mientras Android lo informa). */
@Composable
fun widgetSize(defaultW: Float, defaultH: Float): Pair<Float, Float> {
    val size = LocalSize.current
    val w = size.width.value.takeIf { it > 1f } ?: defaultW
    val h = size.height.value.takeIf { it > 1f } ?: defaultH
    return w to h
}

/** Widget hecho de una imagen dibujada por nosotros, con contenido opcional encima. */
@Composable
fun BitmapWidget(
    bitmap: Bitmap,
    description: String,
    onClick: Action?,
    overlay: @Composable () -> Unit = {},
) {
    var modifier = GlanceModifier.fillMaxSize()
    if (onClick != null) modifier = modifier.clickable(onClick)
    Box(modifier = modifier) {
        Image(
            provider = ImageProvider(bitmap),
            contentDescription = description,
            modifier = GlanceModifier.fillMaxSize(),
            contentScale = ContentScale.FillBounds,
        )
        overlay()
    }
}

/** Abre la app en los ajustes de un widget. */
fun openAppAction(context: Context, kind: WidgetKind): Action = actionStartActivity(
    Intent(context, MainActivity::class.java)
        .setData(Uri.parse("cristal://widget/${kind.key}"))
        .putExtra(MainActivity.EXTRA_WIDGET, kind.key)
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
)

/** Toque = redibujar (batería). */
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
