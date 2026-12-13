package com.cristal.widgets.ui

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.cristal.widgets.WidgetSync
import com.cristal.widgets.data.BatteryReader
import com.cristal.widgets.data.CalEvent
import com.cristal.widgets.data.CalendarRepository
import com.cristal.widgets.data.Note
import com.cristal.widgets.data.PhotoStore
import com.cristal.widgets.data.Prefs
import com.cristal.widgets.data.WeatherData
import com.cristal.widgets.data.WidgetKind
import com.cristal.widgets.render.BatteryRender
import com.cristal.widgets.render.CalendarRender
import com.cristal.widgets.render.ClockRender
import com.cristal.widgets.render.NotesRender
import com.cristal.widgets.render.PhotoRender
import com.cristal.widgets.render.WeatherRender
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.io.File
import java.time.LocalDate
import java.time.ZoneId
import kotlin.math.min

/** Tamaños de widget como en iOS (en dp, para un teléfono de ~390 dp de ancho). */
enum class PreviewSize(val label: String, val w: Float, val h: Float) {
    SMALL("Pequeño", 158f, 158f),
    MEDIUM("Mediano", 338f, 158f),
    LARGE("Grande", 338f, 354f),
}

/** Fondos para probar cómo se ven los widgets. */
object Wallpapers {
    val presets: List<Pair<String, List<Color>>> = listOf(
        "Aurora" to listOf(Color(0xFF5B3CC4), Color(0xFFE0569B), Color(0xFFFFA36C)),
        "Océano" to listOf(Color(0xFF0B3D91), Color(0xFF1C8FD6), Color(0xFF6FE3E1)),
        "Atardecer" to listOf(Color(0xFFFF7E5F), Color(0xFFFEB47B), Color(0xFFFFE29F)),
        "Bosque" to listOf(Color(0xFF0F3D2E), Color(0xFF2E7D5B), Color(0xFFA8E6A1)),
        "Noche" to listOf(Color(0xFF0B0F2B), Color(0xFF1E2A5A), Color(0xFF4B3F8F)),
        "Pastel" to listOf(Color(0xFFFBD3E9), Color(0xFFBBD2FF), Color(0xFFC9F2E7)),
    )
    const val PHOTO = -1

    fun photoFile(context: Context) = File(context.filesDir, "preview_bg.jpg")

    /** Copia la foto elegida, reducida, para usarla de fondo. */
    fun savePhoto(context: Context, uri: Uri): Boolean = runCatching {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
        var sample = 1
        while (bounds.outWidth / sample > 1600 || bounds.outHeight / sample > 1600) sample *= 2
        val opts = BitmapFactory.Options().apply { inSampleSize = sample }
        val bmp = context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, opts) }
            ?: return false
        photoFile(context).outputStream().use { bmp.compress(Bitmap.CompressFormat.JPEG, 88, it) }
        true
    }.getOrDefault(false)
}

/** Fondo de pantalla de prueba con esquinas redondeadas. */
@Composable
fun WallpaperStage(prefs: Prefs, modifier: Modifier = Modifier, height: Dp, photoVersion: Int = 0, content: @Composable BoxScope.() -> Unit) {
    val context = LocalContext.current
    val index = prefs.previewWallpaper
    val photo = remember(index, photoVersion) {
        if (index == Wallpapers.PHOTO) {
            runCatching { BitmapFactory.decodeFile(Wallpapers.photoFile(context).path)?.asImageBitmap() }.getOrNull()
        } else null
    }
    val colors = Wallpapers.presets.getOrNull(index)?.second ?: Wallpapers.presets.first().second
    Box(
        modifier
            .fillMaxWidth()
            .height(height)
            .clip(RoundedCornerShape(28.dp))
            .background(Brush.linearGradient(colors)),
        contentAlignment = Alignment.Center,
    ) {
        if (photo != null) {
            Image(photo, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
        }
        content()
    }
}

private fun sampleEvents(): List<CalEvent> {
    val zone = ZoneId.systemDefault()
    fun at(h: Int, m: Int) = LocalDate.now().atTime(h, m).atZone(zone).toInstant().toEpochMilli()
    val now = System.currentTimeMillis()
    return listOf(
        CalEvent("Reunión de equipo", maxOf(now + 3_600_000, at(10, 0)), maxOf(now + 7_200_000, at(11, 0)), false, 0xFF0A84FF.toInt()),
        CalEvent("Almuerzo con Sofía", maxOf(now + 10_800_000, at(13, 0)), maxOf(now + 14_400_000, at(14, 0)), false, 0xFF30D158.toInt()),
        CalEvent("Gimnasio", maxOf(now + 18_000_000, at(18, 30)), maxOf(now + 21_600_000, at(19, 30)), false, 0xFFFF9F0A.toInt()),
    )
}

private val sampleNotes = listOf(
    Note("Comprar leche"),
    Note("Pagar el internet"),
    Note("Estudiar para el parcial"),
    Note("Llamar a mamá", done = true),
)

fun renderPreview(context: Context, prefs: Prefs, kind: WidgetKind, size: PreviewSize, now: Long): Bitmap = when (kind) {
    WidgetKind.CLOCK -> ClockRender.preview(context, prefs, size.w, size.h, now)
    WidgetKind.WEATHER -> WeatherRender.render(
        context, prefs, size.w, size.h,
        prefs.weatherData() ?: WeatherData.sample(),
        prefs.cityName ?: "Tu ciudad",
        null,
    )
    WidgetKind.BATTERY -> BatteryRender.render(context, prefs, size.w, size.h, BatteryReader.read(context))
    WidgetKind.CALENDAR -> CalendarRender.render(
        context, prefs, size.w, size.h,
        if (CalendarRepository.hasPermission(context)) {
            CalendarRepository.upcoming(context, prefs.calendarDays, prefs.calendarMax)
        } else {
            sampleEvents()
        },
    )
    WidgetKind.NOTES -> NotesRender.preview(context, prefs, size.w, size.h, prefs.notes().ifEmpty { sampleNotes })
    WidgetKind.PHOTO -> {
        val id = PhotoStore.widgetIds(context).firstOrNull()
        val file = id?.let { PhotoStore.current(context, it) }
        PhotoRender.render(
            context, prefs, size.w, size.h, file,
            crop = if (id != null && file != null) PhotoStore.crop(context, id, file) else com.cristal.widgets.data.Crop(),
            frame = id?.let { PhotoStore.frame(context, it) } ?: true,
            message = "Tus fotos aquí",
        )
    }
}

/**
 * Vista previa exacta: usa el mismo dibujo que el widget real. Se dibuja en segundo
 * plano y mantiene la imagen anterior mientras tanto, para que mover un control sea fluido.
 */
@Composable
fun WidgetPreview(kind: WidgetKind, size: PreviewSize, prefs: Prefs, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val stamp = prefs.stamp()
    val version by WidgetSync.version.collectAsState()
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    if (kind == WidgetKind.CLOCK) {
        LaunchedEffect(Unit) {
            while (true) {
                delay(1000 - System.currentTimeMillis() % 1000)
                now = System.currentTimeMillis()
            }
        }
    }
    val tick = if (kind == WidgetKind.CLOCK) now / 1000 else 0L
    val bitmap by produceState<ImageBitmap?>(initialValue = null, stamp, version, size, tick) {
        delay(12) // agrupa cambios muy seguidos (deslizadores)
        value = withContext(Dispatchers.Default) {
            runCatching { renderPreview(context, prefs, kind, size, System.currentTimeMillis()).asImageBitmap() }.getOrNull()
        } ?: value
    }
    BoxWithConstraints(modifier, contentAlignment = Alignment.Center) {
        val scale = min(1f, maxWidth.value / size.w)
        val boxModifier = Modifier.size((size.w * scale).dp, (size.h * scale).dp)
        val current = bitmap
        if (current != null) {
            Image(current, contentDescription = kind.title, modifier = boxModifier)
        } else {
            Box(boxModifier)
        }
    }
}
