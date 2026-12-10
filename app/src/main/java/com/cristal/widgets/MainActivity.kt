package com.cristal.widgets

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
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
        enableEdgeToEdge()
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
        return WidgetKind.entries.firstOrNull { it.key == key }?.let { Screen.Detail(it) }
    }

    companion object {
        const val EXTRA_WIDGET = "widget"
    }
}
