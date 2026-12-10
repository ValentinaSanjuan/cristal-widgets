package com.cristal.widgets.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.cristal.widgets.data.Prefs
import com.cristal.widgets.data.WidgetKind

@Composable
fun HomeScreen(prefs: Prefs, onNavigate: (Screen) -> Unit) {
    val ios = LocalIos.current
    LazyColumn(
        Modifier.fillMaxSize().background(ios.background),
        contentPadding = PaddingValues(bottom = 40.dp),
    ) {
        item { LargeTitle("Widgets", "Toca uno para personalizarlo") }
        items(WidgetKind.entries) { kind ->
            GalleryCard(kind, prefs) { onNavigate(Screen.Detail(kind)) }
        }
        item {
            Group(header = "General") {
                NavCell("Cristal", subtitle = "Opacidad, brillo, borde y esquinas",
                    leading = { SettingsIcon("◐", Color(0xFF0A84FF)) }) { onNavigate(Screen.Glass) }
                Separator(58.dp)
                NavCell("Acerca de", leading = { SettingsIcon("i", Color(0xFF8E8E93)) }) { onNavigate(Screen.About) }
            }
        }
        item {
            Group(
                header = "Fondo de prueba",
                footer = "Sólo cambia el fondo de las vistas previas. Elige una foto parecida a tu fondo de pantalla para ver cómo quedará.",
            ) { WallpaperPicker(prefs) }
        }
        item { Spacer(Modifier.navigationBarsPadding()) }
    }
}

@Composable
private fun GalleryCard(kind: WidgetKind, prefs: Prefs, onClick: () -> Unit) {
    val ios = LocalIos.current
    Column(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp)
            .clip(RoundedCornerShape(28.dp))
            .clickable(onClick = onClick),
    ) {
        WallpaperStage(prefs, height = 196.dp, photoVersion = photoVersion.intValue) {
            WidgetPreview(kind, gallerySize(kind), prefs, Modifier.padding(16.dp))
        }
        Row(Modifier.padding(start = 6.dp, end = 6.dp, top = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(kind.title, style = IosType.headline, color = ios.label)
                Text(kind.subtitle, style = IosType.footnote, color = ios.secondary)
            }
            Text("›", style = IosType.title2.copy(fontWeight = FontWeight.Normal), color = ios.tertiary)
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
                .then(if (selected) Modifier.border(2.5.dp, ios.accent, RoundedCornerShape(14.dp)).padding(4.dp) else Modifier)
                .clip(RoundedCornerShape(11.dp))
                .then(fill)
                .clickable(onClick = onClick),
            contentAlignment = Alignment.Center,
        ) {
            if (name == "Tu foto") Text("+", style = IosType.title2, color = ios.accent)
        }
        Spacer(Modifier.height(5.dp))
        Text(name, style = IosType.caption, color = if (selected) ios.accent else ios.secondary, maxLines = 1)
    }
}
