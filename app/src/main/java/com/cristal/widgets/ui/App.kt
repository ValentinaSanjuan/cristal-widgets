package com.cristal.widgets.ui

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.graphics.BitmapFactory
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.cristal.widgets.data.Prefs
import com.cristal.widgets.data.WidgetKind
import com.cristal.widgets.widgets.BatteryWidgetReceiver
import com.cristal.widgets.widgets.CalendarWidgetReceiver
import com.cristal.widgets.widgets.ClockWidgetReceiver
import com.cristal.widgets.widgets.NotesWidgetReceiver
import com.cristal.widgets.widgets.PhotoWidgetReceiver
import com.cristal.widgets.widgets.WeatherWidgetReceiver

sealed interface Screen {
    data object Home : Screen
    data class Detail(val kind: WidgetKind, val photoId: Int = -1) : Screen
    data object About : Screen
}

private val Screen.depth get() = if (this is Screen.Home) 0 else 1

/** Sube cada vez que el usuario elige una foto de fondo nueva. */
val photoVersion = mutableIntStateOf(0)

/** Espacio que ocupa la barra flotante de abajo. */
val NavBarSpace = 40.dp

@Composable
fun CristalApp(screen: Screen, onNavigate: (Screen) -> Unit) {
    val context = LocalContext.current
    val prefs = remember { Prefs(context) }
    BackHandler(enabled = screen != Screen.Home) { onNavigate(Screen.Home) }

    Box(Modifier.fillMaxSize()) {
        AppBackdrop(prefs)
        AnimatedContent(
            targetState = screen,
            transitionSpec = {
                val time = 340
                when {
                    targetState.depth > initialState.depth ->
                        (slideInHorizontally(tween(time)) { it } + fadeIn(tween(time))) togetherWith
                            (slideOutHorizontally(tween(time)) { -it / 5 } + fadeOut(tween(time)))
                    targetState.depth < initialState.depth ->
                        (slideInHorizontally(tween(time)) { -it / 5 } + fadeIn(tween(time))) togetherWith
                            (slideOutHorizontally(tween(time)) { it } + fadeOut(tween(time)))
                    else -> fadeIn(tween(220)) togetherWith fadeOut(tween(180))
                }
            },
            label = "navegación",
        ) { target ->
            when (target) {
                Screen.Home -> HomeScreen(prefs, onNavigate)
                is Screen.Detail -> DetailScreen(target.kind, prefs, target.photoId) { onNavigate(Screen.Home) }
                Screen.About -> AboutScreen { onNavigate(Screen.Home) }
            }
        }
    }
}

/** Tu fondo de prueba, muy difuminado y oscurecido: toda la app flota encima. */
@Composable
private fun AppBackdrop(prefs: Prefs) {
    val context = LocalContext.current
    val index = prefs.previewWallpaper
    val version = photoVersion.intValue
    val photo = remember(index, version) {
        if (index == Wallpapers.PHOTO) {
            runCatching {
                BitmapFactory.decodeFile(Wallpapers.photoFile(context).path, BitmapFactory.Options().apply { inSampleSize = 4 })
                    ?.asImageBitmap()
            }.getOrNull()
        } else null
    }
    val colors = Wallpapers.presets.getOrNull(index)?.second ?: Wallpapers.presets.first().second
    Box(Modifier.fillMaxSize().background(Color(0xFF0B0B10))) {
        if (photo != null) {
            Image(photo, null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize().blur(60.dp))
        } else {
            Box(Modifier.fillMaxSize().blur(60.dp).background(Brush.linearGradient(colors)))
        }
        Box(
            Modifier.fillMaxSize().background(
                Brush.verticalGradient(
                    listOf(Color.Black.copy(alpha = 0.45f), Color.Black.copy(alpha = 0.72f), Color.Black.copy(alpha = 0.9f))
                )
            )
        )
    }
}

fun receiverFor(kind: WidgetKind): Class<*> = when (kind) {
    WidgetKind.CLOCK -> ClockWidgetReceiver::class.java
    WidgetKind.WEATHER -> WeatherWidgetReceiver::class.java
    WidgetKind.BATTERY -> BatteryWidgetReceiver::class.java
    WidgetKind.CALENDAR -> CalendarWidgetReceiver::class.java
    WidgetKind.NOTES -> NotesWidgetReceiver::class.java
    WidgetKind.PHOTO -> PhotoWidgetReceiver::class.java
}

fun canPinWidgets(context: Context): Boolean =
    AppWidgetManager.getInstance(context).isRequestPinAppWidgetSupported

/** Muestra el diálogo del sistema para poner el widget en la pantalla de inicio. */
fun pinWidget(context: Context, kind: WidgetKind) {
    runCatching {
        AppWidgetManager.getInstance(context)
            .requestPinAppWidget(ComponentName(context, receiverFor(kind)), null, null)
    }
}

/** Tamaño con el que cada widget aparece en la galería. */
fun gallerySize(kind: WidgetKind): PreviewSize = when (kind) {
    WidgetKind.BATTERY, WidgetKind.NOTES, WidgetKind.PHOTO -> PreviewSize.SMALL
    else -> PreviewSize.MEDIUM
}
