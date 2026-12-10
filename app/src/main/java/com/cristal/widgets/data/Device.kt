package com.cristal.widgets.data

import android.Manifest
import android.content.ContentUris
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.os.BatteryManager
import android.os.PowerManager
import android.provider.CalendarContract
import androidx.core.content.ContextCompat
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Locale

data class BatteryInfo(val level: Int, val charging: Boolean, val powerSave: Boolean = false)

object BatteryReader {
    fun read(context: Context): BatteryInfo {
        val bm = context.getSystemService(BatteryManager::class.java)
        var level = bm?.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY) ?: -1
        var charging = bm?.isCharging ?: false
        if (level !in 0..100) {
            // Algunos teléfonos no reportan la propiedad: usamos el aviso del sistema.
            val sticky: Intent? = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
            val raw = sticky?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
            val scale = sticky?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
            level = if (raw >= 0 && scale > 0) raw * 100 / scale else 0
            val status = sticky?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
            charging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
                status == BatteryManager.BATTERY_STATUS_FULL
        }
        val powerSave = context.getSystemService(PowerManager::class.java)?.isPowerSaveMode ?: false
        return BatteryInfo(level.coerceIn(0, 100), charging, powerSave)
    }
}

data class CalEvent(
    val title: String,
    val begin: Long,
    val end: Long,
    val allDay: Boolean,
    val color: Int,
)

object CalendarRepository {

    private const val DAY_MS = 24L * 60 * 60 * 1000

    fun hasPermission(context: Context) =
        ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CALENDAR) ==
            PackageManager.PERMISSION_GRANTED

    fun upcoming(context: Context, days: Int, max: Int): List<CalEvent> {
        if (!hasPermission(context)) return emptyList()
        val zone = ZoneId.systemDefault()
        val now = System.currentTimeMillis()
        val from = LocalDate.now(zone).atStartOfDay(zone).toInstant().toEpochMilli()
        val to = now + days.coerceAtLeast(1) * DAY_MS

        val uri = CalendarContract.Instances.CONTENT_URI.buildUpon().also {
            ContentUris.appendId(it, from)
            ContentUris.appendId(it, to)
        }.build()
        val projection = arrayOf(
            CalendarContract.Instances.TITLE,
            CalendarContract.Instances.BEGIN,
            CalendarContract.Instances.END,
            CalendarContract.Instances.ALL_DAY,
            CalendarContract.Instances.DISPLAY_COLOR,
        )
        val out = mutableListOf<CalEvent>()
        runCatching {
            context.contentResolver.query(
                uri, projection,
                "${CalendarContract.Instances.VISIBLE} = 1", null,
                "${CalendarContract.Instances.BEGIN} ASC",
            )?.use { c ->
                while (c.moveToNext() && out.size < max) {
                    val allDay = c.getInt(3) == 1
                    var begin = c.getLong(1)
                    var end = c.getLong(2)
                    if (allDay) {
                        // Los eventos de todo el día vienen en UTC: los pasamos a la zona local.
                        begin = utcDayToLocal(begin, zone)
                        end = utcDayToLocal(end, zone)
                    }
                    if (end <= now) continue
                    val color = if (c.isNull(4)) 0xFF8AB4FF.toInt() else c.getInt(4) or 0xFF000000.toInt()
                    out += CalEvent(c.getString(0)?.takeIf { it.isNotBlank() } ?: "(Sin título)", begin, end, allDay, color)
                }
            }
        }
        return out
    }

    fun label(e: CalEvent, use24h: Boolean): String {
        val zone = ZoneId.systemDefault()
        val now = System.currentTimeMillis()
        val day = Instant.ofEpochMilli(e.begin).atZone(zone).toLocalDate()
        val today = LocalDate.now(zone)
        val dayLabel = when (day) {
            today -> "Hoy"
            today.plusDays(1) -> "Mañana"
            else -> day.format(DateTimeFormatter.ofPattern("EEE d", Locale.getDefault()))
                .replaceFirstChar { it.uppercase() }
        }
        val timeFmt = DateTimeFormatter.ofPattern(if (use24h) "HH:mm" else "h:mm a", Locale.getDefault())
        fun time(ms: Long) = Instant.ofEpochMilli(ms).atZone(zone).format(timeFmt)
        return when {
            e.allDay -> "$dayLabel · Todo el día"
            e.begin <= now -> "Ahora · hasta ${time(e.end)}"
            else -> "$dayLabel · ${time(e.begin)}"
        }
    }

    private fun utcDayToLocal(ms: Long, zone: ZoneId): Long =
        Instant.ofEpochMilli(ms).atZone(ZoneOffset.UTC).toLocalDate()
            .atStartOfDay(zone).toInstant().toEpochMilli()
}
