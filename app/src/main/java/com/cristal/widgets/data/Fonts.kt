package com.cristal.widgets.data

import android.content.Context
import android.graphics.Typeface
import androidx.core.content.res.ResourcesCompat
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.abs

/** Una fuente concreta (familia + grosor). */
data class FontFace(
    val familyId: String,
    val weight: Int,
    /** Recurso en res/font, o 0 si es una fuente del sistema. */
    val fontRes: Int,
    /** Nombre de la fuente del sistema (sans-serif-light…), si aplica. */
    val systemName: String?,
    /** Layout del reloj digital que usa esta fuente. */
    val clockLayout: Int,
) {
    val key: String get() = "${familyId}_$weight"
}

data class FontFamilyDef(
    val id: String,
    val name: String,
    val description: String,
    val faces: List<FontFace>,
) {
    val weights: List<Int> get() = faces.map { it.weight }
}

object FontCatalog {

    val families: List<FontFamilyDef> = GENERATED_FAMILIES

    private val cache = ConcurrentHashMap<String, Typeface>()

    fun family(id: String): FontFamilyDef = families.firstOrNull { it.id == id } ?: families.first()

    /** El grosor disponible más cercano al pedido. */
    fun face(familyId: String, weight: Int): FontFace =
        family(familyId).faces.minByOrNull { abs(it.weight - weight) }!!

    fun typeface(context: Context, face: FontFace): Typeface = cache.getOrPut(face.key) {
        if (face.systemName != null) {
            Typeface.create(face.systemName, Typeface.NORMAL)
        } else {
            runCatching { ResourcesCompat.getFont(context, face.fontRes) }.getOrNull() ?: Typeface.DEFAULT
        }
    }

    fun typeface(context: Context, familyId: String, weight: Int): Typeface =
        typeface(context, face(familyId, weight))

    /** Fuente de las etiquetas pequeñas (como SF Pro en iOS). */
    fun ui(context: Context, weight: Int): Typeface = typeface(context, "inter", weight)

    fun weightName(weight: Int): String = when {
        weight <= 150 -> "Fina"
        weight <= 250 -> "Extrafina"
        weight <= 350 -> "Ligera"
        weight <= 450 -> "Normal"
        weight <= 550 -> "Media"
        weight <= 650 -> "Seminegrita"
        weight <= 750 -> "Negrita"
        weight <= 850 -> "Extranegrita"
        else -> "Negra"
    }
}
