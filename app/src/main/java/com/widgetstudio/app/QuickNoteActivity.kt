package com.widgetstudio.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.lifecycleScope
import com.widgetstudio.app.data.Repo
import com.widgetstudio.app.data.ThemePrefs
import com.widgetstudio.app.model.WidgetDesign
import com.widgetstudio.app.ui.AppTheme
import com.widgetstudio.app.widget.WidgetUpdater
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/** Tapping a widget that contains a note opens this small dialog so the note can be edited in one step. */
class QuickNoteActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val id = intent.getStringExtra("design")
        if (id == null) { finish(); return }
        val repo = Repo.get(this)
        setContent {
            val theme by repo.theme.collectAsState(initial = ThemePrefs())
            val design by produceState<WidgetDesign?>(null) { value = repo.allDesigns().firstOrNull { it.id == id } }
            AppTheme(theme) {
                val d = design
                if (d != null) {
                    var text by remember(d.id) { mutableStateOf(d.note) }
                    AlertDialog(
                        onDismissRequest = { finish() },
                        title = { Text(d.name) },
                        text = {
                            OutlinedTextField(
                                value = text, onValueChange = { text = it }, modifier = Modifier.fillMaxWidth(),
                                minLines = 4, maxLines = 10, label = { Text("Note") }
                            )
                        },
                        confirmButton = {
                            TextButton(onClick = {
                                lifecycleScope.launch(Dispatchers.IO) {
                                    repo.saveDesign(d.copy(note = text))
                                    WidgetUpdater.updateBlocking(applicationContext, designId = d.id)
                                    runOnUiThread { finish() }
                                }
                            }) { Text("Save") }
                        },
                        dismissButton = { TextButton(onClick = { finish() }) { Text("Cancel") } }
                    )
                }
            }
        }
    }
}
