package com.widgetstudio.app.ui

import android.content.Intent
import android.net.Uri
import android.provider.Settings
import android.widget.Toast
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.widgetstudio.app.AppViewModel
import com.widgetstudio.app.PinSize
import com.widgetstudio.app.model.Templates
import com.widgetstudio.app.model.WidgetDesign

@Composable
fun WidgetStudioApp(vm: AppViewModel) {
    val theme by vm.theme.collectAsState()
    AppTheme(theme) {
        Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            Crossfade(targetState = vm.editing != null, label = "editor") { editing ->
                if (editing) EditorScreen(vm) else MainShell(vm)
            }
        }
    }
}

@Composable
private fun MainShell(vm: AppViewModel) {
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            NavigationBar {
                NavigationBarItem(selected = vm.tab == 0, onClick = { vm.tab = 0 }, icon = { Icon(Icons.Default.Home, null) }, label = { Text("My widgets") })
                NavigationBarItem(selected = vm.tab == 1, onClick = { vm.tab = 1 }, icon = { Icon(Icons.Default.Add, null) }, label = { Text("Templates") })
                NavigationBarItem(selected = vm.tab == 2, onClick = { vm.tab = 2 }, icon = { Icon(Icons.Default.Settings, null) }, label = { Text("Theme") })
            }
        },
        floatingActionButton = {
            if (vm.tab == 0) ExtendedFloatingActionButton(onClick = { vm.tab = 1 }, icon = { Icon(Icons.Default.Add, null) }, text = { Text("New widget") })
        }
    ) { pad ->
        Box(Modifier.padding(pad).fillMaxSize()) {
            Crossfade(targetState = vm.tab, label = "tab") { t ->
                when (t) {
                    0 -> LibraryScreen(vm)
                    1 -> TemplatesScreen(vm)
                    else -> SettingsScreen(vm)
                }
            }
        }
    }
}

@Composable
private fun Header(title: String, subtitle: String) {
    Column(Modifier.padding(start = 20.dp, end = 20.dp, top = 24.dp, bottom = 8.dp)) {
        Text(title, style = MaterialTheme.typography.headlineLarge)
        Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

// ---------------- Library ----------------

@Composable
private fun LibraryScreen(vm: AppViewModel) {
    val designs by vm.designs.collectAsState()
    var pinFor by remember { mutableStateOf<WidgetDesign?>(null) }
    var deleteFor by remember { mutableStateOf<WidgetDesign?>(null) }
    val list = designs

    Column(Modifier.fillMaxSize()) {
        Header("Widget Studio", "Your widgets. Add them from the home screen widget picker, or pin them below.")
        when {
            list == null -> Unit
            list.isEmpty() -> Column(Modifier.fillMaxSize().padding(32.dp), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
                Text("No widgets yet", style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(8.dp))
                Text("Pick a template to create your first one.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(16.dp))
                Button(onClick = { vm.tab = 1 }) { Text("Browse templates") }
            }
            else -> LazyVerticalGrid(
                columns = GridCells.Adaptive(170.dp), contentPadding = PaddingValues(16.dp, 8.dp, 16.dp, 96.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(list, key = { it.id }) { d ->
                    var menu by remember { mutableStateOf(false) }
                    Card(
                        onClick = { vm.update(d) },
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
                    ) {
                        Column(Modifier.padding(10.dp)) {
                            DesignThumb(d, Modifier.fillMaxWidth())
                            Row(Modifier.fillMaxWidth().padding(top = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f)) {
                                    Text(d.name, style = MaterialTheme.typography.titleSmall, maxLines = 1)
                                    Text(d.category, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Box {
                                    IconButton(onClick = { menu = true }) { Icon(Icons.Default.MoreVert, "More") }
                                    DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                                        DropdownMenuItem(text = { Text("Edit") }, onClick = { menu = false; vm.update(d) })
                                        DropdownMenuItem(text = { Text("Duplicate") }, onClick = { menu = false; vm.duplicate(d) })
                                        DropdownMenuItem(text = { Text("Add to home screen") }, onClick = { menu = false; pinFor = d })
                                        DropdownMenuItem(text = { Text("Delete") }, onClick = { menu = false; deleteFor = d })
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    pinFor?.let { d -> PinDialog(vm, d) { pinFor = null } }
    deleteFor?.let { d ->
        AlertDialog(
            onDismissRequest = { deleteFor = null },
            title = { Text("Delete \"${d.name}\"?") },
            text = { Text("Widgets on your home screen that use it will ask you to choose another design.") },
            confirmButton = { TextButton(onClick = { vm.delete(d); deleteFor = null }) { Text("Delete") } },
            dismissButton = { TextButton(onClick = { deleteFor = null }) { Text("Cancel") } }
        )
    }
}

@Composable
fun PinDialog(vm: AppViewModel, d: WidgetDesign, onDone: () -> Unit) {
    val ctx = LocalContext.current
    AlertDialog(
        onDismissRequest = onDone,
        title = { Text("Add to home screen") },
        text = {
            Column {
                Text("Choose the starting size. You can resize it on the home screen afterwards.", style = MaterialTheme.typography.bodyMedium)
                Spacer(Modifier.height(8.dp))
                PinSize.values().forEach { s ->
                    TextButton(onClick = {
                        val ok = vm.pin(ctx, d, s)
                        if (!ok) Toast.makeText(
                            ctx, "Your launcher can't pin widgets from apps. Long-press the home screen → Widgets → Widget Studio.", Toast.LENGTH_LONG
                        ).show()
                        onDone()
                    }, modifier = Modifier.fillMaxWidth()) { Text(s.label) }
                }
            }
        },
        confirmButton = {},
        dismissButton = { TextButton(onClick = onDone) { Text("Cancel") } }
    )
}

// ---------------- Templates ----------------

@Composable
private fun TemplatesScreen(vm: AppViewModel) {
    val favs by vm.favs.collectAsState()
    var filter by remember { mutableStateOf("All") }
    val filters = listOf("All", "Favorites") + Templates.categories
    val shown = Templates.all.filter {
        when (filter) { "All" -> true; "Favorites" -> it.id in favs; else -> it.category == filter }
    }
    Column(Modifier.fillMaxSize()) {
        Header("Templates", "Pick a starting point. Everything is editable afterwards.")
        LazyRow(contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(filters) { f -> FilterChip(selected = filter == f, onClick = { filter = f }, label = { Text(f) }) }
        }
        LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            if (shown.isEmpty()) item { Text("Nothing here yet. Tap the heart on a template to favorite it.", color = MaterialTheme.colorScheme.onSurfaceVariant) }
            items(shown, key = { it.id }) { t ->
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)) {
                    Column(Modifier.padding(12.dp)) {
                        DesignThumb(t.base, Modifier.fillMaxWidth())
                        Row(Modifier.fillMaxWidth().padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(t.name, style = MaterialTheme.typography.titleMedium)
                                Text("${t.category} · ${t.description}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            IconButton(onClick = { vm.toggleFavorite(t.id) }) {
                                Icon(if (t.id in favs) Icons.Default.Favorite else Icons.Default.FavoriteBorder, "Favorite", tint = MaterialTheme.colorScheme.primary)
                            }
                            Button(onClick = { vm.startFromTemplate(t) }) { Text("Use") }
                        }
                    }
                }
            }
        }
    }
}

// ---------------- Theme editor / settings ----------------

@Composable
private fun SettingsScreen(vm: AppViewModel) {
    val theme by vm.theme.collectAsState()
    val ctx = LocalContext.current
    val accents = listOf(0xFF7C5CFF, 0xFF2563EB, 0xFF14B8A6, 0xFF22C55E, 0xFFFFC857, 0xFFFB923C, 0xFFFF6B6B, 0xFFEC4899).map { it.toInt() }
    val hsv = remember(theme.accent) { FloatArray(3).also { android.graphics.Color.colorToHSV(theme.accent, it) } }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        Header("Theme", "Make the app yours. Widgets have their own colors in the editor.")
        Column(Modifier.padding(horizontal = 20.dp)) {
            SectionTitle("Appearance")
            ChipRow(listOf("System", "Light", "Dark", "AMOLED black"), theme.mode) { vm.setTheme(it, theme.accent) }
            SectionTitle("Accent color")
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                accents.forEach { c ->
                    Box(
                        Modifier.size(34.dp).clip(CircleShape).background(Color(c))
                            .border(if (theme.accent == c) 3.dp else 1.dp, if (theme.accent == c) MaterialTheme.colorScheme.onBackground else MaterialTheme.colorScheme.outline, CircleShape)
                            .clickable { vm.setTheme(theme.mode, c) }
                    )
                }
            }
            LabeledSlider("Custom hue", hsv[0], 0f..360f, {
                vm.setTheme(theme.mode, android.graphics.Color.HSVToColor(floatArrayOf(it, 0.65f, 1f)))
            }) { "${it.toInt()}°" }

            SectionTitle("Home screen tips (Xiaomi HyperOS)")
            Text(
                "• Add widgets: long-press the home screen → Widgets → Widget Studio, or use \"Add to home screen\" on a widget card.\n" +
                    "• \"Add to home screen\" needs the permission \"Home screen shortcuts\" for Widget Studio in the system app settings.\n" +
                    "• For a clock that updates every minute, set Battery saver to \"No restrictions\" and enable Autostart for Widget Studio.\n" +
                    "• Weather needs internet; without it the last downloaded forecast is shown.",
                style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(12.dp))
            OutlinedButton(onClick = {
                ctx.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${ctx.packageName}")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            }) { Text("Open app settings") }
            Spacer(Modifier.height(24.dp))
            Text("Widget Studio 1.0.0 · no ads, no account, no tracking", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(32.dp))
        }
    }
}
