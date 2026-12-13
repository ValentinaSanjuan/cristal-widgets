package com.cristal.widgets

import android.app.Application
import android.content.Context
import androidx.glance.appwidget.updateAll
import com.cristal.widgets.widgets.BatteryWidget
import com.cristal.widgets.widgets.CalendarWidget
import com.cristal.widgets.widgets.ClockTicker
import com.cristal.widgets.widgets.NotesWidget
import com.cristal.widgets.widgets.PhotoWidget
import com.cristal.widgets.widgets.WeatherWidget
import com.cristal.widgets.work.RefreshWorker
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

class CristalApp : Application() {
    override fun onCreate() {
        super.onCreate()
        RefreshWorker.schedule(this)
        // Las alarmas se borran si la app se cierra a la fuerza: las volvemos a programar.
        runCatching { ClockTicker.schedule(this) }
    }
}

/**
 * Avisa a todos los widgets que algo cambió.
 * Los widgets escuchan [version]; al subir, se vuelven a dibujar con los datos nuevos.
 */
object WidgetSync {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val _version = MutableStateFlow(0L)
    val version: StateFlow<Long> = _version
    private var pending: Job? = null

    /** Agrupa cambios rápidos (por ejemplo, mover un deslizador) en una sola actualización. */
    @Synchronized
    fun requestUpdate(context: Context, delayMs: Long = 350) {
        val app = context.applicationContext
        pending?.cancel()
        pending = scope.launch {
            delay(delayMs)
            updateNow(app)
        }
    }

    suspend fun updateNow(context: Context) {
        _version.value = _version.value + 1
        val app = context.applicationContext
        runCatching { ClockTicker.updateAll(app) }
        runCatching { WeatherWidget().updateAll(app) }
        runCatching { BatteryWidget().updateAll(app) }
        runCatching { CalendarWidget().updateAll(app) }
        runCatching { NotesWidget().updateAll(app) }
        runCatching { PhotoWidget().updateAll(app) }
    }
}
