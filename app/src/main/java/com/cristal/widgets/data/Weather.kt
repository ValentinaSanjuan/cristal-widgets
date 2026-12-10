package com.cristal.widgets.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneOffset
import java.time.temporal.ChronoUnit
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

data class HourForecast(val hour: Int, val temp: Double, val code: Int, val isDay: Boolean)

data class DayForecast(val epochDay: Long, val code: Int, val max: Double, val min: Double)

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
    val hours: List<HourForecast> = emptyList(),
    val days: List<DayForecast> = emptyList(),
) {
    fun toJson(): String {
        val h = JSONArray()
        hours.forEach { h.put(JSONObject().put("h", it.hour).put("t", it.temp).put("c", it.code).put("d", it.isDay)) }
        val d = JSONArray()
        days.forEach { d.put(JSONObject().put("e", it.epochDay).put("c", it.code).put("x", it.max).put("n", it.min)) }
        return JSONObject()
            .put("temp", temp).put("feels", feels).put("code", code).put("day", isDay)
            .put("hum", humidity).put("wind", wind).put("max", max).put("min", min)
            .put("f", fahrenheit).put("at", updatedAt).put("hours", h).put("days", d)
            .toString()
    }

    companion object {
        fun fromJson(s: String): WeatherData? = runCatching {
            val o = JSONObject(s)
            val h = o.optJSONArray("hours") ?: JSONArray()
            val d = o.optJSONArray("days") ?: JSONArray()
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
                hours = (0 until h.length()).map {
                    val x = h.getJSONObject(it)
                    HourForecast(x.getInt("h"), x.getDouble("t"), x.getInt("c"), x.getBoolean("d"))
                },
                days = (0 until d.length()).map {
                    val x = d.getJSONObject(it)
                    DayForecast(x.getLong("e"), x.getInt("c"), x.getDouble("x"), x.getDouble("n"))
                },
            )
        }.getOrNull()

        /** Datos de ejemplo para la vista previa cuando aún no hay ciudad. */
        fun sample(): WeatherData {
            val now = LocalDateTime.now()
            val today = LocalDate.now().toEpochDay()
            val temps = listOf(24.0, 25.0, 25.0, 23.0, 21.0, 19.0)
            val codes = listOf(1, 2, 2, 3, 61, 3)
            return WeatherData(
                temp = 24.0, feels = 25.0, code = 1, isDay = true, humidity = 58, wind = 9.0,
                max = 26.0, min = 15.0, fahrenheit = false, updatedAt = System.currentTimeMillis(),
                hours = temps.mapIndexed { i, t ->
                    val hour = (now.hour + i) % 24
                    HourForecast(hour, t, codes[i], hour in 6..18)
                },
                days = listOf(
                    DayForecast(today, 1, 26.0, 15.0),
                    DayForecast(today + 1, 61, 22.0, 14.0),
                    DayForecast(today + 2, 3, 23.0, 15.0),
                    DayForecast(today + 3, 0, 27.0, 16.0),
                    DayForecast(today + 4, 2, 25.0, 15.0),
                    DayForecast(today + 5, 95, 21.0, 13.0),
                ),
            )
        }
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
                "&hourly=temperature_2m,weather_code,is_day" +
                "&daily=weather_code,temperature_2m_max,temperature_2m_min" +
                "&timezone=auto&forecast_days=6%s",
            lat, lon,
            if (f) "&temperature_unit=fahrenheit&wind_speed_unit=mph" else "",
        )
        val json = JSONObject(httpGet(url))
        val cur = json.getJSONObject("current")
        val daily = json.getJSONObject("daily")
        val offset = json.optInt("utc_offset_seconds", 0)

        // Próximas 6 horas, contadas desde la hora actual en la ciudad elegida.
        val localNow = LocalDateTime.ofInstant(Instant.now(), ZoneOffset.ofTotalSeconds(offset))
            .truncatedTo(ChronoUnit.HOURS)
        val hours = mutableListOf<HourForecast>()
        json.optJSONObject("hourly")?.let { hourly ->
            val times = hourly.getJSONArray("time")
            val temps = hourly.getJSONArray("temperature_2m")
            val codes = hourly.getJSONArray("weather_code")
            val days = hourly.optJSONArray("is_day")
            for (i in 0 until times.length()) {
                val t = LocalDateTime.parse(times.getString(i))
                if (t.isBefore(localNow)) continue
                hours += HourForecast(t.hour, temps.getDouble(i), codes.optInt(i), (days?.optInt(i, 1) ?: 1) == 1)
                if (hours.size == 6) break
            }
        }

        val dTimes = daily.getJSONArray("time")
        val dCodes = daily.getJSONArray("weather_code")
        val dMax = daily.getJSONArray("temperature_2m_max")
        val dMin = daily.getJSONArray("temperature_2m_min")
        val days = (0 until dTimes.length()).map {
            DayForecast(LocalDate.parse(dTimes.getString(it)).toEpochDay(), dCodes.optInt(it), dMax.getDouble(it), dMin.getDouble(it))
        }

        prefs.saveWeather(
            WeatherData(
                temp = cur.getDouble("temperature_2m"),
                feels = cur.optDouble("apparent_temperature", cur.getDouble("temperature_2m")),
                code = cur.optInt("weather_code"),
                isDay = cur.optInt("is_day", 1) == 1,
                humidity = cur.optInt("relative_humidity_2m"),
                wind = cur.optDouble("wind_speed_10m", 0.0),
                max = dMax.getDouble(0),
                min = dMin.getDouble(0),
                fahrenheit = f,
                updatedAt = System.currentTimeMillis(),
                hours = hours,
                days = days,
            )
        )
        return true
    }

    private fun httpGet(url: String): String {
        val conn = URL(url).openConnection() as HttpURLConnection
        conn.connectTimeout = 10_000
        conn.readTimeout = 10_000
        conn.setRequestProperty("User-Agent", "CristalWidgets/2.0 (Android)")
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
    enum class Kind { CLEAR, PARTLY, CLOUDY, FOG, DRIZZLE, RAIN, SNOW, STORM }

    fun kind(code: Int): Kind = when (code) {
        0, 1 -> Kind.CLEAR
        2 -> Kind.PARTLY
        3 -> Kind.CLOUDY
        45, 48 -> Kind.FOG
        51, 53, 55, 56, 57 -> Kind.DRIZZLE
        61, 63, 65, 66, 67, 80, 81, 82 -> Kind.RAIN
        71, 73, 75, 77, 85, 86 -> Kind.SNOW
        95, 96, 99 -> Kind.STORM
        else -> Kind.CLOUDY
    }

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

    /** Colores del cielo (arriba, abajo) como en la app Clima de iOS. */
    fun sky(code: Int, isDay: Boolean): IntArray = when (kind(code)) {
        Kind.CLEAR, Kind.PARTLY ->
            if (isDay) intArrayOf(0xFF2F7FD8.toInt(), 0xFF6CB2F2.toInt())
            else intArrayOf(0xFF0A1633.toInt(), 0xFF2C3E6E.toInt())
        Kind.CLOUDY, Kind.FOG ->
            if (isDay) intArrayOf(0xFF566E88.toInt(), 0xFF91A5BA.toInt())
            else intArrayOf(0xFF1C2433.toInt(), 0xFF3B4659.toInt())
        Kind.DRIZZLE, Kind.RAIN ->
            if (isDay) intArrayOf(0xFF3D4E63.toInt(), 0xFF6E7F93.toInt())
            else intArrayOf(0xFF161D2A.toInt(), 0xFF323C4D.toInt())
        Kind.SNOW -> intArrayOf(0xFF7189A8.toInt(), 0xFFB3C3D6.toInt())
        Kind.STORM -> intArrayOf(0xFF23263A.toInt(), 0xFF4D5370.toInt())
    }
}
