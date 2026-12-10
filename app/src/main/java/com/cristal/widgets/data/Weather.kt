package com.cristal.widgets.data

import android.content.Context
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.Locale

data class City(
    val name: String,
    val region: String,
    val country: String,
    val lat: Double,
    val lon: Double,
) {
    val label: String
        get() = listOf(name, region, country).filter { it.isNotBlank() }.distinct().joinToString(", ")
}

data class WeatherData(
    val temp: Double,
    val feels: Double,
    val code: Int,
    val isDay: Boolean,
    val humidity: Int,
    val wind: Double,
    val max: Double,
    val min: Double,
    val fahrenheit: Boolean,
    val updatedAt: Long,
) {
    fun toJson(): String = JSONObject()
        .put("temp", temp).put("feels", feels).put("code", code).put("day", isDay)
        .put("hum", humidity).put("wind", wind).put("max", max).put("min", min)
        .put("f", fahrenheit).put("at", updatedAt)
        .toString()

    companion object {
        fun fromJson(s: String): WeatherData? = runCatching {
            val o = JSONObject(s)
            WeatherData(
                temp = o.getDouble("temp"),
                feels = o.getDouble("feels"),
                code = o.getInt("code"),
                isDay = o.getBoolean("day"),
                humidity = o.getInt("hum"),
                wind = o.getDouble("wind"),
                max = o.getDouble("max"),
                min = o.getDouble("min"),
                fahrenheit = o.optBoolean("f"),
                updatedAt = o.getLong("at"),
            )
        }.getOrNull()
    }
}

/** Clima con Open-Meteo: gratis y sin clave de API. */
object WeatherRepository {

    /** Llamar fuera del hilo principal. */
    fun searchCities(query: String): List<City> {
        val q = URLEncoder.encode(query.trim(), "UTF-8")
        val lang = if (Locale.getDefault().language == "en") "en" else "es"
        val json = JSONObject(
            httpGet("https://geocoding-api.open-meteo.com/v1/search?name=$q&count=8&language=$lang&format=json")
        )
        val arr = json.optJSONArray("results") ?: return emptyList()
        return (0 until arr.length()).map { i ->
            val o = arr.getJSONObject(i)
            City(
                name = o.optString("name"),
                region = o.optString("admin1"),
                country = o.optString("country"),
                lat = o.getDouble("latitude"),
                lon = o.getDouble("longitude"),
            )
        }
    }

    /** Descarga el clima de la ciudad guardada. Llamar fuera del hilo principal. */
    fun refresh(context: Context): Boolean {
        val prefs = Prefs(context)
        val lat = prefs.latitude?.toDoubleOrNull() ?: return false
        val lon = prefs.longitude?.toDoubleOrNull() ?: return false
        val f = prefs.fahrenheit
        // Locale.US: en español el decimal sería una coma y la URL fallaría.
        val url = String.format(
            Locale.US,
            "https://api.open-meteo.com/v1/forecast?latitude=%.4f&longitude=%.4f" +
                "&current=temperature_2m,apparent_temperature,relative_humidity_2m,weather_code,is_day,wind_speed_10m" +
                "&daily=temperature_2m_max,temperature_2m_min&timezone=auto&forecast_days=1%s",
            lat, lon,
            if (f) "&temperature_unit=fahrenheit&wind_speed_unit=mph" else "",
        )
        val json = JSONObject(httpGet(url))
        val cur = json.getJSONObject("current")
        val daily = json.getJSONObject("daily")
        prefs.saveWeather(
            WeatherData(
                temp = cur.getDouble("temperature_2m"),
                feels = cur.optDouble("apparent_temperature", cur.getDouble("temperature_2m")),
                code = cur.optInt("weather_code"),
                isDay = cur.optInt("is_day", 1) == 1,
                humidity = cur.optInt("relative_humidity_2m"),
                wind = cur.optDouble("wind_speed_10m", 0.0),
                max = daily.getJSONArray("temperature_2m_max").getDouble(0),
                min = daily.getJSONArray("temperature_2m_min").getDouble(0),
                fahrenheit = f,
                updatedAt = System.currentTimeMillis(),
            )
        )
        return true
    }

    private fun httpGet(url: String): String {
        val conn = URL(url).openConnection() as HttpURLConnection
        conn.connectTimeout = 10_000
        conn.readTimeout = 10_000
        conn.setRequestProperty("User-Agent", "CristalWidgets/1.0 (Android)")
        try {
            if (conn.responseCode !in 200..299) error("HTTP ${conn.responseCode}")
            return conn.inputStream.bufferedReader().use { it.readText() }
        } finally {
            conn.disconnect()
        }
    }
}

/** Códigos WMO que usa Open-Meteo. */
object WeatherCodes {
    fun describe(code: Int): String = when (code) {
        0 -> "Despejado"
        1 -> "Mayormente despejado"
        2 -> "Parcialmente nublado"
        3 -> "Nublado"
        45, 48 -> "Niebla"
        51, 53, 55 -> "Llovizna"
        56, 57 -> "Llovizna helada"
        61, 63 -> "Lluvia"
        65 -> "Lluvia fuerte"
        66, 67 -> "Lluvia helada"
        71, 73, 75, 77 -> "Nieve"
        80, 81 -> "Chubascos"
        82 -> "Chubascos fuertes"
        85, 86 -> "Chubascos de nieve"
        95 -> "Tormenta"
        96, 99 -> "Tormenta con granizo"
        else -> "—"
    }

    fun emoji(code: Int, isDay: Boolean): String = when (code) {
        0 -> if (isDay) "☀️" else "🌙"
        1 -> if (isDay) "🌤️" else "🌙"
        2 -> if (isDay) "⛅" else "☁️"
        3 -> "☁️"
        45, 48 -> "🌫️"
        51, 53, 55, 56, 57, 80, 81 -> "🌦️"
        61, 63, 65, 66, 67, 82 -> "🌧️"
        71, 73, 75, 77, 85, 86 -> "❄️"
        95, 96, 99 -> "⛈️"
        else -> "🌡️"
    }
}
