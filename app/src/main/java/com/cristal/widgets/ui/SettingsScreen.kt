@file:OptIn(ExperimentalMaterial3Api::class)

package com.cristal.widgets.ui

import android.Manifest
import android.content.Context
import android.graphics.Color as AColor
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cristal.widgets.WidgetSync
import com.cristal.widgets.data.CalendarRepository
import com.cristal.widgets.data.City
import com.cristal.widgets.data.Note
import com.cristal.widgets.data.Prefs
import com.cristal.widgets.data.WeatherCodes
import com.cristal.widgets.data.WeatherRepository
import com.cristal.widgets.glass.GlassRenderer
import com.cristal.widgets.glass.GlassStyle
import com.cristal.widgets.work.RefreshWorker
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.DateFormat
import java.util.Date
import kotlin.math.roundToInt

private val TABS = listOf("Estilo", "Reloj", "Clima", "Batería", "Calendario", "Notas")

private val TINTS = listOf(
    0xFFFFFFFF, 0xFF000000, 0xFF8AB4FF, 0xFFC9A7FF, 0xFFFF9EC7,
    0xFF7EF2D0, 0xFFFFD27A, 0xFFFF8A65,
).map { it.toInt() }

private val TEXT_COLORS = listOf(
    0xFFFFFFFF, 0xFF111111, 0xFFFFF4D6, 0xFFDDE8FF, 0xFFFFD6EC, 0xFFB9FFE8,
).map { it.toInt() }

private val Backdrop = Brush.linearGradient(
    listOf(Color(0xFF2A1B6E), Color(0xFF12102A), Color(0xFF0E3A4F)),
)

@Composable
fun SettingsScreen(selectedTab: Int, onTabChange: (Int) -> Unit) {
    val context = LocalContext.current
    val prefs = remember { Prefs(context) }

    Box(Modifier.fillMaxSize().background(Backdrop)) {
        Scaffold(
            containerColor = Color.Transparent,
            topBar = {
                Column(Modifier.statusBarsPadding()) {
                    Text(
                        "Cristal Widgets",
                        color = Color.White,
                        fontWeight = FontWeight.SemiBold,
                        style = MaterialTheme.typography.headlineSmall,
                        modifier = Modifier.padding(start = 20.dp, top = 12.dp, bottom = 4.dp),
                    )
                    ScrollableTabRow(
                        selectedTabIndex = selectedTab,
                        containerColor = Color.Transparent,
                        contentColor = Color.White,
                        edgePadding = 12.dp,
                    ) {
                        TABS.forEachIndexed { i, title ->
                            Tab(selected = i == selectedTab, onClick = { onTabChange(i) }, text = { Text(title) })
                        }
                    }
                }
            },
        ) { padding ->
            Column(
                modifier = Modifier
                    .padding(padding)
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                GlassPreview(prefs, selectedTab)
                when (selectedTab) {
                    0 -> StyleTab(prefs)
                    1 -> ClockTab(prefs)
                    2 -> WeatherTab(prefs)
                    3 -> BatteryTab(prefs)
                    4 -> CalendarTab(prefs)
                    else -> NotesTab(prefs)
                }
                Spacer(Modifier.height(24.dp))
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Vista previa: el mismo cristal que dibujan los widgets, sobre un fondo de colores
// ---------------------------------------------------------------------------

@Composable
private fun GlassPreview(prefs: Prefs, tab: Int) {
    val context = LocalContext.current
    val style = prefs.glassStyle()
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .height(200.dp)
            .clip(RoundedCornerShape(28.dp))
            .background(Brush.linearGradient(listOf(Color(0xFF6D5BFF), Color(0xFFFF6FB5), Color(0xFFFFB86B)))),
        contentAlignment = Alignment.Center,
    ) {
        // Manchas de color para que se note la transparencia
        Box(Modifier.size(140.dp).offset(x = (-90).dp, y = (-40).dp).clip(CircleShape).background(Color(0xFF3DDCFF)))
        Box(Modifier.size(100.dp).offset(x = 110.dp, y = 50.dp).clip(CircleShape).background(Color(0xFFFFF06A)))

        val cardWidth = maxWidth * 0.86f
        val cardHeight = 140.dp
        val bitmap = remember(style, cardWidth) {
            GlassRenderer.render(context, cardWidth.value, cardHeight.value, style).asImageBitmap()
        }
        Box(Modifier.width(cardWidth).height(cardHeight)) {
            Image(bitmap, contentDescription = null, contentScale = ContentScale.FillBounds, modifier = Modifier.fillMaxSize())
            PreviewContent(tab, prefs, style)
        }
    }
}

@Composable
private fun PreviewContent(tab: Int, prefs: Prefs, s: GlassStyle) {
    val version by WidgetSync.version.collectAsState()
    val weather = remember(version) { prefs.weather() }
    val text = Color(s.textColor)
    val scale = s.textScale
    val mod = Modifier.fillMaxSize().padding(horizontal = 20.dp, vertical = 14.dp)
    when (tab) {
        2 -> Column(mod, verticalArrangement = Arrangement.Center) {
            val w = weather
            Text(
                if (w != null) "${WeatherCodes.emoji(w.code, w.isDay)}  ${w.temp.roundToInt()}°" else "☀️  24°",
                color = text, fontSize = (38 * scale).sp, fontWeight = FontWeight.Medium,
            )
            Text(
                if (w != null) "${WeatherCodes.describe(w.code)} · ${prefs.cityName ?: ""}" else "Despejado · Tu ciudad",
                color = text.copy(alpha = 0.8f), fontSize = (13 * scale).sp,
            )
        }
        3 -> Column(mod, verticalArrangement = Arrangement.Center) {
            Text("🔋 82%", color = text, fontSize = (34 * scale).sp, fontWeight = FontWeight.Medium)
            Spacer(Modifier.height(8.dp))
            LinearProgressIndicator(
                progress = { 0.82f },
                modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)),
                color = if (prefs.batteryLevelColors) Color(0xFF4ADE80) else text,
                trackColor = text.copy(alpha = 0.18f),
            )
        }
        4 -> Column(mod, verticalArrangement = Arrangement.Center) {
            Text("9  Miércoles", color = text, fontSize = (22 * scale).sp, fontWeight = FontWeight.Medium)
            Spacer(Modifier.height(6.dp))
            Text("▍Reunión del equipo", color = text, fontSize = (14 * scale).sp)
            Text("   Hoy · 15:00", color = text.copy(alpha = 0.7f), fontSize = (12 * scale).sp)
        }
        5 -> Column(mod, verticalArrangement = Arrangement.Center) {
            Text("📝 Notas", color = text, fontSize = (15 * scale).sp, fontWeight = FontWeight.Bold)
            Text("○  Comprar leche", color = text, fontSize = (14 * scale).sp)
            Text(
                "●  Llamar a mamá", color = text.copy(alpha = 0.5f), fontSize = (14 * scale).sp,
                textDecoration = TextDecoration.LineThrough,
            )
        }
        else -> Column(mod, verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
            val now = Date()
            val time = java.text.SimpleDateFormat(
                (if (prefs.clock24h) "HH:mm" else "h:mm") + if (prefs.clockSeconds) ":ss" else "",
                java.util.Locale.getDefault(),
            ).format(now)
            val weight = when (prefs.clockWeight) {
                0 -> FontWeight.Light
                2 -> FontWeight.Black
                else -> FontWeight.Normal
            }
            Text(time, color = text, fontSize = (52 * scale).sp, fontWeight = weight)
            if (prefs.clockShowDate) {
                Text(
                    DateFormat.getDateInstance(DateFormat.FULL).format(now),
                    color = text.copy(alpha = 0.8f), fontSize = (13 * scale).sp,
                )
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Pestañas
// ---------------------------------------------------------------------------

private data class Preset(val name: String, val set: Prefs.() -> Unit)

private val PRESETS = listOf(
    Preset("Cristal") {
        tint = AColor.WHITE; opacity = 0.16f; borderOpacity = 0.6f; sheen = 0.7f; textColor = AColor.WHITE
    },
    Preset("Ahumado") {
        tint = AColor.BLACK; opacity = 0.32f; borderOpacity = 0.35f; sheen = 0.4f; textColor = AColor.WHITE
    },
    Preset("Escarcha") {
        tint = AColor.WHITE; opacity = 0.42f; borderOpacity = 0.8f; sheen = 0.9f; textColor = 0xFF111111.toInt()
    },
    Preset("Invisible") {
        tint = AColor.WHITE; opacity = 0f; borderOpacity = 0f; sheen = 0f; textColor = AColor.WHITE
    },
    Preset("Aurora") {
        tint = 0xFFC9A7FF.toInt(); opacity = 0.22f; borderOpacity = 0.7f; sheen = 0.8f; textColor = AColor.WHITE
    },
)

@Composable
private fun StyleTab(prefs: Prefs) {
    SectionCard("Estilos rápidos") {
        ChoiceChips(PRESETS.map { it.name }, selected = -1) { PRESETS[it].set(prefs) }
    }
    SectionCard("Cristal") {
        LabeledSlider("Opacidad", prefs.opacity, 0f..0.85f, { "${(it * 100).roundToInt()}%" }) { prefs.opacity = it }
        LabeledSlider("Reflejo", prefs.sheen, 0f..1f, { "${(it * 100).roundToInt()}%" }) { prefs.sheen = it }
        LabeledSlider("Borde brillante", prefs.borderOpacity, 0f..1f, { "${(it * 100).roundToInt()}%" }) { prefs.borderOpacity = it }
        LabeledSlider("Esquinas", prefs.cornerRadius, 0f..48f, { "${it.roundToInt()} dp" }) { prefs.cornerRadius = it }
    }
    SectionCard("Color del cristal") {
        ColorChoices(TINTS, prefs.tint) { prefs.tint = it }
        var hue by remember { mutableFloatStateOf(hueOf(prefs.tint)) }
        LabeledSlider("Color personalizado", hue, 0f..360f, { "${it.roundToInt()}°" }) {
            hue = it
            prefs.tint = AColor.HSVToColor(floatArrayOf(it, 0.45f, 1f))
        }
    }
    SectionCard("Texto") {
        ColorChoices(TEXT_COLORS, prefs.textColor) { prefs.textColor = it }
        LabeledSlider("Tamaño", prefs.textScale, 0.7f..1.5f, { "${(it * 100).roundToInt()}%" }) { prefs.textScale = it }
    }
    SectionCard("Cómo poner los widgets") {
        Hint(
            "1. Mantén presionado un espacio vacío de tu pantalla de inicio.\n" +
                "2. Toca «Widgets» y busca «Cristal Widgets».\n" +
                "3. Arrastra el que quieras. Mantén presionado el widget para cambiarle el tamaño.\n" +
                "Todo lo que ajustes aquí se aplica a todos los widgets al instante."
        )
    }
}

private fun hueOf(color: Int): Float {
    val hsv = FloatArray(3)
    AColor.colorToHSV(color, hsv)
    return hsv[0]
}

@Composable
private fun ClockTab(prefs: Prefs) {
    SectionCard("Reloj") {
        SwitchRow("Formato 24 horas", prefs.clock24h) { prefs.clock24h = it }
        SwitchRow("Mostrar segundos", prefs.clockSeconds, hint = "Gasta un poco más de batería") { prefs.clockSeconds = it }
        SwitchRow("Mostrar la fecha", prefs.clockShowDate) { prefs.clockShowDate = it }
    }
    SectionCard("Grosor de los números") {
        ChoiceChips(listOf("Fina", "Normal", "Gruesa"), prefs.clockWeight) { prefs.clockWeight = it }
    }
    SectionCard("Al tocar el reloj") {
        Hint("Se abre la app de alarmas de tu teléfono.")
    }
}

@Composable
private fun WeatherTab(prefs: Prefs) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val version by WidgetSync.version.collectAsState()
    var query by remember { mutableStateOf("") }
    var results by remember { mutableStateOf<List<City>>(emptyList()) }
    var loading by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<String?>(null) }
    var localRev by remember { mutableIntStateOf(0) }
    val data = remember(version, localRev) { prefs.weather() }

    fun refresh() {
        scope.launch {
            loading = true
            val ok = refreshWeather(context)
            message = if (ok) null else "No se pudo descargar el clima. Revisa tu conexión."
            localRev++
            loading = false
        }
    }

    fun search() {
        if (query.isBlank()) return
        scope.launch {
            loading = true
            message = null
            results = runCatching {
                withContext(Dispatchers.IO) { WeatherRepository.searchCities(query) }
            }.getOrElse {
                message = "No se pudo buscar. Revisa tu conexión."
                emptyList()
            }
            if (results.isEmpty() && message == null) message = "No encontré «$query»."
            loading = false
        }
    }

    SectionCard("Ciudad") {
        Text(prefs.cityName ?: "Todavía no has elegido una ciudad", color = Color.White.copy(alpha = 0.85f))
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            label = { Text("Buscar ciudad") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = { search() }),
            modifier = Modifier.fillMaxWidth(),
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Button(onClick = { search() }) { Text("Buscar") }
            if (prefs.latitude != null) OutlinedButton(onClick = { refresh() }) { Text("Actualizar ahora") }
            if (loading) CircularProgressIndicator(Modifier.size(22.dp), strokeWidth = 2.dp)
        }
        message?.let { Hint(it) }
        results.forEach { city ->
            Text(
                "📍 ${city.label}",
                color = Color.White,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .clickable {
                        prefs.cityName = city.name
                        prefs.latitude = city.lat.toString()
                        prefs.longitude = city.lon.toString()
                        prefs.saveWeather(null)
                        results = emptyList()
                        query = ""
                        refresh()
                    }
                    .padding(vertical = 10.dp, horizontal = 8.dp),
            )
        }
    }

    if (data != null) {
        SectionCard("Ahora") {
            Text(
                "${WeatherCodes.emoji(data.code, data.isDay)} ${data.temp.roundToInt()}° · ${WeatherCodes.describe(data.code)}",
                color = Color.White,
                style = MaterialTheme.typography.titleLarge,
            )
            Hint("Actualizado: ${DateFormat.getTimeInstance(DateFormat.SHORT).format(Date(data.updatedAt))}")
        }
    }

    SectionCard("Opciones") {
        SwitchRow("Grados Fahrenheit (°F)", prefs.fahrenheit) {
            prefs.fahrenheit = it
            refresh()
        }
        SwitchRow("Mostrar detalles", prefs.weatherDetails, hint = "Sensación, humedad y viento (en widgets altos)") {
            prefs.weatherDetails = it
        }
        Text("Actualizar cada", color = Color.White)
        val options = listOf(15, 30, 60, 120)
        ChoiceChips(options.map { if (it < 60) "$it min" else "${it / 60} h" }, options.indexOf(prefs.refreshMinutes)) {
            prefs.refreshMinutes = options[it]
            RefreshWorker.schedule(context, replace = true)
        }
        Hint("Datos del clima: Open-Meteo.com. Toca el widget para actualizarlo al momento.")
    }
}

private suspend fun refreshWeather(context: Context): Boolean {
    val ok = withContext(Dispatchers.IO) { runCatching { WeatherRepository.refresh(context) }.getOrDefault(false) }
    WidgetSync.requestUpdate(context, 0)
    return ok
}

@Composable
private fun BatteryTab(prefs: Prefs) {
    SectionCard("Batería") {
        SwitchRow(
            "Colores según el nivel",
            prefs.batteryLevelColors,
            hint = "Verde, ámbar y rojo; turquesa al cargar",
        ) { prefs.batteryLevelColors = it }
        Hint(
            "Android no deja que un widget vigile la batería en todo momento, así que se " +
                "actualiza con el intervalo del clima, cada vez que abres la app o cuando tocas el widget."
        )
    }
}

@Composable
private fun CalendarTab(prefs: Prefs) {
    val context = LocalContext.current
    var granted by remember { mutableStateOf(CalendarRepository.hasPermission(context)) }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        granted = it
        WidgetSync.requestUpdate(context, 0)
    }

    SectionCard("Acceso al calendario") {
        if (granted) {
            Hint("✅ Permiso concedido. El widget lee los calendarios que tengas visibles en tu teléfono.")
        } else {
            Hint("El widget necesita leer tu calendario para mostrar los eventos. No se envía nada a internet.")
            Button(onClick = { launcher.launch(Manifest.permission.READ_CALENDAR) }) { Text("Permitir acceso") }
        }
    }
    SectionCard("Qué mostrar") {
        LabeledSlider("Días hacia adelante", prefs.calendarDays.toFloat(), 1f..14f, { "${it.roundToInt()}" }, steps = 12) {
            prefs.calendarDays = it.roundToInt()
        }
        LabeledSlider("Máximo de eventos", prefs.calendarMax.toFloat(), 1f..10f, { "${it.roundToInt()}" }, steps = 8) {
            prefs.calendarMax = it.roundToInt()
        }
        SwitchRow("Horas en formato 24 h", prefs.clock24h, hint = "Usa el mismo ajuste que el reloj") { prefs.clock24h = it }
    }
}

@Composable
private fun NotesTab(prefs: Prefs) {
    val version by WidgetSync.version.collectAsState()
    var localRev by remember { mutableIntStateOf(0) }
    val notes = remember(version, localRev) { prefs.notes() }
    var input by remember { mutableStateOf("") }
    var editing by remember { mutableStateOf<Int?>(null) }

    fun save(list: List<Note>) {
        prefs.saveNotes(list)
        localRev++
    }

    fun submit() {
        val text = input.trim()
        if (text.isEmpty()) return
        val index = editing
        save(
            if (index != null && index in notes.indices) {
                notes.toMutableList().also { it[index] = it[index].copy(text = text) }
            } else {
                notes + Note(text)
            }
        )
        input = ""
        editing = null
    }

    SectionCard(if (editing == null) "Nueva nota" else "Editar nota") {
        OutlinedTextField(
            value = input,
            onValueChange = { input = it },
            label = { Text("Escribe algo…") },
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { submit() }),
            modifier = Modifier.fillMaxWidth(),
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = { submit() }) { Text(if (editing == null) "Añadir" else "Guardar") }
            if (editing != null) {
                OutlinedButton(onClick = { editing = null; input = "" }) { Text("Cancelar") }
            }
        }
    }

    SectionCard("Tus notas (${notes.size})") {
        if (notes.isEmpty()) Hint("Aún no hay notas. En el widget puedes tocar una nota para tacharla.")
        notes.forEachIndexed { i, note ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                Checkbox(
                    checked = note.done,
                    onCheckedChange = { checked ->
                        save(notes.toMutableList().also { it[i] = note.copy(done = checked) })
                    },
                )
                Text(
                    note.text,
                    color = Color.White.copy(alpha = if (note.done) 0.5f else 1f),
                    textDecoration = if (note.done) TextDecoration.LineThrough else null,
                    modifier = Modifier
                        .weight(1f)
                        .clickable { editing = i; input = note.text },
                )
                TextButton(onClick = {
                    save(notes.toMutableList().also { it.removeAt(i) })
                    if (editing == i) { editing = null; input = "" }
                }) { Text("✕") }
            }
        }
        if (notes.any { it.done }) {
            TextButton(onClick = { save(notes.filterNot { it.done }) }) { Text("Borrar las completadas") }
        }
    }
}
