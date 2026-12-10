package com.cristal.widgets.ui

import android.Manifest
import android.content.Context
import android.graphics.Color as AColor
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cristal.widgets.WidgetSync
import com.cristal.widgets.data.CalendarRepository
import com.cristal.widgets.data.City
import com.cristal.widgets.data.FontCatalog
import com.cristal.widgets.data.FontFamilyDef
import com.cristal.widgets.data.Note
import com.cristal.widgets.data.Prefs
import com.cristal.widgets.data.TextMode
import com.cristal.widgets.data.WeatherRepository
import com.cristal.widgets.data.WidgetKind
import com.cristal.widgets.data.WidgetLook
import com.cristal.widgets.work.RefreshWorker
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

private val TEXT_COLORS = listOf(
    0xFFFFFFFF, 0xFF1C1C1E, 0xFFFFF4D6, 0xFFDDE8FF, 0xFFFFD6EC, 0xFFB9FFE8,
    0xFFFFD60A, 0xFFFF9F0A, 0xFFFF453A, 0xFF0A84FF, 0xFF30D158, 0xFFBF5AF2,
).map { it.toInt() }

private val ACCENTS = listOf(
    0xFFFF453A, 0xFFFF9F0A, 0xFFFFD60A, 0xFF30D158, 0xFF64D2FF, 0xFF0A84FF, 0xFF5E5CE6, 0xFFBF5AF2, 0xFFFF375F, 0xFFFFFFFF,
).map { it.toInt() }

@Composable
fun DetailScreen(kind: WidgetKind, prefs: Prefs, onBack: () -> Unit) {
    val ios = LocalIos.current
    val context = LocalContext.current
    var size by rememberSaveable { mutableStateOf(gallerySize(kind)) }

    Column(Modifier.fillMaxSize().background(ios.background)) {
        TopBar(kind.title, "Widgets", onBack)
        LazyColumn(contentPadding = PaddingValues(bottom = 40.dp)) {
            item {
                Column(Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                    WallpaperStage(
                        prefs,
                        height = if (size == PreviewSize.LARGE) 400.dp else 210.dp,
                        photoVersion = photoVersion.intValue,
                    ) {
                        WidgetPreview(kind, size, prefs, Modifier.padding(16.dp))
                    }
                    Spacer(Modifier.height(14.dp))
                    Segmented(PreviewSize.entries.map { it.label }, size.ordinal) { size = PreviewSize.entries[it] }
                    if (canPinWidgets(context)) {
                        Spacer(Modifier.height(14.dp))
                        PillButton("Añadir a la pantalla de inicio") { pinWidget(context, kind) }
                    }
                }
            }
            item {
                when (kind) {
                    WidgetKind.CLOCK -> ClockOptions(prefs)
                    WidgetKind.WEATHER -> WeatherOptions(prefs)
                    WidgetKind.BATTERY -> BatteryOptions(prefs)
                    WidgetKind.CALENDAR -> CalendarOptions(prefs)
                    WidgetKind.NOTES -> NotesOptions(prefs)
                }
            }
            item { TypographyGroup(kind, prefs.look(kind)) }
            item { TextColorGroup(prefs.look(kind)) }
            if (kind == WidgetKind.CALENDAR || kind == WidgetKind.NOTES) {
                item {
                    Group(header = "Color de acento") {
                        SwatchRow(ACCENTS, prefs.look(kind).accent) { prefs.look(kind).accent = it }
                    }
                }
            }
            item { Spacer(Modifier.navigationBarsPadding()) }
        }
    }
}

// ---------------------------------------------------------------------------
// Tipografía y color (comunes a todos)
// ---------------------------------------------------------------------------

private fun sampleText(kind: WidgetKind) = when (kind) {
    WidgetKind.CLOCK -> "12:45"
    WidgetKind.WEATHER -> "24°"
    WidgetKind.BATTERY -> "82%"
    WidgetKind.CALENDAR -> "9"
    WidgetKind.NOTES -> "Aa"
}

private fun weightShort(w: Int) = when {
    w <= 150 -> "Fina"
    w <= 250 -> "Extrafina"
    w <= 350 -> "Ligera"
    w <= 450 -> "Normal"
    w <= 550 -> "Media"
    w <= 650 -> "Semi"
    w <= 750 -> "Negrita"
    w <= 850 -> "Extra"
    else -> "Negra"
}

@Composable
private fun TypographyGroup(kind: WidgetKind, look: WidgetLook) {
    val family = FontCatalog.family(look.fontFamily)
    val current = FontCatalog.face(look.fontFamily, look.fontWeight)
    Group(header = "Tipografía", footer = family.description) {
        LazyRow(
            Modifier.fillMaxWidth().padding(vertical = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(horizontal = 16.dp),
        ) {
            items(FontCatalog.families, key = { it.id }) { fam ->
                FontCard(fam, sampleText(kind), selected = fam.id == family.id) {
                    look.fontFamily = fam.id
                    look.fontWeight = FontCatalog.face(fam.id, look.fontWeight).weight
                }
            }
        }
        if (family.weights.size > 1) {
            Separator()
            SegmentedCell(family.weights.map { weightShort(it) }, family.weights.indexOf(current.weight), title = "Grosor") {
                look.fontWeight = family.weights[it]
            }
        }
        Separator()
        ToggleCell("Usar en todos los textos", look.fontEverywhere, subtitle = "Si no, los textos pequeños usan la fuente tipo iOS") {
            look.fontEverywhere = it
        }
    }
}

@Composable
private fun FontCard(family: FontFamilyDef, sample: String, selected: Boolean, onClick: () -> Unit) {
    val ios = LocalIos.current
    val context = LocalContext.current
    val face = remember(family.id) { FontCatalog.face(family.id, 400) }
    val composeFamily = remember(family.id) { FontFamily(FontCatalog.typeface(context, face)) }
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.width(88.dp)) {
        Box(
            Modifier
                .size(88.dp, 64.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(if (selected) ios.accent.copy(alpha = 0.14f) else ios.fill)
                .then(if (selected) Modifier.border(2.dp, ios.accent, RoundedCornerShape(14.dp)) else Modifier)
                .clickable(onClick = onClick),
            contentAlignment = Alignment.Center,
        ) {
            Text(sample, fontFamily = composeFamily, fontSize = 26.sp, color = ios.label, maxLines = 1)
        }
        Spacer(Modifier.height(6.dp))
        Text(
            family.name,
            style = IosType.caption,
            color = if (selected) ios.accent else ios.secondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun TextColorGroup(look: WidgetLook) {
    var hue by remember(look) { mutableFloatStateOf(hueOf(look.textColor)) }
    val glass = look.textMode == TextMode.GLASS
    Group(
        header = "Texto",
        footer = if (glass) "Cristal: texto translúcido con brillo y sombra suave, como en iOS." else null,
    ) {
        SegmentedCell(listOf("Cristal", "Color"), look.textMode, title = "Estilo") { look.textMode = it }
        AnimatedVisibility(!glass) {
            Column {
                Separator()
                SwatchRow(TEXT_COLORS, look.textColor) { look.textColor = it }
                Separator()
                HueCell(hue) {
                    hue = it
                    look.textColor = AColor.HSVToColor(floatArrayOf(it, 0.5f, 1f))
                }
            }
        }
        Separator()
        SliderCell("Tamaño", look.textScale, 0.7f..1.4f, "${(look.textScale * 100).roundToInt()} %") {
            look.textScale = it
        }
    }
}

fun hueOf(color: Int): Float {
    val hsv = FloatArray(3)
    AColor.colorToHSV(color, hsv)
    return hsv[0]
}

// ---------------------------------------------------------------------------
// Opciones de cada widget
// ---------------------------------------------------------------------------

@Composable
private fun ClockOptions(prefs: Prefs) {
    val analog = prefs.clockStyle == 1
    Group(
        header = "Reloj",
        footer = if (analog) "En Android 12 o superior el reloj analógico también muestra el segundero." else null,
    ) {
        SegmentedCell(listOf("Digital", "Analógico"), prefs.clockStyle, title = "Tipo") { prefs.clockStyle = it }
        Separator()
        if (analog) {
            SegmentedCell(listOf("Cristal", "Clara", "Oscura"), prefs.clockDial, title = "Esfera") { prefs.clockDial = it }
        } else {
            SegmentedCell(listOf("Arriba", "Abajo", "Sin fecha"), prefs.clockDatePosition, title = "Fecha") { prefs.clockDatePosition = it }
            Separator()
            SegmentedCell(listOf("Centrada", "Izquierda"), prefs.clockAlign, title = "Alineación") { prefs.clockAlign = it }
            Separator()
            ToggleCell("Formato 24 horas", prefs.clock24h) { prefs.clock24h = it }
            Separator()
            ToggleCell("Mostrar segundos", prefs.clockSeconds, subtitle = "Gasta un poco más de batería") { prefs.clockSeconds = it }
        }
    }
}

@Composable
private fun WeatherOptions(prefs: Prefs) {
    val ios = LocalIos.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var query by remember { mutableStateOf("") }
    var results by remember { mutableStateOf<List<City>>(emptyList()) }
    var loading by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<String?>(null) }

    fun refresh() {
        scope.launch {
            loading = true
            message = if (refreshWeather(context)) null else "No se pudo descargar el clima. Revisa tu conexión."
            loading = false
        }
    }

    fun search() {
        if (query.isBlank()) return
        scope.launch {
            loading = true
            message = null
            results = runCatching { withContext(Dispatchers.IO) { WeatherRepository.searchCities(query) } }
                .getOrElse {
                    message = "No se pudo buscar. Revisa tu conexión."
                    emptyList()
                }
            if (results.isEmpty() && message == null) message = "No encontré «$query»."
            loading = false
        }
    }

    Group(header = "Ubicación", footer = message) {
        Cell("Ciudad") {
            if (loading) CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp, color = ios.secondary)
            else Text(prefs.cityName ?: "Sin elegir", style = IosType.body, color = ios.secondary)
        }
        Separator()
        TextCell(
            value = query,
            placeholder = "Buscar otra ciudad",
            onChange = { query = it },
            imeAction = ImeAction.Search,
            leading = { Text("⌕", style = IosType.title2, color = ios.tertiary) },
            onDone = { search() },
        )
        results.forEach { city ->
            Separator()
            Cell(city.name, subtitle = city.label, onClick = {
                prefs.cityName = city.name
                prefs.latitude = city.lat.toString()
                prefs.longitude = city.lon.toString()
                prefs.saveWeather(null)
                results = emptyList()
                query = ""
                refresh()
            })
        }
        if (prefs.latitude != null) {
            Separator()
            Cell("Actualizar ahora", titleColor = ios.accent, onClick = { refresh() })
        }
    }

    Group(header = "Mostrar", footer = "Datos del clima: Open-Meteo.com. Toca el widget para actualizarlo al momento.") {
        ToggleCell("Pronóstico", prefs.weatherForecast, subtitle = "Por horas (mediano) y por días (grande)") { prefs.weatherForecast = it }
        Separator()
        ToggleCell("Fondo de cielo", prefs.weatherSky, subtitle = "Colores según el clima, como en iOS") { prefs.weatherSky = it }
        Separator()
        SegmentedCell(listOf("°C", "°F"), if (prefs.fahrenheit) 1 else 0, title = "Unidades") {
            prefs.fahrenheit = it == 1
            refresh()
        }
        Separator()
        val options = listOf(15, 30, 60, 120)
        SegmentedCell(listOf("15 min", "30 min", "1 h", "2 h"), options.indexOf(prefs.refreshMinutes), title = "Actualizar cada") {
            prefs.refreshMinutes = options[it]
            RefreshWorker.schedule(context, replace = true)
        }
    }
}

private suspend fun refreshWeather(context: Context): Boolean {
    val ok = withContext(Dispatchers.IO) { runCatching { WeatherRepository.refresh(context) }.getOrDefault(false) }
    WidgetSync.requestUpdate(context, 0)
    return ok
}

@Composable
private fun BatteryOptions(prefs: Prefs) {
    Group(
        header = "Batería",
        footer = "Android no deja que un widget vigile la batería todo el tiempo: se actualiza con el intervalo del clima, al abrir la app o al tocar el widget.",
    ) {
        ToggleCell(
            "Colores según el nivel",
            prefs.batteryLevelColors,
            subtitle = "Verde; amarillo en ahorro de energía; rojo con poca carga",
        ) { prefs.batteryLevelColors = it }
    }
}

@Composable
private fun CalendarOptions(prefs: Prefs) {
    val ios = LocalIos.current
    val context = LocalContext.current
    var granted by remember { mutableStateOf(CalendarRepository.hasPermission(context)) }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        granted = it
        WidgetSync.requestUpdate(context, 0)
    }
    Group(
        header = "Acceso",
        footer = if (granted) "La vista previa muestra tus eventos reales." else "Mientras no des permiso, la vista previa usa eventos de ejemplo. No se envía nada a internet.",
    ) {
        if (granted) {
            Cell("Calendario") { Text("Permitido", style = IosType.body, color = ios.green) }
        } else {
            Cell("Permitir acceso al calendario", titleColor = ios.accent, onClick = {
                launcher.launch(Manifest.permission.READ_CALENDAR)
            })
        }
    }
    Group(header = "Eventos") {
        SliderCell("Días hacia adelante", prefs.calendarDays.toFloat(), 1f..14f, "${prefs.calendarDays}", steps = 12) {
            prefs.calendarDays = it.roundToInt()
        }
        Separator()
        SliderCell("Máximo de eventos", prefs.calendarMax.toFloat(), 1f..10f, "${prefs.calendarMax}", steps = 8) {
            prefs.calendarMax = it.roundToInt()
        }
        Separator()
        ToggleCell("Horas en formato 24 h", prefs.clock24h, subtitle = "El mismo ajuste del reloj") { prefs.clock24h = it }
    }
}

@Composable
private fun NotesOptions(prefs: Prefs) {
    val ios = LocalIos.current
    val version by WidgetSync.version.collectAsState()
    var localRev by remember { mutableIntStateOf(0) }
    val notes = remember(version, localRev) { prefs.notes() }
    var input by remember { mutableStateOf("") }

    fun save(list: List<Note>) {
        prefs.saveNotes(list)
        localRev++
    }

    Group(header = "Lista") {
        TextCell(prefs.notesTitle, "Nombre de la lista", onChange = { prefs.notesTitle = it.take(24) })
        Separator()
        ToggleCell("Ocultar completadas", prefs.notesHideDone) { prefs.notesHideDone = it }
    }

    Group(
        header = "Notas (${notes.count { !it.done }} pendientes)",
        footer = "En el widget, toca una nota para marcarla y el + para volver aquí.",
    ) {
        notes.forEachIndexed { i, note ->
            Row(
                Modifier.fillMaxWidth().heightIn(min = 46.dp).padding(start = 14.dp, end = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                CheckDot(note.done, prefs.notes.accent) {
                    save(notes.toMutableList().also { it[i] = note.copy(done = !note.done) })
                }
                Spacer(Modifier.width(12.dp))
                BasicTextField(
                    value = note.text,
                    onValueChange = { text -> save(notes.toMutableList().also { it[i] = note.copy(text = text) }) },
                    textStyle = IosType.body.copy(color = if (note.done) ios.secondary else ios.label),
                    cursorBrush = SolidColor(ios.accent),
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
                Box(
                    Modifier.size(40.dp).clip(CircleShape).clickable {
                        save(notes.toMutableList().also { it.removeAt(i) })
                    },
                    contentAlignment = Alignment.Center,
                ) { Text("✕", style = IosType.footnote, color = ios.tertiary) }
            }
            Separator(52.dp)
        }
        TextCell(
            value = input,
            placeholder = "Nueva nota",
            onChange = { input = it },
            leading = { Text("+", style = IosType.title2, color = ios.accent) },
            onDone = {
                if (input.isNotBlank()) {
                    save(notes + Note(input.trim()))
                    input = ""
                }
            },
        )
        if (notes.any { it.done }) {
            Separator()
            Cell("Borrar las completadas", titleColor = ios.red, onClick = { save(notes.filterNot { it.done }) })
        }
    }
}

@Composable
private fun CheckDot(done: Boolean, accent: Int, onClick: () -> Unit) {
    val ios = LocalIos.current
    Box(
        Modifier
            .size(24.dp)
            .clip(CircleShape)
            .then(
                if (done) Modifier.background(Color(accent))
                else Modifier.border(1.5.dp, ios.tertiary, CircleShape)
            )
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        if (done) Text("✓", style = IosType.footnote.copy(fontWeight = FontWeight.Bold), color = Color.White)
    }
}
