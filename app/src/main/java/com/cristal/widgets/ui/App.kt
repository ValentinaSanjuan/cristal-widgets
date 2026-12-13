package com.cristal.widgets.ui

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.graphics.BitmapFactory
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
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
    data class Detail(val kind: WidgetKind) : Screen
    data object Glass : Screen
    data object About : Screen
}

private val Screen.depth get() = if (this is Screen.Detail) 1 else 0

/** Sube cada vez que el usuario elige una foto de fondo nueva. */
val photoVersion = mutableIntStateOf(0)

/** Espacio que ocupa la barra flotante de abajo. */
val NavBarSpace = 110.dp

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
                is Screen.Detail -> DetailScreen(target.kind, prefs) { onNavigate(Screen.Home) }
                Screen.Glass -> GlassScreen(prefs, asTab = true) { onNavigate(Screen.Home) }
                Screen.About -> AboutScreen(asTab = true) { onNavigate(Screen.Home) }
            }
        }
        AnimatedVisibility(
            visible = screen !is Screen.Detail,
            enter = slideInVertically(spring(dampingRatio = 0.8f)) { it } + fadeIn(),
            exit = slideOutVertically { it } + fadeOut(),
            modifier = Modifier.align(Alignment.BottomCenter),
        ) {
            FloatingNav(screen, onNavigate)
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

/** Barra flotante tipo píldora con las secciones principales. */
@Composable
private fun FloatingNav(screen: Screen, onNavigate: (Screen) -> Unit) {
    val tabs = listOf(
        Triple(Screen.Home, "Widgets", "▦"),
        Triple(Screen.Glass, "Cristal", "◐"),
        Triple(Screen.About, "Info", "i"),
    )
    Row(
        Modifier
            .navigationBarsPadding()
            .padding(bottom = 14.dp)
            .clip(CircleShape)
            .background(Color(0xE61C1C22))
            .border(0.5.dp, Color.White.copy(alpha = 0.14f), CircleShape)
            .padding(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        tabs.forEach { (target, label, icon) ->
            val selected = screen == target
            val bg by animateColorAsState(if (selected) Color.White else Color.Transparent, label = "pestaña")
            val fg by animateColorAsState(if (selected) Color(0xFF111114) else Color.White.copy(alpha = 0.75f), label = "texto")
            Row(
                Modifier
                    .clip(CircleShape)
                    .background(bg)
                    .bouncyClick { onNavigate(target) }
                    .padding(horizontal = 18.dp, vertical = 11.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(icon, style = IosType.callout, color = fg)
                Spacer(Modifier.width(7.dp))
                Text(label, style = IosType.subhead.copy(fontWeight = FontWeight.SemiBold), color = fg)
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
