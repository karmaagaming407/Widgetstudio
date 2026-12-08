package com.widgetstudio.app

import android.appwidget.AppWidgetManager
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.lifecycleScope
import com.widgetstudio.app.data.Repo
import com.widgetstudio.app.data.ThemePrefs
import com.widgetstudio.app.model.Templates
import com.widgetstudio.app.model.WidgetDesign
import com.widgetstudio.app.ui.AppTheme
import com.widgetstudio.app.ui.DesignThumb
import com.widgetstudio.app.widget.WidgetUpdater
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Shown by the launcher when a Widget Studio widget is added (or reconfigured).
 * If the user used "Add to home screen" inside the app, the pending design is applied silently instead.
 */
class ConfigureActivity : ComponentActivity() {
    private var widgetId = AppWidgetManager.INVALID_APPWIDGET_ID

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setResult(RESULT_CANCELED)
        widgetId = intent.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID)
        if (widgetId == AppWidgetManager.INVALID_APPWIDGET_ID) { finish(); return }
        val repo = Repo.get(this)

        lifecycleScope.launch {
            val pending = withContext(Dispatchers.IO) { repo.takePending() }
            if (pending != null) bindAndFinish(pending)
        }

        setContent {
            val theme by repo.theme.collectAsState(initial = ThemePrefs())
            val designs by repo.designs.collectAsState(initial = null)
            AppTheme(theme) {
                Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    LazyColumn(Modifier.statusBarsPadding().padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        item {
                            Spacer(Modifier.height(16.dp))
                            Text("Choose a design", style = MaterialTheme.typography.headlineMedium)
                            Text("Pick one of your widgets, or start from a template.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        val list = designs.orEmpty()
                        if (list.isNotEmpty()) item { Text("Your widgets", style = MaterialTheme.typography.titleMedium) }
                        items(list, key = { it.id }) { d ->
                            Card(Modifier.fillMaxWidth().clickable { bindAndFinish(d.id) }) {
                                Column(Modifier.padding(12.dp)) {
                                    DesignThumb(d, Modifier.fillMaxWidth())
                                    Spacer(Modifier.height(8.dp))
                                    Text(d.name, style = MaterialTheme.typography.titleSmall)
                                }
                            }
                        }
                        item { Text("Templates", style = MaterialTheme.typography.titleMedium) }
                        items(Templates.all, key = { it.id }) { t ->
                            Card(Modifier.fillMaxWidth().clickable { createFromTemplate(t) }) {
                                Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                    DesignThumb(t.base, Modifier.width(140.dp))
                                    Column(Modifier.padding(start = 12.dp)) {
                                        Text(t.name, style = MaterialTheme.typography.titleSmall)
                                        Text(t.category, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
                                    }
                                }
                            }
                        }
                        item {
                            OutlinedButton(onClick = {
                                startActivity(Intent(this@ConfigureActivity, MainActivity::class.java))
                            }, modifier = Modifier.fillMaxWidth()) { Text("Open Widget Studio to design one") }
                            Spacer(Modifier.height(32.dp))
                        }
                    }
                }
            }
        }
    }

    private fun createFromTemplate(t: Templates.Tpl) {
        val d = Templates.create(t)
        lifecycleScope.launch {
            withContext(Dispatchers.IO) { Repo.get(this@ConfigureActivity).saveDesign(d) }
            bindAndFinish(d.id)
        }
    }

    private fun bindAndFinish(designId: String) {
        lifecycleScope.launch {
            withContext(Dispatchers.IO) {
                Repo.get(this@ConfigureActivity).bind(widgetId, designId)
                WidgetUpdater.updateBlocking(applicationContext, intArrayOf(widgetId))
            }
            setResult(RESULT_OK, Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widgetId))
            finish()
        }
    }
}
