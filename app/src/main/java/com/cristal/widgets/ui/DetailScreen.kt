package com.cristal.widgets.ui

import android.Manifest
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import android.graphics.Color as AColor
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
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
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cristal.widgets.WidgetSync
import com.cristal.widgets.data.Background
import com.cristal.widgets.data.CalendarRepository
import com.cristal.widgets.data.City
import com.cristal.widgets.data.FontCatalog
import com.cristal.widgets.data.FontFamilyDef
import com.cristal.widgets.data.Note
import com.cristal.widgets.data.Crop
import com.cristal.widgets.data.PhotoStore
import com.cristal.widgets.data.Prefs
import com.cristal.widgets.data.TextMode
import com.cristal.widgets.data.WeatherRepository
import com.cristal.widgets.data.WidgetKind
import com.cristal.widgets.data.WidgetLook
import com.cristal.widgets.render.PhotoRender
import com.cristal.widgets.widgets.ClockTicker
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
fun DetailScreen(kind: WidgetKind, prefs: Prefs, photoId: Int = -1, onBack: () -> Unit) {
    val ios = LocalIos.current
    val context = LocalContext.current
    var size by rememberSaveable { mutableStateOf(gallerySize(kind)) }
    // Para Fotos: qué widget de la pantalla de inicio se está editando.
    var photoWidget by rememberSaveable { mutableIntStateOf(photoId.takeIf { it >= 0 } ?: PhotoStore.widgetIds(context).firstOrNull() ?: -1) }

    // Vista previa fija arriba: se ve cada cambio mientras bajas por las opciones.
    val stageHeight by animateDpAsState(
        if (size == PreviewSize.LARGE) 330.dp else 196.dp,
        spring(dampingRatio = 0.85f, stiffness = 400f),
        label = "alto",
    )
    Column(Modifier.fillMaxSize().background(ios.background)) {
        TopBar(kind.title, "Widgets", onBack)
        Column(Modifier.padding(horizontal = 16.dp).padding(top = 4.dp, bottom = 10.dp)) {
            WallpaperStage(prefs, height = stageHeight, photoVersion = photoVersion.intValue) {
                if (kind == WidgetKind.PHOTO) {
                    PhotoInstancePreview(prefs, photoWidget, Modifier.padding(14.dp))
                } else {
                    WidgetPreview(kind, size, prefs, Modifier.padding(14.dp))
                }
            }
            if (kind != WidgetKind.PHOTO) {
                Spacer(Modifier.height(10.dp))
                Segmented(PreviewSize.entries.map { it.label }, size.ordinal) { size = PreviewSize.entries[it] }
            }
        }
        LazyColumn(Modifier.weight(1f), contentPadding = PaddingValues(bottom = 40.dp)) {
            if (canPinWidgets(context)) {
                item {
                    PillButton("Añadir a la pantalla de inicio", Modifier.padding(horizontal = 16.dp, vertical = 6.dp)) {
                        pinWidget(context, kind)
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
                    WidgetKind.PHOTO -> PhotoOptions(prefs, photoWidget) { photoWidget = it }
                }
            }
            if (kind != WidgetKind.PHOTO) {
                item { TypographyGroup(kind, prefs.look(kind)) }
                item { TextColorGroup(kind, prefs.look(kind)) }
                item { BackgroundGroup(prefs, prefs.look(kind)) }
            } else {
                item { GlassGroup(prefs, prefs.photo, photoMode = true) }
            }
            if (kind == WidgetKind.CALENDAR) {
                item {
                    Group(header = "Color de acento", footer = "Para el día de la semana y el círculo de hoy.") {
                        SwatchRow(ACCENTS, prefs.calendar.accent) { prefs.calendar.accent = it }
                    }
                }
            }
            item { Spacer(Modifier.navigationBarsPadding()) }
        }
    }
}

@Composable
private fun BackgroundGroup(prefs: Prefs, look: WidgetLook) {
    Group(
        header = "Fondo",
        footer = if (look.background == Background.NONE) "Sin fondo: sólo se ven las letras e iconos, en cristal o del color que elijas." else null,
    ) {
        SegmentedCell(listOf("Cristal", "Transparente"), look.background, title = "Detrás del widget") { look.background = it }
    }
    if (look.background == Background.GLASS) GlassGroup(prefs, look, photoMode = false)
}

private val TINTS = listOf(
    0xFFFFFFFF, 0xFF000000, 0xFF8AB4FF, 0xFFC9A7FF, 0xFFFF9EC7, 0xFF7EF2D0, 0xFFFFD27A, 0xFFFF8A65,
).map { it.toInt() }

/** Cristal de ESTE widget (cada uno tiene el suyo). */
@Composable
private fun GlassGroup(prefs: Prefs, look: WidgetLook, photoMode: Boolean) {
    val ios = LocalIos.current
    var hue by remember(look) { mutableFloatStateOf(hueOf(look.tint)) }
    var copied by remember { mutableStateOf(false) }
    Group(
        header = if (photoMode) "Marco y esquinas" else "Cristal de este widget",
        footer = if (copied) "Listo: los demás widgets ahora usan este cristal." else null,
    ) {
        if (!photoMode) {
            SliderCell("Opacidad", look.opacity, 0f..0.85f, "${(look.opacity * 100).roundToInt()} %") { look.opacity = it }
            Separator()
        }
        SliderCell("Reflejo", look.sheen, 0f..1f, "${(look.sheen * 100).roundToInt()} %") { look.sheen = it }
        Separator()
        SliderCell("Borde brillante", look.borderOpacity, 0f..1f, "${(look.borderOpacity * 100).roundToInt()} %") { look.borderOpacity = it }
        Separator()
        SliderCell("Esquinas", look.cornerRadius, 0f..60f, "${look.cornerRadius.roundToInt()}") { look.cornerRadius = it }
        if (!photoMode) {
            Separator()
            SwatchRow(TINTS, look.tint) {
                look.tint = it
                hue = hueOf(it)
            }
            Separator()
            HueCell(hue) {
                hue = it
                look.tint = AColor.HSVToColor(floatArrayOf(it, 0.45f, 1f))
            }
        }
        Separator()
        Cell("Usar este cristal en todos los widgets", titleColor = ios.accent, onClick = {
            WidgetKind.entries.map { prefs.look(it) }.filter { it !== look }.forEach { other ->
                other.tint = look.tint
                other.opacity = look.opacity
                other.borderOpacity = look.borderOpacity
                other.sheen = look.sheen
                other.cornerRadius = look.cornerRadius
            }
            copied = true
        })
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
    WidgetKind.NOTES, WidgetKind.PHOTO -> "Aa"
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
private fun TextColorGroup(kind: WidgetKind, look: WidgetLook) {
    var hue by remember(look) { mutableFloatStateOf(hueOf(look.textColor)) }
    val glass = look.textMode != TextMode.COLOR
    val modes = listOf(TextMode.GLASS, TextMode.LIQUID, TextMode.COLOR)
    Group(
        header = "Texto",
        footer = when (look.textMode) {
            TextMode.GLASS -> "Escarcha: blanco lechoso y suave, como los relojes de cristal de iOS y HyperOS."
            TextMode.LIQUID -> "Líquido: muy transparente, con filo de luz, reflejo y refracción."
            else -> null
        },
    ) {
        SegmentedCell(listOf("Escarcha", "Líquido", "Color"), modes.indexOf(look.textMode).coerceAtLeast(0), title = "Estilo") {
            look.textMode = modes[it]
        }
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
        if (kind == WidgetKind.CLOCK) {
            Separator()
            SliderCell("Altura de los números", look.heightScale, 0.8f..2.2f, "${(look.heightScale * 100).roundToInt()} %") {
                look.heightScale = it
            }
            Text(
                "Los números crecen hacia arriba hasta llenar el widget. Si ya llenan todo el alto, se vuelven más esbeltos: haz el widget más alto en la pantalla de inicio para que crezcan más.",
                style = IosType.footnote,
                color = LocalIos.current.secondary,
                modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 10.dp),
            )
        }
        if (kind == WidgetKind.WEATHER) {
            Separator()
            ToggleCell("Iconos a color", look.colorIcons, subtitle = "Si no, tienen el mismo estilo que el texto") { look.colorIcons = it }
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
    val ios = LocalIos.current
    val context = LocalContext.current
    val analog = prefs.clockStyle == 1
    // Se vuelve a comprobar al volver de Ajustes del sistema.
    var exact by remember { mutableStateOf(ClockTicker.exactAllowed(context)) }
    LifecycleResumeEffectCompat { exact = ClockTicker.exactAllowed(context) }

    if (!analog && !exact) {
        Group(
            header = "Tu fuente en el reloj",
            footer = "Para dibujar la hora con tu fuente, Android debe dejar que el widget se actualice al empezar cada minuto. Mientras tanto se usa la fuente del sistema.",
        ) {
            Cell("Permitir alarmas y recordatorios", titleColor = ios.accent, onClick = {
                runCatching {
                    context.startActivity(
                        Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, Uri.parse("package:${context.packageName}"))
                    )
                }
            })
        }
    }

    Group(
        header = "Reloj",
        footer = if (analog) "En Android 12 o superior el reloj analógico también muestra el segundero."
        else "Horizontal: como la pantalla de bloqueo del iPhone. Vertical: horas encima de minutos, como en HyperOS. Póster: números escalonados con el mes, el día y la fecha alrededor.",
    ) {
        SegmentedCell(listOf("Digital", "Analógico"), prefs.clockStyle, title = "Tipo") { prefs.clockStyle = it }
        Separator()
        if (analog) {
            SegmentedCell(listOf("Cristal", "Clara", "Oscura"), prefs.clockDial, title = "Esfera") { prefs.clockDial = it }
        } else {
            PillChoices(
                title = "Diseño",
                options = listOf("Horizontal", "Vertical", "Lateral", "Sólo la hora", "Póster"),
                selected = prefs.clockLayout,
            ) { prefs.clockLayout = it }
            Separator()
            when (prefs.clockLayout) {
                0 -> {
                    SegmentedCell(listOf("Arriba", "Abajo", "Sin fecha"), prefs.clockDatePosition, title = "Fecha") { prefs.clockDatePosition = it }
                    Separator()
                }
                1 -> {
                    ToggleCell("Mostrar la fecha", prefs.clockDatePosition != 2) { prefs.clockDatePosition = if (it) 0 else 2 }
                    Separator()
                }
            }
            ToggleCell("Minutos en otro tono", prefs.clockTwoTone, subtitle = "Horas claras y minutos más suaves") { prefs.clockTwoTone = it }
            Separator()
            if (prefs.clockLayout == 0 || prefs.clockLayout == 1 || prefs.clockLayout == 3) {
                SegmentedCell(listOf("Centrada", "Izquierda"), prefs.clockAlign, title = "Alineación") { prefs.clockAlign = it }
                Separator()
            }
            ToggleCell("Formato 24 horas", prefs.clock24h) { prefs.clock24h = it }
            if (!exact) {
                Separator()
                ToggleCell("Mostrar segundos", prefs.clockSeconds, subtitle = "Sólo con la fuente del sistema") { prefs.clockSeconds = it }
            }
        }
    }
}

/** Ejecuta [block] cada vez que la pantalla vuelve a estar visible. */
@Composable
private fun LifecycleResumeEffectCompat(block: () -> Unit) {
    val owner = androidx.compose.ui.platform.LocalLifecycleOwner.current
    androidx.compose.runtime.DisposableEffect(owner) {
        val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
            if (event == androidx.lifecycle.Lifecycle.Event.ON_RESUME) block()
        }
        owner.lifecycle.addObserver(observer)
        onDispose { owner.lifecycle.removeObserver(observer) }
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

private val HEADER_COLORS = listOf(
    0xFFFFFFFF, 0xFFFF9F0A, 0xFFFFD60A, 0xFF30D158, 0xFF64D2FF, 0xFF0A84FF, 0xFF5E5CE6, 0xFFBF5AF2, 0xFFFF375F, 0xFFFF453A,
).map { it.toInt() }

@Composable
private fun NotesOptions(prefs: Prefs) {
    val ios = LocalIos.current
    val version by WidgetSync.version.collectAsState()
    var localRev by remember { mutableIntStateOf(0) }
    val notes = remember(version, localRev) { prefs.notes() }
    var input by remember { mutableStateOf("") }
    var hue by remember { mutableFloatStateOf(hueOf(prefs.notes.accent)) }

    fun save(list: List<Note>) {
        prefs.saveNotes(list)
        localRev++
    }

    Group(
        header = "Color del encabezado",
        footer = "Blanco = el mismo estilo que el texto (cristal o tu color).",
    ) {
        SwatchRow(HEADER_COLORS, prefs.notes.accent) {
            prefs.notes.accent = it
            hue = hueOf(it)
        }
        Separator()
        HueCell(hue) {
            hue = it
            prefs.notes.accent = AColor.HSVToColor(floatArrayOf(it, 0.6f, 1f))
        }
    }

    Group(header = "Lista") {
        TextCell(prefs.notesTitle, "Nombre de la lista", onChange = { prefs.notesTitle = it.take(24) })
        Separator()
        ToggleCell("Ocultar completadas", prefs.notesHideDone) { prefs.notesHideDone = it }
    }

    Group(
        header = "Notas (${notes.count { !it.done }} pendientes)",
        footer = "Desliza una nota hacia un lado para borrarla. En el widget: toca el círculo para marcarla, el texto para editarla, la ✕ para borrarla y el + para escribir una nueva, sin abrir la app.",
    ) {
        notes.forEachIndexed { i, note ->
            key(i, notes.size) {
                SwipeToDeleteRow(onDelete = { save(notes.toMutableList().also { it.removeAt(i) }) }) {
                    Row(
                        Modifier.fillMaxWidth().background(ios.group).heightIn(min = 48.dp).padding(start = 14.dp, end = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        CheckDot(note.done, if ((prefs.notes.accent or 0xFF000000.toInt()) == 0xFFFFFFFF.toInt()) 0xFF8E8E93.toInt() else prefs.notes.accent) {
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
                    }
                }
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

/** Fila que se borra al deslizarla hacia cualquier lado. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SwipeToDeleteRow(onDelete: () -> Unit, content: @Composable () -> Unit) {
    val ios = LocalIos.current
    val state = rememberSwipeToDismissBoxState(
        confirmValueChange = { value ->
            if (value != SwipeToDismissBoxValue.Settled) {
                onDelete()
                true
            } else {
                false
            }
        },
    )
    SwipeToDismissBox(
        state = state,
        backgroundContent = {
            val toEnd = state.dismissDirection == SwipeToDismissBoxValue.StartToEnd
            Box(
                Modifier.fillMaxSize().background(ios.red).padding(horizontal = 20.dp),
                contentAlignment = if (toEnd) Alignment.CenterStart else Alignment.CenterEnd,
            ) { Text("Borrar", style = IosType.headline, color = Color.White) }
        },
    ) { content() }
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

// ---------------------------------------------------------------------------
// Fotos
// ---------------------------------------------------------------------------

/** Vista previa del widget de fotos elegido, con su forma y su encuadre reales. */
@Composable
private fun PhotoInstancePreview(prefs: Prefs, id: Int, modifier: Modifier) {
    val context = LocalContext.current
    val stamp = prefs.stamp()
    val (w, h) = if (id >= 0) PhotoStore.widgetSize(context, id) else 170f to 170f
    val bitmap by produceState<androidx.compose.ui.graphics.ImageBitmap?>(null, id, stamp) {
        value = withContext(Dispatchers.Default) {
            val file = if (id >= 0) PhotoStore.current(context, id) else null
            PhotoRender.render(
                context, prefs, w, h, file,
                crop = if (id >= 0 && file != null) PhotoStore.crop(context, id, file) else Crop(),
                frame = if (id >= 0) PhotoStore.frame(context, id) else true,
                message = if (id >= 0) "Elige fotos abajo" else "Añade un widget de Fotos",
            ).asImageBitmap()
        }
    }
    androidx.compose.foundation.layout.BoxWithConstraints(modifier, contentAlignment = Alignment.Center) {
        val scale = minOf(maxWidth.value / w, maxHeight.value / h, 1.4f)
        val b = bitmap
        if (b != null) {
            androidx.compose.foundation.Image(b, null, modifier = Modifier.size((w * scale).dp, (h * scale).dp))
        }
    }
}

@Composable
private fun PhotoOptions(prefs: Prefs, selected: Int, onSelect: (Int) -> Unit) {
    val ios = LocalIos.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var ids by remember { mutableStateOf(PhotoStore.widgetIds(context)) }
    LifecycleResumeEffectCompat { ids = PhotoStore.widgetIds(context) }
    // Si aún no hay uno elegido (o se quitó), se elige el primero.
    androidx.compose.runtime.LaunchedEffect(ids, selected) {
        if (ids.isNotEmpty() && selected !in ids) onSelect(ids.first())
    }
    var rev by remember { mutableIntStateOf(0) }
    val files = remember(selected, rev, prefs.photoRevision) { if (selected >= 0) PhotoStore.list(context, selected) else emptyList() }
    var busy by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<java.io.File?>(null) }

    fun changed() {
        rev++
        prefs.photoRevision = prefs.photoRevision + 1
    }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickMultipleVisualMedia(20)) { uris ->
        if (uris.isNotEmpty() && selected >= 0) {
            scope.launch {
                busy = true
                withContext(Dispatchers.IO) { uris.forEach { PhotoStore.add(context, selected, it) } }
                changed()
                busy = false
            }
        }
    }

    if (ids.isEmpty()) {
        Group(
            header = "Tus widgets de fotos",
            footer = "Primero pon un widget de Fotos en tu pantalla de inicio (con el botón de arriba). Luego vuelve aquí para elegir sus fotos. Cada widget tiene las suyas.",
        ) {
            Cell("Aún no hay widgets de fotos")
        }
        return
    }

    Group(
        header = "¿Qué widget quieres editar?",
        footer = "Cada widget de fotos de tu pantalla de inicio tiene sus propias fotos. Tocar un widget abre directamente sus ajustes.",
    ) {
        PillChoices(
            title = null,
            options = ids.mapIndexed { i, _ -> "Widget ${i + 1}" },
            selected = ids.indexOf(selected),
        ) { onSelect(ids[it]) }
    }

    Group(
        header = "Fotos de este widget (${files.size})",
        footer = "Toca una foto para encuadrarla: pellizca para acercar y arrastra para moverla, como la foto de perfil de WhatsApp. La ✕ la quita.",
    ) {
        if (files.isEmpty()) {
            Cell("Este widget aún no tiene fotos", subtitle = "Puedes elegir varias a la vez")
        } else {
            LazyRow(
                Modifier.fillMaxWidth().padding(vertical = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(horizontal = 16.dp),
            ) {
                items(files, key = { it.name }) { file ->
                    PhotoThumb(file, onOpen = { editing = file }) {
                        PhotoStore.remove(context, selected, file)
                        changed()
                    }
                }
            }
        }
        Separator()
        Cell(if (busy) "Añadiendo…" else "Añadir fotos de la galería", titleColor = ios.accent, onClick = {
            if (!busy) picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
        })
    }

    Group(header = "Mostrar") {
        val options = listOf(0, 30, 60, 1440)
        var interval by remember(selected) { mutableIntStateOf(PhotoStore.interval(context, selected)) }
        var frame by remember(selected) { mutableStateOf(PhotoStore.frame(context, selected)) }
        SegmentedCell(listOf("Fija", "30 min", "1 h", "1 día"), options.indexOf(interval).coerceAtLeast(0), title = "Cambiar de foto") {
            interval = options[it]
            PhotoStore.setInterval(context, selected, interval)
            changed()
        }
        Separator()
        ToggleCell("Marco de cristal", frame, subtitle = "Borde y brillo de vidrio sobre la foto") {
            frame = it
            PhotoStore.setFrame(context, selected, it)
            changed()
        }
    }

    editing?.let { file ->
        val (w, h) = PhotoStore.widgetSize(context, selected)
        CropEditor(
            file = file,
            aspect = w / h,
            initial = PhotoStore.crop(context, selected, file),
            cornerFraction = prefs.photo.cornerRadius / minOf(w, h),
            onDismiss = { editing = null },
        ) { crop ->
            PhotoStore.setCrop(context, selected, file, crop)
            editing = null
            changed()
        }
    }
}

@Composable
private fun PhotoThumb(file: java.io.File, onOpen: () -> Unit, onRemove: () -> Unit) {
    val thumb by produceState<androidx.compose.ui.graphics.ImageBitmap?>(null, file.path) {
        value = withContext(Dispatchers.IO) { PhotoStore.decode(file, 240)?.asImageBitmap() }
    }
    Box(
        Modifier
            .size(86.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(Color.White.copy(alpha = 0.08f))
            .bouncyClick(onOpen),
    ) {
        thumb?.let {
            androidx.compose.foundation.Image(it, null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
        }
        Box(
            Modifier
                .align(Alignment.TopEnd)
                .padding(5.dp)
                .size(24.dp)
                .clip(CircleShape)
                .background(Color.Black.copy(alpha = 0.55f))
                .clickable(onClick = onRemove),
            contentAlignment = Alignment.Center,
        ) { Text("✕", style = IosType.caption, color = Color.White) }
    }
}
