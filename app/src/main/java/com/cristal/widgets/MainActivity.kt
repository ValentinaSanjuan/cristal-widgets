package com.cristal.widgets

import android.content.Intent
import android.os.Bundle
import android.graphics.Color
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.mutableStateOf
import com.cristal.widgets.data.WidgetKind
import com.cristal.widgets.ui.CristalApp
import com.cristal.widgets.ui.CristalTheme
import com.cristal.widgets.ui.Screen

class MainActivity : ComponentActivity() {

    private val screen = mutableStateOf<Screen>(Screen.Home)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Siempre oscura: iconos claros en las barras del sistema.
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
        )
        screenFrom(intent)?.let { screen.value = it }
        setContent {
            CristalTheme {
                CristalApp(screen.value) { screen.value = it }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        screenFrom(intent)?.let { screen.value = it }
    }

    override fun onResume() {
        super.onResume()
        // Al abrir la app aprovechamos para refrescar batería y calendario.
        WidgetSync.requestUpdate(this, 0)
    }

    private fun screenFrom(intent: Intent?): Screen? {
        val key = intent?.getStringExtra(EXTRA_WIDGET) ?: return null
        val photoId = intent.getIntExtra(EXTRA_PHOTO_ID, -1)
        return WidgetKind.entries.firstOrNull { it.key == key }?.let { Screen.Detail(it, photoId) }
    }

    companion object {
        const val EXTRA_WIDGET = "widget"
        const val EXTRA_PHOTO_ID = "photo_widget_id"
    }
}
