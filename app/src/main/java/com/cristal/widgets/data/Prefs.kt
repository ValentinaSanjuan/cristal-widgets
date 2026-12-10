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

/**
 * Todos los ajustes de la app. Cada propiedad se guarda al instante y,
 * al cambiar, pide a los widgets que se redibujen.
 */
class Prefs(context: Context) {

    private val appContext = context.applicationContext
    private val sp: SharedPreferences =
        appContext.getSharedPreferences("cristal_prefs", Context.MODE_PRIVATE)

    // ---- Cristal ----
    var tint by intPref("tint", Color.WHITE)
    var opacity by floatPref("opacity", 0.16f)
    var borderOpacity by floatPref("border", 0.6f)
    var sheen by floatPref("sheen", 0.7f)
    var cornerRadius by floatPref("corner", 28f)
    var textColor by intPref("text_color", Color.WHITE)
    var textScale by floatPref("text_scale", 1f)

    // ---- Reloj ----
    var clock24h by boolPref("clock_24h", true)
    var clockSeconds by boolPref("clock_seconds", false)
    var clockShowDate by boolPref("clock_date", true)
    /** 0 = fina, 1 = normal, 2 = gruesa */
    var clockWeight by intPref("clock_weight", 0)

    // ---- Clima ----
    var cityName by stringPref("city_name", null)
    var latitude by stringPref("lat", null)
    var longitude by stringPref("lon", null)
    var fahrenheit by boolPref("fahrenheit", false)
    var weatherDetails by boolPref("weather_details", true)
    var refreshMinutes by intPref("refresh_min", 30)

    // ---- Batería ----
    var batteryLevelColors by boolPref("battery_colors", true)

    // ---- Calendario ----
    var calendarDays by intPref("cal_days", 7)
    var calendarMax by intPref("cal_max", 6)

    fun glassStyle() = GlassStyle(
        tint = tint,
        opacity = opacity,
        borderOpacity = borderOpacity,
        sheen = sheen,
        cornerRadiusDp = cornerRadius,
        textColor = textColor,
        textScale = textScale,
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
        WidgetSync.requestUpdate(appContext, 150)
    }

    // ---- Caché del clima ----
    fun weather(): WeatherData? = sp.getString("weather", null)?.let { WeatherData.fromJson(it) }

    fun saveWeather(data: WeatherData?) {
        sp.edit().putString("weather", data?.toJson()).apply()
    }

    // ---- Propiedades que se guardan solas ----
    private fun intPref(key: String, def: Int) =
        Pref(sp.getInt(key, def)) { putInt(key, it) }

    private fun floatPref(key: String, def: Float) =
        Pref(sp.getFloat(key, def)) { putFloat(key, it) }

    private fun boolPref(key: String, def: Boolean) =
        Pref(sp.getBoolean(key, def)) { putBoolean(key, it) }

    private fun stringPref(key: String, def: String?) =
        Pref<String?>(sp.getString(key, def)) { putString(key, it) }

    private inner class Pref<T>(
        initial: T,
        private val write: SharedPreferences.Editor.(T) -> Unit,
    ) : ReadWriteProperty<Any?, T> {
        // mutableStateOf hace que la pantalla de ajustes se redibuje al cambiar.
        private val state = mutableStateOf(initial)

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
