package com.cristal.widgets.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.cristal.widgets.data.Prefs
import com.cristal.widgets.data.WidgetKind
import kotlinx.coroutines.launch
import kotlin.math.absoluteValue

@Composable
fun HomeScreen(prefs: Prefs, onNavigate: (Screen) -> Unit) {
    val ios = LocalIos.current
    val kinds = WidgetKind.entries
    val pager = rememberPagerState { kinds.size }
    val scope = rememberCoroutineScope()

    LazyColumn(
        Modifier.fillMaxSize().background(ios.background),
        contentPadding = PaddingValues(bottom = NavBarSpace),
    ) {
        item {
            Row(verticalAlignment = Alignment.Bottom) {
                Box(Modifier.weight(1f)) { LargeTitle("Widgets", "Desliza para verlos y toca para personalizar") }
                Box(
                    Modifier
                        .padding(end = 20.dp, bottom = 14.dp)
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.12f))
                        .bouncyClick { onNavigate(Screen.About) },
                    contentAlignment = Alignment.Center,
                ) { Text("i", style = IosType.headline, color = Color.White) }
            }
        }

        // ---- Carrusel de widgets sobre el fondo de prueba ----
        item {
            Column(Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                WallpaperStage(prefs, height = 290.dp, photoVersion = photoVersion.intValue) {
                    HorizontalPager(
                        state = pager,
                        contentPadding = PaddingValues(horizontal = 26.dp),
                        pageSpacing = 14.dp,
                        modifier = Modifier.fillMaxSize(),
                    ) { page ->
                        val distance = ((pager.currentPage - page) + pager.currentPageOffsetFraction).absoluteValue.coerceIn(0f, 1f)
                        Box(
                            Modifier
                                .fillMaxSize()
                                .graphicsLayer {
                                    val s = 1f - 0.12f * distance
                                    scaleX = s
                                    scaleY = s
                                    alpha = 1f - 0.45f * distance
                                }
                                .bouncyClick { onNavigate(Screen.Detail(kinds[page])) },
                            contentAlignment = Alignment.Center,
                        ) {
                            WidgetPreview(kinds[page], gallerySize(kinds[page]), prefs)
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
                PageDots(kinds.size, pager.currentPage) { scope.launch { pager.animateScrollToPage(it) } }
                Spacer(Modifier.height(10.dp))
                AnimatedContent(
                    targetState = kinds[pager.currentPage],
                    transitionSpec = { fadeIn() togetherWith fadeOut() },
                    label = "nombre",
                ) { kind ->
                    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(kind.title, style = IosType.title2, color = ios.label)
                        Text(kind.subtitle, style = IosType.subhead, color = ios.secondary)
                        Spacer(Modifier.height(14.dp))
                        PillButton("Personalizar") { onNavigate(Screen.Detail(kind)) }
                    }
                }
            }
        }

        // ---- Todos los widgets en lista ----
        item {
            Group(header = "Todos") {
                kinds.forEachIndexed { i, kind ->
                    if (i > 0) Separator(58.dp)
                    NavCell(kind.title, subtitle = kind.subtitle, leading = { SettingsIcon(symbolFor(kind), colorFor(kind)) }) {
                        onNavigate(Screen.Detail(kind))
                    }
                }
            }
        }
        item {
            Group(
                header = "Fondo de prueba",
                footer = "Cambia el fondo de las vistas previas y de toda la app. Elige una foto parecida a tu fondo de pantalla para ver cómo quedarán los widgets.",
            ) { WallpaperPicker(prefs) }
        }
        item { Spacer(Modifier.navigationBarsPadding()) }
    }
}

private fun symbolFor(kind: WidgetKind) = when (kind) {
    WidgetKind.CLOCK -> "◷"
    WidgetKind.WEATHER -> "☁"
    WidgetKind.BATTERY -> "▮"
    WidgetKind.CALENDAR -> "▦"
    WidgetKind.NOTES -> "✓"
    WidgetKind.PHOTO -> "▣"
}

private fun colorFor(kind: WidgetKind) = when (kind) {
    WidgetKind.CLOCK -> Color(0xFF1C1C1E)
    WidgetKind.WEATHER -> Color(0xFF32ADE6)
    WidgetKind.BATTERY -> Color(0xFF34C759)
    WidgetKind.CALENDAR -> Color(0xFFFF3B30)
    WidgetKind.NOTES -> Color(0xFFFF9500)
    WidgetKind.PHOTO -> Color(0xFFBF5AF2)
}

@Composable
private fun PageDots(count: Int, current: Int, onSelect: (Int) -> Unit) {
    val ios = LocalIos.current
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
        repeat(count) { i ->
            val selected = i == current
            val width by animateDpAsState(if (selected) 20.dp else 7.dp, spring(dampingRatio = 0.7f), label = "punto")
            val color by animateColorAsState(if (selected) ios.label else ios.tertiary, label = "color")
            Box(
                Modifier
                    .padding(horizontal = 3.dp)
                    .size(width, 7.dp)
                    .clip(CircleShape)
                    .background(color)
                    .bouncyClick { onSelect(i) },
            )
        }
    }
}

@Composable
fun WallpaperPicker(prefs: Prefs) {
    val ios = LocalIos.current
    val context = LocalContext.current
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null && Wallpapers.savePhoto(context, uri)) {
            prefs.previewWallpaper = Wallpapers.PHOTO
            photoVersion.intValue++
        }
    }
    LazyRow(
        Modifier.fillMaxWidth().padding(vertical = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        contentPadding = PaddingValues(horizontal = 16.dp),
    ) {
        itemsIndexed(Wallpapers.presets) { i, (name, colors) ->
            WallpaperThumb(name, prefs.previewWallpaper == i, Modifier.background(Brush.linearGradient(colors))) {
                prefs.previewWallpaper = i
            }
        }
        item {
            WallpaperThumb("Tu foto", prefs.previewWallpaper == Wallpapers.PHOTO, Modifier.background(ios.fill)) {
                picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
            }
        }
    }
}

@Composable
private fun WallpaperThumb(name: String, selected: Boolean, fill: Modifier, onClick: () -> Unit) {
    val ios = LocalIos.current
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.width(62.dp)) {
        Box(
            Modifier
                .size(56.dp, 96.dp)
                .bouncyClick(onClick)
                .then(if (selected) Modifier.border(2.5.dp, ios.accent, RoundedCornerShape(14.dp)).padding(4.dp) else Modifier)
                .clip(RoundedCornerShape(11.dp))
                .then(fill),
            contentAlignment = Alignment.Center,
        ) {
            if (name == "Tu foto") Text("+", style = IosType.title2, color = ios.accent)
        }
        Spacer(Modifier.height(5.dp))
        Text(name, style = IosType.caption, color = if (selected) ios.accent else ios.secondary, maxLines = 1)
    }
}
