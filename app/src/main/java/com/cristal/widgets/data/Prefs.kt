package com.cristal.widgets.data

import android.content.Context
import android.content.SharedPreferences
import android.graphics.Color
import androidx.compose.runtime.mutableStateOf
import com.cristal.widgets.WidgetSync
import com.cristal.widgets.glass.GlassStyle
import org.json.JSONArray
import org.json.JSONObject
import kotlin.properties.ReadWriteProperty
import kotlin.reflect.KProperty

data class Note(val text: String, val done: Boolean = false)

enum class WidgetKind(val key: String, val title: String, val subtitle: String) {
    CLOCK("clock", "Reloj", "Hora y fecha, digital o analógico"),
    WEATHER("weather", "Clima", "Temperatura y pronóstico"),
    BATTERY("battery", "Batería", "Nivel y estado de carga"),
    CALENDAR("calendar", "Calendario", "Fecha y próximos eventos"),
    NOTES("notes", "Notas", "Recordatorios que tachas con un toque"),
    PHOTO("photo", "Fotos", "Imágenes de tu galería"),
}

object TextMode {
    /** Cristal escarchado: blanco lechoso y suave (como los relojes de iOS / HyperOS). */
    const val GLASS = 0
    const val COLOR = 1
    /** Cristal líquido: muy transparente, con filo de luz y refracción. */
    const val LIQUID = 2
}

/** Guarda valores en SharedPreferences y avisa a la app y a los widgets al cambiar. */
class PrefStore(context: Context) {
    val appContext: Context = context.applicationContext
    val sp: SharedPreferences = appContext.getSharedPreferences("cristal_prefs", Context.MODE_PRIVATE)
    private val all = mutableListOf<Pref<*>>()

    /** Lee todos los valores: sirve como "huella" para saber cuándo redibujar. */
    fun stamp(): List<Any?> = all.map { it.current }

    fun int(key: String, def: Int) = add(Pref(sp.getInt(key, def)) { putInt(key, it) })
    fun float(key: String, def: Float) = add(Pref(sp.getFloat(key, def)) { putFloat(key, it) })
    fun bool(key: String, def: Boolean) = add(Pref(sp.getBoolean(key, def)) { putBoolean(key, it) })
    fun string(key: String, def: String) = add(Pref(sp.getString(key, def) ?: def) { putString(key, it) })
    fun nullableString(key: String) = add(Pref<String?>(sp.getString(key, null)) { putString(key, it) })

    private fun <T> add(p: Pref<T>): Pref<T> = p.also { all += it }

    inner class Pref<T>(initial: T, private val write: SharedPreferences.Editor.(T) -> Unit) :
        ReadWriteProperty<Any?, T> {
        private val state = mutableStateOf(initial)
        val current: T get() = state.value

        override fun getValue(thisRef: Any?, property: KProperty<*>): T = state.value

        override fun setValue(thisRef: Any?, property: KProperty<*>, value: T) {
            if (state.value == value) return
            state.value = value
            val editor = sp.edit()
            editor.write(value)
            editor.apply()
            WidgetSync.requestUpdate(appContext)
        }
    }
}

object Background {
    const val GLASS = 0
    const val NONE = 1
}

/** Tipografía, color del texto y fondo de un widget. */
class WidgetLook(
    store: PrefStore,
    kind: WidgetKind,
    defFamily: String,
    defWeight: Int,
    defAccent: Int,
    defBackground: Int = Background.GLASS,
) {
    private val k = kind.key

    // ---- Cristal propio de este widget ----
    var tint by store.int("${k}_tint", store.sp.getInt("tint", Color.WHITE))
    var opacity by store.float("${k}_opacity", store.sp.getFloat("opacity", 0.14f))
    var borderOpacity by store.float("${k}_border", store.sp.getFloat("border", 0.55f))
    var sheen by store.float("${k}_sheen", store.sp.getFloat("sheen", 0.65f))
    var cornerRadius by store.float("${k}_corner", store.sp.getFloat("corner", 24f))

    fun glassStyle() = GlassStyle(
        tint = tint,
        opacity = opacity,
        borderOpacity = borderOpacity,
        sheen = sheen,
        cornerRadiusDp = cornerRadius,
    )

    var fontFamily by store.string("${k}_font", defFamily)
    var fontWeight by store.int("${k}_weight", defWeight)
    /** Usar la fuente elegida también en los textos pequeños. */
    var fontEverywhere by store.bool("${k}_font_all", false)
    var textMode by store.int("${k}_text_mode", TextMode.GLASS)
    var textColor by store.int("${k}_text_color", Color.WHITE)
    var textScale by store.float("${k}_text_scale", 1f)
    /** Estira los números grandes hacia arriba (1 = normal). */
    var heightScale by store.float("${k}_height", 1f)
    var accent by store.int("${k}_accent", defAccent)
    /** Cristal detrás del widget o totalmente transparente. */
    var background by store.int("${k}_background", defBackground)
    /** Iconos a color (si no, del mismo estilo que el texto). */
    var colorIcons by store.bool("${k}_color_icons", false)
}

class Prefs(context: Context) {

    val store = PrefStore(context)
    private val sp get() = store.sp

    // ---- Cristal (todos los widgets) ----
    var tint by store.int("tint", Color.WHITE)
    var opacity by store.float("opacity", 0.14f)
    var borderOpacity by store.float("border", 0.55f)
    var sheen by store.float("sheen", 0.65f)
    var cornerRadius by store.float("corner", 24f)

    // ---- Apariencia de cada widget ----
    val clock = WidgetLook(store, WidgetKind.CLOCK, "round", 700, 0xFFFF9F0A.toInt(), Background.NONE)
    val weather = WidgetLook(store, WidgetKind.WEATHER, "inter", 300, 0xFF64D2FF.toInt())
    val battery = WidgetLook(store, WidgetKind.BATTERY, "inter", 600, 0xFF30D158.toInt())
    val calendar = WidgetLook(store, WidgetKind.CALENDAR, "inter", 300, 0xFFFF6961.toInt())
    val notes = WidgetLook(store, WidgetKind.NOTES, "inter", 700, 0xFFFFFFFF.toInt())
    val photo = WidgetLook(store, WidgetKind.PHOTO, "inter", 400, 0xFFFFFFFF.toInt())

    fun look(kind: WidgetKind): WidgetLook = when (kind) {
        WidgetKind.CLOCK -> clock
        WidgetKind.WEATHER -> weather
        WidgetKind.BATTERY -> battery
        WidgetKind.CALENDAR -> calendar
        WidgetKind.NOTES -> notes
        WidgetKind.PHOTO -> photo
    }

    // ---- Reloj ----
    /** 0 = digital, 1 = analógico */
    var clockStyle by store.int("clock_style", 0)
    var clock24h by store.bool("clock_24h", true)
    var clockSeconds by store.bool("clock_seconds", false)
    /** 0 = fecha arriba, 1 = abajo, 2 = sin fecha */
    var clockDatePosition by store.int("clock_date_pos", 0)
    /** 0 = centrado, 1 = a la izquierda */
    var clockAlign by store.int("clock_align", 0)
    /** 0 = cristal, 1 = clara, 2 = oscura */
    var clockDial by store.int("clock_dial", 0)
    /** Diseño del reloj digital: 0 = clásico, 1 = apilado, 2 = lateral, 3 = esencial */
    var clockLayout by store.int("clock_layout2", 0)
    /** Minutos en un tono más suave que las horas. */
    var clockTwoTone by store.bool("clock_two_tone", false)

    // ---- Clima ----
    var cityName by store.nullableString("city_name")
    var latitude by store.nullableString("lat")
    var longitude by store.nullableString("lon")
    var fahrenheit by store.bool("fahrenheit", false)
    var weatherSky by store.bool("weather_sky", false)
    var weatherForecast by store.bool("weather_forecast", true)
    var refreshMinutes by store.int("refresh_min", 30)

    // ---- Batería ----
    var batteryLevelColors by store.bool("battery_colors", false)

    // ---- Calendario ----
    var calendarDays by store.int("cal_days", 7)
    var calendarMax by store.int("cal_max", 6)

    // ---- Notas ----
    var notesTitle by store.string("notes_title", "Notas")
    var notesHideDone by store.bool("notes_hide_done", false)

    // ---- Fotos ----
    /** Cada cuántos minutos cambia la foto (0 = siempre la misma). */
    var photoInterval by store.int("photo_interval", 60)
    var photoFrame by store.bool("photo_frame", true)
    /** Sube al añadir o quitar fotos, para redibujar. */
    var photoRevision by store.int("photo_rev", 0)

    // ---- App ----
    var previewWallpaper by store.int("preview_wallpaper", 0)

    fun stamp(): List<Any?> = store.stamp()

    fun glassStyle() = GlassStyle(
        tint = tint,
        opacity = opacity,
        borderOpacity = borderOpacity,
        sheen = sheen,
        cornerRadiusDp = cornerRadius,
    )

    // ---- Notas ----
    fun notes(): List<Note> = runCatching {
        val arr = JSONArray(sp.getString("notes", "[]"))
        (0 until arr.length()).map {
            val o = arr.getJSONObject(it)
            Note(o.optString("t"), o.optBoolean("d"))
        }
    }.getOrDefault(emptyList())

    fun saveNotes(notes: List<Note>) {
        val arr = JSONArray()
        notes.forEach { arr.put(JSONObject().put("t", it.text).put("d", it.done)) }
        sp.edit().putString("notes", arr.toString()).apply()
        WidgetSync.requestUpdate(store.appContext, 150)
    }

    // ---- Caché del clima ----
    fun weatherData(): WeatherData? = sp.getString("weather2", null)?.let { WeatherData.fromJson(it) }

    fun saveWeather(data: WeatherData?) {
        sp.edit().putString("weather2", data?.toJson()).apply()
    }
}
