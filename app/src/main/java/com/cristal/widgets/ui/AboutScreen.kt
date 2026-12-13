package com.cristal.widgets.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.cristal.widgets.data.FontCatalog

/** Archivo de licencia de cada familia de fuentes (en assets/licenses). */
private val LICENSES = mapOf(
    "inter" to "inter-OFL.txt", "dmsans" to "dmsans-OFL.txt", "poppins" to "poppins-OFL.txt",
    "montserrat" to "montserrat-OFL.txt", "tektur" to "Tektur-OFL.txt", "pixel" to "PixelifySans-OFL.txt",
    "arcade" to "Silkscreen-OFL.txt", "jura" to "Jura-OFL.txt", "shoulders" to "BigShoulders-OFL.txt",
    "terminal" to "JetBrainsMono-OFL.txt", "wide" to "Boldonse-OFL.txt", "deco" to "PoiretOne-OFL.txt",
    "serif" to "lora-OFL.txt", "crimson" to "crimsontext-OFL.txt", "bitter" to "bitter-OFL.txt",
    "anton" to "anton-OFL.txt", "archivo" to "archivoblack-OFL.txt", "mono" to "anonymouspro-OFL.txt",
    "comic" to "comicrelief-OFL.txt", "slim" to "SmoochSans-OFL.txt", "round" to "Outfit-OFL.txt",
    "grotesk" to "BricolageGrotesque-OFL.txt", "hand" to "NothingYouCouldDo-OFL.txt",
)

@Composable
fun AboutScreen(onBack: () -> Unit) {
    val ios = LocalIos.current
    val context = LocalContext.current
    var license by remember { mutableStateOf<Pair<String, String>?>(null) }
    val version = remember {
        runCatching { context.packageManager.getPackageInfo(context.packageName, 0).versionName }.getOrNull() ?: "—"
    }

    Column(Modifier.fillMaxSize().background(ios.background)) {
        TopBar("Acerca de", "Widgets", onBack)
        LazyColumn(contentPadding = PaddingValues(bottom = NavBarSpace)) {
            item {
                Group(header = "Cristal Widgets") {
                    Cell("Versión") { Text(version, style = IosType.body, color = ios.secondary) }
                    Separator()
                    Cell("Clima", subtitle = "Datos de Open-Meteo.com (CC BY 4.0)")
                    Separator()
                    Cell("Licencia de la app", subtitle = "MIT: libre para usar, modificar y compartir")
                }
            }
            item {
                Group(header = "Fuentes", footer = "Todas bajo la SIL Open Font License 1.1. Toca una para leer su licencia.") {
                    FontCatalog.families.filter { it.id != "system" }.forEachIndexed { i, fam ->
                        if (i > 0) Separator()
                        val file = LICENSES[fam.id]
                        NavCell(fam.name, subtitle = fam.description) {
                            if (file != null) {
                                val text = runCatching {
                                    context.assets.open("licenses/$file").bufferedReader().use { it.readText() }
                                }.getOrDefault("No se encontró la licencia.")
                                license = fam.name to text
                            }
                        }
                    }
                }
            }
            item { Spacer(Modifier.navigationBarsPadding()) }
        }
    }

    license?.let { (name, text) ->
        AlertDialog(
            onDismissRequest = { license = null },
            confirmButton = { TextButton(onClick = { license = null }) { Text("Cerrar") } },
            title = { Text(name, style = IosType.headline) },
            text = {
                Text(
                    text,
                    style = IosType.caption,
                    modifier = Modifier.heightIn(max = 420.dp).verticalScroll(rememberScrollState()),
                )
            },
        )
    }
}
