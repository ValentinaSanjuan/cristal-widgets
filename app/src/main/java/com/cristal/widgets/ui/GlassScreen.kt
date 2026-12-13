package com.cristal.widgets.ui

import android.graphics.Color as AColor
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.cristal.widgets.data.Prefs
import com.cristal.widgets.data.WidgetKind
import kotlin.math.roundToInt

private data class GlassPreset(val name: String, val tint: Int, val opacity: Float, val border: Float, val sheen: Float)

private val PRESETS = listOf(
    GlassPreset("Cristal", AColor.WHITE, 0.14f, 0.55f, 0.65f),
    GlassPreset("Claro", AColor.WHITE, 0.04f, 0.45f, 0.4f),
    GlassPreset("Escarcha", AColor.WHITE, 0.32f, 0.75f, 0.85f),
    GlassPreset("Ahumado", AColor.BLACK, 0.30f, 0.30f, 0.35f),
    GlassPreset("Invisible", AColor.WHITE, 0f, 0f, 0f),
)

private val TINTS = listOf(
    0xFFFFFFFF, 0xFF000000, 0xFF8AB4FF, 0xFFC9A7FF, 0xFFFF9EC7, 0xFF7EF2D0, 0xFFFFD27A, 0xFFFF8A65,
).map { it.toInt() }

@Composable
fun GlassScreen(prefs: Prefs, asTab: Boolean = false, onBack: () -> Unit) {
    val ios = LocalIos.current
    var hue by remember { mutableFloatStateOf(hueOf(prefs.tint)) }
    Column(Modifier.fillMaxSize().background(ios.background)) {
        if (!asTab) TopBar("Cristal", "Widgets", onBack)
        LazyColumn(contentPadding = PaddingValues(bottom = NavBarSpace)) {
            if (asTab) item { LargeTitle("Cristal", "El fondo de vidrio de todos los widgets") }
            item {
                WallpaperStage(prefs, Modifier.padding(horizontal = 16.dp, vertical = 8.dp), height = 200.dp, photoVersion = photoVersion.intValue) {
                    Row(Modifier.fillMaxWidth().padding(16.dp), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                        WidgetPreview(WidgetKind.WEATHER, PreviewSize.SMALL, prefs, Modifier.weight(1f))
                        WidgetPreview(WidgetKind.BATTERY, PreviewSize.SMALL, prefs, Modifier.weight(1f))
                    }
                }
            }
            item {
                Group(header = "Estilos rápidos") {
                    val selected = PRESETS.indexOfFirst {
                        it.tint == prefs.tint && it.opacity == prefs.opacity && it.border == prefs.borderOpacity && it.sheen == prefs.sheen
                    }
                    SegmentedCell(PRESETS.map { it.name }, selected) {
                        val p = PRESETS[it]
                        prefs.tint = p.tint
                        prefs.opacity = p.opacity
                        prefs.borderOpacity = p.border
                        prefs.sheen = p.sheen
                        hue = hueOf(p.tint)
                    }
                }
            }
            item {
                Group(header = "Cristal") {
                    SliderCell("Opacidad", prefs.opacity, 0f..0.85f, pct(prefs.opacity)) { prefs.opacity = it }
                    Separator()
                    SliderCell("Reflejo", prefs.sheen, 0f..1f, pct(prefs.sheen)) { prefs.sheen = it }
                    Separator()
                    SliderCell("Borde brillante", prefs.borderOpacity, 0f..1f, pct(prefs.borderOpacity)) { prefs.borderOpacity = it }
                    Separator()
                    SliderCell("Esquinas", prefs.cornerRadius, 0f..44f, "${prefs.cornerRadius.roundToInt()}") { prefs.cornerRadius = it }
                }
            }
            item {
                Group(header = "Color del cristal", footer = "Se aplica a todos los widgets. El color y la fuente del texto se eligen en cada widget.") {
                    SwatchRow(TINTS, prefs.tint) {
                        prefs.tint = it
                        hue = hueOf(it)
                    }
                    Separator()
                    HueCell(hue) {
                        hue = it
                        prefs.tint = AColor.HSVToColor(floatArrayOf(it, 0.45f, 1f))
                    }
                }
            }
            item { Spacer(Modifier.navigationBarsPadding()) }
        }
    }
}

private fun pct(v: Float) = "${(v * 100).roundToInt()} %"
