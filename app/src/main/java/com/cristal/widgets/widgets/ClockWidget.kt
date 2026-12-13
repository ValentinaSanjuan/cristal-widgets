package com.cristal.widgets.widgets

import android.app.AlarmManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.res.ColorStateList
import android.os.Build
import android.os.Bundle
import android.net.Uri
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.widget.RemoteViews
import com.cristal.widgets.MainActivity
import com.cristal.widgets.R
import com.cristal.widgets.data.Prefs
import com.cristal.widgets.data.TextMode
import com.cristal.widgets.render.ClockRender

/**
 * Reloj sin Glance: así puede redibujarse cada minuto de forma barata.
 *
 * Modo normal: la hora se dibuja como imagen (tu fuente, color, cristal y altura)
 * y una alarma exacta despierta al widget al empezar cada minuto. No despierta al
 * teléfono: si la pantalla está apagada, se actualiza en cuanto se enciende.
 *
 * Respaldo: si Android no permite alarmas exactas, se usa TextClock (se mueve solo,
 * pero con la fuente del sistema).
 */
class ClockWidgetReceiver : AppWidgetProvider() {

    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        inBackground { ClockTicker.updateAll(context) }
    }

    override fun onAppWidgetOptionsChanged(context: Context, manager: AppWidgetManager, id: Int, options: Bundle) {
        inBackground { ClockTicker.updateAll(context) }
    }

    override fun onDisabled(context: Context) {
        ClockTicker.cancel(context)
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        when (intent.action) {
            ClockTicker.ACTION_TICK,
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED,
            Intent.ACTION_LOCALE_CHANGED,
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_MY_PACKAGE_REPLACED,
            "android.app.action.SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED",
            -> inBackground { ClockTicker.updateAll(context) }
        }
    }

    /** Dibuja fuera del hilo principal sin que Android cierre el receptor antes de tiempo. */
    private fun inBackground(block: () -> Unit) {
        val pending = goAsync()
        Thread {
            try {
                block()
            } finally {
                pending.finish()
            }
        }.start()
    }
}

object ClockTicker {

    const val ACTION_TICK = "com.cristal.widgets.action.CLOCK_TICK"

    private fun ids(context: Context): IntArray =
        AppWidgetManager.getInstance(context).getAppWidgetIds(ComponentName(context, ClockWidgetReceiver::class.java))

    /** ¿Podemos programar una alarma exacta cada minuto? */
    fun exactAllowed(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return true
        val am = context.getSystemService(AlarmManager::class.java) ?: return false
        return am.canScheduleExactAlarms()
    }

    @Synchronized
    fun updateAll(context: Context) {
        val manager = AppWidgetManager.getInstance(context)
        val ids = ids(context)
        if (ids.isEmpty()) {
            cancel(context)
            return
        }
        val prefs = Prefs(context)
        ids.forEach { id -> runCatching { update(context, manager, id, prefs) } }
        schedule(context, prefs)
    }

    private fun update(context: Context, manager: AppWidgetManager, id: Int, prefs: Prefs) {
        val opts = manager.getAppWidgetOptions(id)
        val w = opts.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH).takeIf { it > 0 }?.toFloat() ?: 250f
        val h = opts.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT).takeIf { it > 0 }?.toFloat() ?: 110f

        val views = when {
            prefs.clockStyle == 1 -> analogViews(context, prefs, w, h)
            exactAllowed(context) -> RemoteViews(context.packageName, R.layout.rv_clock_bitmap).apply {
                setImageViewBitmap(R.id.clock_image, ClockRender.digital(context, prefs, w, h, System.currentTimeMillis()))
                setContentDescription(R.id.clock_image, "Reloj")
            }
            else -> textClockViews(context, prefs, w, h)
        }
        views.setOnClickPendingIntent(R.id.clock_root, appIntent(context))
        manager.updateAppWidget(id, views)
    }

    private fun analogViews(context: Context, prefs: Prefs, w: Float, h: Float): RemoteViews {
        val layout = if (prefs.clockDial == 1) R.layout.rv_analog_light else R.layout.rv_analog_dark
        return RemoteViews(context.packageName, layout).apply {
            setImageViewBitmap(R.id.analog_bg, ClockRender.analogBackground(context, prefs, w, h))
            val look = prefs.clock
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && prefs.clockDial == 0 && look.textMode == TextMode.COLOR) {
                val tint = ColorStateList.valueOf(look.textColor)
                setColorStateList(R.id.analog, "setHourHandTintList", tint)
                setColorStateList(R.id.analog, "setMinuteHandTintList", tint)
            }
        }
    }

    private fun textClockViews(context: Context, prefs: Prefs, w: Float, h: Float): RemoteViews {
        val spec = ClockRender.textClockSpec(prefs, w, h)
        return RemoteViews(context.packageName, R.layout.rv_clock_text).apply {
            setImageViewBitmap(R.id.clock_bg, ClockRender.plainBackground(context, prefs, w, h))
            setCharSequence(R.id.clock_time, "setFormat24Hour", spec.timePattern)
            setCharSequence(R.id.clock_time, "setFormat12Hour", spec.timePattern)
            setTextViewTextSize(R.id.clock_time, TypedValue.COMPLEX_UNIT_DIP, spec.timeSize)
            setTextColor(R.id.clock_time, spec.timeColor)
            for (id in intArrayOf(R.id.clock_date_top, R.id.clock_date_bottom)) {
                setCharSequence(id, "setFormat24Hour", spec.datePattern)
                setCharSequence(id, "setFormat12Hour", spec.datePattern)
                setTextViewTextSize(id, TypedValue.COMPLEX_UNIT_DIP, spec.dateSize)
                setTextColor(id, spec.dateColor)
            }
            setViewVisibility(R.id.clock_date_top, if (spec.dateTop) View.VISIBLE else View.GONE)
            setViewVisibility(R.id.clock_date_bottom, if (spec.dateBottom) View.VISIBLE else View.GONE)
            setInt(R.id.clock_box, "setGravity", if (spec.alignStart) Gravity.START or Gravity.CENTER_VERTICAL else Gravity.CENTER)
        }
    }

    /** Por ahora, tocar el reloj abre Cristal Widgets en sus ajustes. */
    private fun appIntent(context: Context): PendingIntent = PendingIntent.getActivity(
        context, 10,
        Intent(context, MainActivity::class.java)
            .setData(Uri.parse("cristal://widget/clock"))
            .putExtra(MainActivity.EXTRA_WIDGET, "clock")
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
    )

    private fun tickIntent(context: Context): PendingIntent = PendingIntent.getBroadcast(
        context, 1,
        Intent(context, ClockWidgetReceiver::class.java).setAction(ACTION_TICK),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
    )

    /** Programa el siguiente redibujo justo al empezar el próximo minuto. */
    fun schedule(context: Context, prefs: Prefs = Prefs(context)) {
        val am = context.getSystemService(AlarmManager::class.java) ?: return
        val pi = tickIntent(context)
        val needsTick = prefs.clockStyle == 0 && exactAllowed(context) && ids(context).isNotEmpty()
        if (!needsTick) {
            am.cancel(pi)
            return
        }
        val next = (System.currentTimeMillis() / 60_000L + 1) * 60_000L + 50L
        runCatching { am.setExact(AlarmManager.RTC, next, pi) }
            .onFailure { am.setWindow(AlarmManager.RTC, next, 5_000L, pi) }
    }

    fun cancel(context: Context) {
        context.getSystemService(AlarmManager::class.java)?.cancel(tickIntent(context))
    }
}
