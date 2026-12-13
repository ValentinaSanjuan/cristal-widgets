package com.cristal.widgets.data

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import com.cristal.widgets.widgets.PhotoWidgetReceiver
import org.json.JSONObject
import java.io.File
import java.util.UUID

/** Encuadre de una foto: zoom (≥1) y centro de la zona visible (0..1 dentro de la imagen). */
data class Crop(val zoom: Float = 1f, val cx: Float = 0.5f, val cy: Float = 0.5f)

/**
 * Fotos de cada widget. Cada widget de fotos que pongas en la pantalla de inicio
 * tiene su propia carpeta, su intervalo, su marco y el encuadre de cada foto.
 */
object PhotoStore {

    private const val MAX_SIDE = 1600

    private fun sp(context: Context) = context.getSharedPreferences("cristal_photos", Context.MODE_PRIVATE)

    /** Los widgets de fotos que hay ahora en la pantalla de inicio. */
    fun widgetIds(context: Context): List<Int> =
        AppWidgetManager.getInstance(context)
            .getAppWidgetIds(ComponentName(context, PhotoWidgetReceiver::class.java))
            .sorted()

    /** Tamaño del widget en dp (ancho, alto), para encuadrar con su forma real. */
    fun widgetSize(context: Context, id: Int): Pair<Float, Float> {
        val o = AppWidgetManager.getInstance(context).getAppWidgetOptions(id)
        val w = o.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH).takeIf { it > 0 } ?: 170
        val h = o.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT).takeIf { it > 0 } ?: 170
        return w.toFloat() to h.toFloat()
    }

    private fun dir(context: Context, id: Int) = File(context.filesDir, "photos/$id").apply { mkdirs() }

    fun list(context: Context, id: Int): List<File> =
        dir(context, id).listFiles { f -> f.isFile && f.name.endsWith(".jpg") }?.sortedBy { it.name } ?: emptyList()

    fun interval(context: Context, id: Int): Int = sp(context).getInt("interval_$id", 0)
    fun setInterval(context: Context, id: Int, minutes: Int) = sp(context).edit().putInt("interval_$id", minutes).apply()

    fun frame(context: Context, id: Int): Boolean = sp(context).getBoolean("frame_$id", true)
    fun setFrame(context: Context, id: Int, on: Boolean) = sp(context).edit().putBoolean("frame_$id", on).apply()

    fun crop(context: Context, id: Int, file: File): Crop {
        val raw = sp(context).getString("crop_${id}_${file.name}", null) ?: return Crop()
        return runCatching {
            val o = JSONObject(raw)
            Crop(o.getDouble("z").toFloat(), o.getDouble("x").toFloat(), o.getDouble("y").toFloat())
        }.getOrDefault(Crop())
    }

    fun setCrop(context: Context, id: Int, file: File, crop: Crop) {
        val o = JSONObject().put("z", crop.zoom.toDouble()).put("x", crop.cx.toDouble()).put("y", crop.cy.toDouble())
        sp(context).edit().putString("crop_${id}_${file.name}", o.toString()).apply()
    }

    /** Foto que toca mostrar ahora en ese widget, según su intervalo. */
    fun current(context: Context, id: Int): File? {
        val all = list(context, id)
        if (all.isEmpty()) return null
        val interval = interval(context, id)
        if (interval <= 0) return all.first()
        val slot = System.currentTimeMillis() / (interval * 60_000L)
        return all[(slot % all.size).toInt()]
    }

    /** Copia la foto reducida y girada según su orientación. Llamar fuera del hilo principal. */
    fun add(context: Context, id: Int, uri: Uri): Boolean = runCatching {
        val resolver = context.contentResolver
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
        var sample = 1
        while (bounds.outWidth / sample > MAX_SIDE * 2 || bounds.outHeight / sample > MAX_SIDE * 2) sample *= 2
        var bmp = resolver.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = sample })
        } ?: return false

        val rotation = runCatching {
            resolver.openInputStream(uri)?.use {
                when (ExifInterface(it).getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)) {
                    ExifInterface.ORIENTATION_ROTATE_90 -> 90
                    ExifInterface.ORIENTATION_ROTATE_180 -> 180
                    ExifInterface.ORIENTATION_ROTATE_270 -> 270
                    else -> 0
                }
            } ?: 0
        }.getOrDefault(0)
        val scale = minOf(1f, MAX_SIDE.toFloat() / maxOf(bmp.width, bmp.height))
        if (rotation != 0 || scale < 1f) {
            val m = Matrix().apply {
                postScale(scale, scale)
                postRotate(rotation.toFloat())
            }
            bmp = Bitmap.createBitmap(bmp, 0, 0, bmp.width, bmp.height, m, true)
        }
        File(dir(context, id), "${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(6)}.jpg")
            .outputStream().use { bmp.compress(Bitmap.CompressFormat.JPEG, 90, it) }
        true
    }.getOrDefault(false)

    fun remove(context: Context, id: Int, file: File) {
        runCatching { file.delete() }
        sp(context).edit().remove("crop_${id}_${file.name}").apply()
    }

    /** Borra las fotos de widgets que ya se quitaron de la pantalla de inicio. */
    fun cleanup(context: Context, removedIds: IntArray) {
        removedIds.forEach { id -> runCatching { File(context.filesDir, "photos/$id").deleteRecursively() } }
    }

    fun decode(file: File, maxSide: Int): Bitmap? = runCatching {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.path, bounds)
        var sample = 1
        while (bounds.outWidth / (sample * 2) >= maxSide && bounds.outHeight / (sample * 2) >= maxSide) sample *= 2
        BitmapFactory.decodeFile(file.path, BitmapFactory.Options().apply { inSampleSize = sample })
    }.getOrNull()

    /**
     * Parte de la imagen que se ve con un encuadre, para una caja de proporción [boxW]:[boxH].
     * Devuelve (izq, arriba, ancho, alto) en píxeles de la imagen.
     */
    fun visibleRect(imgW: Int, imgH: Int, boxW: Float, boxH: Float, crop: Crop): FloatArray {
        val base = maxOf(boxW / imgW, boxH / imgH) * crop.zoom.coerceAtLeast(1f)
        val vw = (boxW / base).coerceAtMost(imgW.toFloat())
        val vh = (boxH / base).coerceAtMost(imgH.toFloat())
        val left = (crop.cx * imgW - vw / 2f).coerceIn(0f, imgW - vw)
        val top = (crop.cy * imgH - vh / 2f).coerceIn(0f, imgH - vh)
        return floatArrayOf(left, top, vw, vh)
    }
}
