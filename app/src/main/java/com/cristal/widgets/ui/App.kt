package com.cristal.widgets.ui

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import com.cristal.widgets.data.Prefs
import com.cristal.widgets.data.WidgetKind
import com.cristal.widgets.widgets.BatteryWidgetReceiver
import com.cristal.widgets.widgets.CalendarWidgetReceiver
import com.cristal.widgets.widgets.ClockWidgetReceiver
import com.cristal.widgets.widgets.NotesWidgetReceiver
import com.cristal.widgets.widgets.WeatherWidgetReceiver

sealed interface Screen {
    data object Home : Screen
    data class Detail(val kind: WidgetKind) : Screen
    data object Glass : Screen
    data object About : Screen
}

private val Screen.depth get() = if (this is Screen.Home) 0 else 1

/** Sube cada vez que el usuario elige una foto de fondo nueva. */
val photoVersion = mutableIntStateOf(0)

@Composable
fun CristalApp(screen: Screen, onNavigate: (Screen) -> Unit) {
    val context = LocalContext.current
    val prefs = remember { Prefs(context) }
    val ios = LocalIos.current
    BackHandler(enabled = screen != Screen.Home) { onNavigate(Screen.Home) }

    Box(Modifier.fillMaxSize().background(ios.background)) {
        AnimatedContent(
            targetState = screen,
            transitionSpec = {
                val forward = targetState.depth > initialState.depth
                val time = 320
                if (forward) {
                    (slideInHorizontally(tween(time)) { it } + fadeIn(tween(time))) togetherWith
                        (slideOutHorizontally(tween(time)) { -it / 4 } + fadeOut(tween(time)))
                } else {
                    (slideInHorizontally(tween(time)) { -it / 4 } + fadeIn(tween(time))) togetherWith
                        (slideOutHorizontally(tween(time)) { it } + fadeOut(tween(time)))
                }
            },
            label = "navegación",
        ) { target ->
            when (target) {
                Screen.Home -> HomeScreen(prefs, onNavigate)
                is Screen.Detail -> DetailScreen(target.kind, prefs) { onNavigate(Screen.Home) }
                Screen.Glass -> GlassScreen(prefs) { onNavigate(Screen.Home) }
                Screen.About -> AboutScreen { onNavigate(Screen.Home) }
            }
        }
    }
}

fun receiverFor(kind: WidgetKind): Class<*> = when (kind) {
    WidgetKind.CLOCK -> ClockWidgetReceiver::class.java
    WidgetKind.WEATHER -> WeatherWidgetReceiver::class.java
    WidgetKind.BATTERY -> BatteryWidgetReceiver::class.java
    WidgetKind.CALENDAR -> CalendarWidgetReceiver::class.java
    WidgetKind.NOTES -> NotesWidgetReceiver::class.java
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
    WidgetKind.BATTERY, WidgetKind.NOTES -> PreviewSize.SMALL
    else -> PreviewSize.MEDIUM
}
