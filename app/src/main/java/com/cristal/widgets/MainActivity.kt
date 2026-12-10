package com.cristal.widgets

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.mutableIntStateOf
import com.cristal.widgets.ui.CristalTheme
import com.cristal.widgets.ui.SettingsScreen

class MainActivity : ComponentActivity() {

    private val tab = mutableIntStateOf(TAB_STYLE)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        tab.intValue = intent.getIntExtra(EXTRA_TAB, TAB_STYLE)
        setContent {
            CristalTheme {
                SettingsScreen(
                    selectedTab = tab.intValue,
                    onTabChange = { tab.intValue = it },
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        tab.intValue = intent.getIntExtra(EXTRA_TAB, tab.intValue)
    }

    override fun onResume() {
        super.onResume()
        // Al abrir la app aprovechamos para refrescar batería y calendario.
        WidgetSync.requestUpdate(this, 0)
    }

    companion object {
        const val EXTRA_TAB = "tab"
        const val TAB_STYLE = 0
        const val TAB_CLOCK = 1
        const val TAB_WEATHER = 2
        const val TAB_BATTERY = 3
        const val TAB_CALENDAR = 4
        const val TAB_NOTES = 5
    }
}
