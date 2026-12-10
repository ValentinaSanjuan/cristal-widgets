package com.cristal.widgets.work

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.cristal.widgets.WidgetSync
import com.cristal.widgets.data.Prefs
import com.cristal.widgets.data.WeatherRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.concurrent.TimeUnit

/** Cada cierto tiempo descarga el clima y refresca batería y calendario. */
class RefreshWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        withContext(Dispatchers.IO) {
            runCatching { WeatherRepository.refresh(applicationContext) }
        }
        WidgetSync.updateNow(applicationContext)
        return Result.success()
    }

    companion object {
        private const val NAME = "cristal_refresh"

        fun schedule(context: Context, replace: Boolean = false) {
            // Android no permite intervalos menores de 15 minutos.
            val minutes = Prefs(context).refreshMinutes.coerceAtLeast(15).toLong()
            val request = PeriodicWorkRequestBuilder<RefreshWorker>(minutes, TimeUnit.MINUTES).build()
            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                NAME,
                if (replace) ExistingPeriodicWorkPolicy.UPDATE else ExistingPeriodicWorkPolicy.KEEP,
                request,
            )
        }
    }
}
