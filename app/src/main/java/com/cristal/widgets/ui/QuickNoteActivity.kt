package com.cristal.widgets.ui

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import com.cristal.widgets.WidgetSync
import com.cristal.widgets.data.Note
import com.cristal.widgets.data.Prefs

/**
 * Ventanita flotante que se abre desde el widget de notas: escribes, guardas y
 * vuelves a la pantalla de inicio sin entrar a la app.
 */
class QuickNoteActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
        )
        val prefs = Prefs(this)
        val notes = prefs.notes()
        val index = intent.getIntExtra(EXTRA_INDEX, -1).takeIf { it in notes.indices } ?: -1
        val initial = if (index >= 0) notes[index].text else ""
        setContent {
            CristalTheme {
                QuickNoteSheet(
                    title = prefs.notesTitle,
                    initial = initial,
                    editing = index >= 0,
                    onSave = { text ->
                        save(index, text)
                        finish()
                    },
                    onDelete = {
                        delete(index)
                        finish()
                    },
                    onCancel = { finish() },
                )
            }
        }
    }

    private fun save(index: Int, text: String) {
        val prefs = Prefs(this)
        val list = prefs.notes().toMutableList()
        val clean = text.trim()
        when {
            clean.isEmpty() && index in list.indices -> list.removeAt(index)
            clean.isEmpty() -> return
            index in list.indices -> list[index] = list[index].copy(text = clean)
            else -> list += Note(clean)
        }
        prefs.saveNotes(list)
        WidgetSync.requestUpdate(this, 0)
    }

    private fun delete(index: Int) {
        val prefs = Prefs(this)
        val list = prefs.notes().toMutableList()
        if (index in list.indices) {
            list.removeAt(index)
            prefs.saveNotes(list)
            WidgetSync.requestUpdate(this, 0)
        }
    }

    companion object {
        const val EXTRA_INDEX = "note_index"
    }
}

@Composable
private fun QuickNoteSheet(
    title: String,
    initial: String,
    editing: Boolean,
    onSave: (String) -> Unit,
    onDelete: () -> Unit,
    onCancel: () -> Unit,
) {
    val ios = LocalIos.current
    var value by remember { mutableStateOf(TextFieldValue(initial, TextRange(initial.length))) }
    var visible by remember { mutableStateOf(false) }
    val focus = remember { FocusRequester() }
    val keyboard = LocalSoftwareKeyboardController.current
    LaunchedEffect(Unit) {
        visible = true
        runCatching { focus.requestFocus() }
        keyboard?.show()
    }

    Box(
        Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.32f))
            .clickable(remember { MutableInteractionSource() }, indication = null, onClick = onCancel),
        contentAlignment = Alignment.BottomCenter,
    ) {
        AnimatedVisibility(
            visible = visible,
            enter = slideInVertically(spring(dampingRatio = 0.85f, stiffness = 500f)) { it } + fadeIn(),
        ) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
                    .background(ios.sheet)
                    .clickable(remember { MutableInteractionSource() }, indication = null) {}
                    .navigationBarsPadding()
                    .imePadding()
                    .padding(20.dp),
            ) {
                Text(if (editing) "Editar nota" else "Nueva nota", style = IosType.headline, color = ios.label)
                Text(title, style = IosType.footnote, color = ios.secondary)
                Spacer(Modifier.height(14.dp))
                Box(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(ios.fill)
                        .padding(14.dp),
                ) {
                    if (value.text.isEmpty()) Text("Escribe aquí…", style = IosType.body, color = ios.tertiary)
                    BasicTextField(
                        value = value,
                        onValueChange = { value = it },
                        textStyle = IosType.body.copy(color = ios.label),
                        cursorBrush = SolidColor(ios.accent),
                        modifier = Modifier.fillMaxWidth().heightIn(min = 24.dp, max = 160.dp).focusRequester(focus),
                    )
                }
                Spacer(Modifier.height(16.dp))
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        "Cancelar",
                        style = IosType.body,
                        color = ios.accent,
                        modifier = Modifier.clip(RoundedCornerShape(10.dp)).clickable(onClick = onCancel).padding(10.dp),
                    )
                    if (editing) {
                        Text(
                            "Borrar",
                            style = IosType.body,
                            color = ios.red,
                            modifier = Modifier.clip(RoundedCornerShape(10.dp)).clickable(onClick = onDelete).padding(10.dp),
                        )
                    }
                    Spacer(Modifier.weight(1f))
                    PillButton("Guardar", modifier = Modifier.width(130.dp)) { onSave(value.text) }
                }
            }
        }
    }
}
