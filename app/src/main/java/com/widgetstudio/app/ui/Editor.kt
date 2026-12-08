package com.widgetstudio.app.ui

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.widgetstudio.app.AppViewModel
import com.widgetstudio.app.PinSize
import com.widgetstudio.app.data.DataCollector
import com.widgetstudio.app.data.WeatherRepo
import com.widgetstudio.app.model.BgType
import com.widgetstudio.app.model.ElType
import com.widgetstudio.app.model.Element
import com.widgetstudio.app.model.SizeClass
import com.widgetstudio.app.model.Templates
import com.widgetstudio.app.model.WidgetDesign
import com.widgetstudio.app.render.Glyphs
import com.widgetstudio.app.render.Renderer
import com.widgetstudio.app.widget.WidgetUpdater
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.max
import kotlin.math.min

private data class PSize(val label: String, val w: Float, val h: Float)

private val previewSizes = listOf(
    PSize("Small 2×2", 160f, 160f), PSize("Compact 2×1", 160f, 80f), PSize("Tall 1×2", 80f, 160f), PSize("Medium 4×2", 320f, 160f), PSize("Wide 4×1", 320f, 80f),
    PSize("Large 4×4", 320f, 320f), PSize("XL 4×5", 340f, 420f)
)

@Composable
fun EditorScreen(vm: AppViewModel) {
    val d = vm.editing ?: return
    var sizeIdx by rememberSaveable { mutableIntStateOf(3) }
    var tab by rememberSaveable { mutableIntStateOf(0) }
    var selId by rememberSaveable { mutableStateOf<String?>(null) }
    var previewKey by remember { mutableIntStateOf(0) }
    var pinOpen by remember { mutableStateOf(false) }
    val ps = previewSizes[sizeIdx]
    val cls = SizeClass.forDp(ps.w, ps.h)
    BackHandler { vm.saveAndClose() }

    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).statusBarsPadding().navigationBarsPadding().imePadding()) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = { vm.saveAndClose() }) { Icon(Icons.Default.ArrowBack, "Save and close") }
            OutlinedTextField(
                value = d.name, onValueChange = { vm.update(d.copy(name = it)) }, singleLine = true,
                modifier = Modifier.weight(1f), label = { Text("Name") }
            )
            TextButton(onClick = { vm.discard() }) { Text("Discard") }
            Button(onClick = { vm.saveAndClose() }) { Text("Save") }
        }

        PreviewPane(d, ps, cls, selId, previewKey, { selId = it }) { vm.update(it) }

        ChipRow(previewSizes.map { it.label }, sizeIdx) { sizeIdx = it }
        Spacer(Modifier.height(4.dp))
        ChipRow(listOf("Elements", "Background", "Style", "Data"), tab) { tab = it }

        Crossfade(targetState = tab, modifier = Modifier.weight(1f), label = "editorTab") { t ->
            Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp)) {
                when (t) {
                    0 -> ElementsTab(d, cls, selId, { selId = it }, { vm.update(it) })
                    1 -> BackgroundTab(d) { vm.update(it) }
                    2 -> StyleTab(d, { vm.update(it) }, { pinOpen = true })
                    else -> DataTab(d, { vm.update(it) }) { previewKey++ }
                }
                Spacer(Modifier.height(24.dp))
            }
        }
    }
    if (pinOpen) PinDialog(vm, d) { pinOpen = false }
}

// ---------------- live preview (tap to select, drag to move) ----------------

private fun hit(d: WidgetDesign, cls: SizeClass, ps: PSize, fx: Float, fy: Float): Element? {
    val pad = d.paddingDp
    val lx = (fx * ps.w - pad) / (ps.w - 2 * pad)
    val ly = (fy * ps.h - pad) / (ps.h - 2 * pad)
    return d.layout(cls).lastOrNull { it.visible && lx >= it.x && lx <= it.x + it.w && ly >= it.y && ly <= it.y + it.h }
}

@Composable
private fun PreviewPane(
    d: WidgetDesign, ps: PSize, cls: SizeClass, selId: String?, previewKey: Int,
    onSelect: (String?) -> Unit, onChange: (WidgetDesign) -> Unit
) {
    val ctx = LocalContext.current
    val dState by rememberUpdatedState(d)
    val selState by rememberUpdatedState(selId)
    val data = remember(d.place, d.lat, d.lon, previewKey, d.usesWeather, d.uses(ElType.EVENTS)) { DataCollector.collect(ctx, d, preview = true) }
    val bmp = remember(d, ps, selId, data) { Renderer.render(ctx, d, ps.w, ps.h, data, selId).asImageBitmap() }

    BoxWithConstraints(
        Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp).heightIn(max = 300.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(Brush.linearGradient(listOf(Color(0xFF3B82F6), Color(0xFFEC4899), Color(0xFFF59E0B)))),
        contentAlignment = Alignment.Center
    ) {
        val scale = min(1f, min((maxWidth.value - 24f) / ps.w, (maxHeight.value - 24f) / ps.h))
        Image(
            bitmap = bmp, contentDescription = "Live preview", contentScale = ContentScale.FillBounds,
            modifier = Modifier.padding(12.dp).size((ps.w * scale).dp, (ps.h * scale).dp)
                .pointerInput(ps, cls) {
                    detectTapGestures { off ->
                        onSelect(hit(dState, cls, ps, off.x / this.size.width, off.y / this.size.height)?.id)
                    }
                }
                .pointerInput(ps, cls) {
                    detectDragGestures(
                        onDragStart = { off ->
                            hit(dState, cls, ps, off.x / this.size.width, off.y / this.size.height)?.let { onSelect(it.id) }
                        },
                        onDrag = { change, drag ->
                            change.consume()
                            val id = selState
                            if (id != null) {
                                val cur = dState
                                val dx = drag.x / this.size.width * ps.w / (ps.w - 2 * cur.paddingDp)
                                val dy = drag.y / this.size.height * ps.h / (ps.h - 2 * cur.paddingDp)
                                onChange(cur.withLayout(cls, cur.layout(cls).map {
                                    if (it.id == id) it.copy(
                                        x = (it.x + dx).coerceIn(0f, max(0f, 1f - it.w)),
                                        y = (it.y + dy).coerceIn(0f, max(0f, 1f - it.h))
                                    ) else it
                                }))
                            }
                        }
                    )
                }
        )
    }
}

// ---------------- Elements tab ----------------

@Composable
private fun ElementsTab(d: WidgetDesign, cls: SizeClass, selId: String?, onSelect: (String?) -> Unit, onChange: (WidgetDesign) -> Unit) {
    val list = d.layout(cls)
    var addMenu by remember { mutableStateOf(false) }
    fun setList(l: List<Element>) = onChange(d.withLayout(cls, l))
    fun upd(n: Element) = setList(list.map { if (it.id == n.id) n else it })

    Text("Editing the ${cls.label} layout. Tap or drag elements in the preview, or pick one below.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    Spacer(Modifier.height(8.dp))
    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        list.forEach { e ->
            FilterChip(selected = e.id == selId, onClick = { onSelect(e.id) }, label = { Text(if (e.visible) e.type.label else e.type.label + " (hidden)") })
        }
        androidx.compose.foundation.layout.Box {
            AssistChip(onClick = { addMenu = true }, label = { Text("+ Add element") })
            DropdownMenu(expanded = addMenu, onDismissRequest = { addMenu = false }) {
                ElType.values().forEach { t ->
                    DropdownMenuItem(text = { Text(t.label) }, onClick = {
                        addMenu = false
                        val n = Templates.defaultElement(t)
                        setList(list + n); onSelect(n.id)
                    })
                }
            }
        }
    }

    val e = list.firstOrNull { it.id == selId }
    if (e == null) {
        Spacer(Modifier.height(16.dp))
        Text("Select an element to edit it.", color = MaterialTheme.colorScheme.onSurfaceVariant)
    } else key(e.id) {
        Card(Modifier.padding(top = 12.dp).fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)) {
            Column(Modifier.padding(14.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(e.type.label, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                    Text("Visible  ")
                    Switch(checked = e.visible, onCheckedChange = { upd(e.copy(visible = it)) })
                    IconButton(onClick = { setList(list.filter { it.id != e.id }); onSelect(null) }) { Icon(Icons.Default.Delete, "Delete element") }
                }
                LabeledSlider("Position X", e.x, 0f..1f, { upd(e.copy(x = min(it, max(0f, 1f - e.w)))) })
                LabeledSlider("Position Y", e.y, 0f..1f, { upd(e.copy(y = min(it, max(0f, 1f - e.h)))) })
                LabeledSlider("Width", e.w, 0.05f..1f, { upd(e.copy(w = it, x = min(e.x, max(0f, 1f - it)))) })
                LabeledSlider("Height", e.h, 0.05f..1f, { upd(e.copy(h = it, y = min(e.y, max(0f, 1f - it)))) })

                if (e.type.usesText) {
                    LabeledSlider("Max text size", e.textSp, 6f..200f, { upd(e.copy(textSp = it)) }) { "${it.toInt()} sp" }
                    Text("Text always shrinks to fit the widget, so it stays readable when resized.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.height(6.dp))
                    ChipRow(listOf("Left", "Center", "Right"), e.align) { upd(e.copy(align = it)) }
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 6.dp)) {
                        FontPicker(e.font) { upd(e.copy(font = it)) }
                        Spacer(Modifier.width(12.dp))
                        Text("Bold  "); Switch(checked = e.bold, onCheckedChange = { upd(e.copy(bold = it)) })
                    }
                }
                ColorField(if (e.type == ElType.BATTERY_BAR || e.type == ElType.BATTERY_RING) "Track color" else "Color", e.color, { upd(e.copy(color = it)) })
                if (e.type.usesAccent) ColorField(if (e.type == ElType.BATTERY_BAR || e.type == ElType.BATTERY_RING) "Fill color" else "Accent color", e.accent, { upd(e.copy(accent = it)) })

                when (e.type) {
                    ElType.TIME, ElType.HOURS, ElType.EVENTS -> {
                        SectionTitle("Clock format")
                        ChipRow(listOf("Auto", "24 hour", "12 hour"), e.flag) { upd(e.copy(flag = it)) }
                        if (e.type == ElType.TIME) Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 6.dp)) {
                            Text("Show seconds (widgets refresh about once a minute, so seconds are a snapshot)", Modifier.weight(1f), style = MaterialTheme.typography.bodySmall)
                            Switch(checked = e.flag2, onCheckedChange = { upd(e.copy(flag2 = it)) })
                        }
                    }
                    ElType.DATE -> {
                        SectionTitle("Date format")
                        OutlinedTextField(e.text, { upd(e.copy(text = it)) }, singleLine = true, label = { Text("Pattern, e.g. EEEE, d MMMM") }, modifier = Modifier.fillMaxWidth())
                        Spacer(Modifier.height(6.dp))
                        val presets = listOf("EEEE, d MMMM", "EEE d MMM", "d", "EEEE", "MMMM yyyy", "dd/MM/yyyy")
                        ChipRow(presets, presets.indexOf(e.text)) { upd(e.copy(text = presets[it])) }
                    }
                    ElType.TEXT -> OutlinedTextField(e.text, { upd(e.copy(text = it)) }, label = { Text("Text") }, modifier = Modifier.fillMaxWidth().padding(top = 8.dp))
                    ElType.NOTE -> OutlinedTextField(d.note, { onChange(d.copy(note = it)) }, label = { Text("Note text (shared by all sizes)") }, minLines = 3, modifier = Modifier.fillMaxWidth().padding(top = 8.dp))
                    ElType.ICON -> {
                        SectionTitle("Icon")
                        ChipRow(Glyphs.iconNames, Glyphs.iconNames.indexOf(e.text.ifBlank { "star" })) { upd(e.copy(text = Glyphs.iconNames[it])) }
                    }
                    ElType.IMAGE -> {
                        val pick = rememberImagePicker { upd(e.copy(image = it)) }
                        OutlinedButton(onClick = pick, modifier = Modifier.padding(top = 8.dp)) { Text(if (e.image == null) "Choose image from gallery" else "Change image") }
                        LabeledSlider("Corner radius", e.flag.toFloat(), 0f..80f, { upd(e.copy(flag = it.toInt())) }) { "${it.toInt()} dp" }
                    }
                    ElType.SHAPE -> LabeledSlider("Corner radius", e.flag.toFloat(), 0f..80f, { upd(e.copy(flag = it.toInt())) }) { "${it.toInt()} dp" }
                    else -> {}
                }
            }
        }
    }
    Spacer(Modifier.height(12.dp))
    TextButton(onClick = { onChange(Templates.resetLayout(d, cls)); onSelect(null) }) { Text("Reset this size's layout to the template") }
}

// ---------------- Background tab ----------------

@Composable
private fun BackgroundTab(d: WidgetDesign, onChange: (WidgetDesign) -> Unit) {
    ChipRow(listOf("Solid", "Gradient", "Image"), d.bgType.ordinal) { onChange(d.copy(bgType = BgType.values()[it])) }
    ColorField(if (d.bgType == BgType.SOLID) "Color" else "Color 1", d.color1, { onChange(d.copy(color1 = it)) })
    if (d.bgType != BgType.SOLID) {
        ColorField("Color 2", d.color2, { onChange(d.copy(color2 = it)) })
        LabeledSlider("Gradient angle", d.gradAngle, 0f..360f, { onChange(d.copy(gradAngle = it)) }) { "${it.toInt()}°" }
    }
    if (d.bgType == BgType.IMAGE) {
        SectionTitle("Image")
        val pick = rememberImagePicker { onChange(d.copy(bgImage = it)) }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = pick) { Text(if (d.bgImage == null) "Choose from gallery" else "Change image") }
            if (d.bgImage != null) OutlinedButton(onClick = { onChange(d.copy(bgImage = null)) }) { Text("Remove") }
        }
        if (d.bgImage == null) Text("No image yet — the gradient colors are used until you pick one.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        LabeledSlider("Zoom", d.imgZoom, 1f..3f, { onChange(d.copy(imgZoom = it)) }) { "${String.format("%.1f", it)}×" }
        LabeledSlider("Position left / right", d.imgX, -1f..1f, { onChange(d.copy(imgX = it)) })
        LabeledSlider("Position up / down", d.imgY, -1f..1f, { onChange(d.copy(imgY = it)) })
        LabeledSlider("Brightness", d.imgBrightness, 0.2f..1.8f, { onChange(d.copy(imgBrightness = it)) })
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Gradient over image", Modifier.weight(1f)); Switch(checked = d.gradOverImage, onCheckedChange = { onChange(d.copy(gradOverImage = it)) })
        }
    }
    SectionTitle("Overlay")
    ColorField("Overlay color", d.overlayColor, { onChange(d.copy(overlayColor = it or (0xFF shl 24))) }, withAlpha = false)
    LabeledSlider("Overlay strength", d.overlayAlpha, 0f..0.9f, { onChange(d.copy(overlayAlpha = it)) })
    SectionTitle("Transparency")
    LabeledSlider("Background opacity", d.opacity, 0f..1f, { onChange(d.copy(opacity = it)) }) { "${(it * 100).toInt()}%" }
}

// ---------------- Style tab ----------------

@Composable
private fun StyleTab(d: WidgetDesign, onChange: (WidgetDesign) -> Unit, onPin: () -> Unit) {
    LabeledSlider("Corner radius", d.cornerDp, 0f..60f, { onChange(d.copy(cornerDp = it)) }) { "${it.toInt()} dp" }
    LabeledSlider("Inner spacing", d.paddingDp, 0f..32f, { onChange(d.copy(paddingDp = it)) }) { "${it.toInt()} dp" }
    LabeledSlider("Border width", d.borderDp, 0f..8f, { onChange(d.copy(borderDp = it)) }) { "${String.format("%.1f", it)} dp" }
    if (d.borderDp > 0f) ColorField("Border color", d.borderColor, { onChange(d.copy(borderColor = it)) })
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 8.dp)) {
        Text("Text shadow", Modifier.weight(1f)); Switch(checked = d.textShadow, onCheckedChange = { onChange(d.copy(textShadow = it)) })
    }
    SectionTitle("Home screen")
    Text("Save first, then pin. You can also add Widget Studio widgets from the launcher's widget picker.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    Button(onClick = onPin, modifier = Modifier.padding(top = 8.dp)) { Text("Add to home screen…") }
}

// ---------------- Data tab ----------------

@Composable
private fun DataTab(d: WidgetDesign, onChange: (WidgetDesign) -> Unit, bump: () -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var q by remember { mutableStateOf("") }
    var results by remember { mutableStateOf<List<WeatherRepo.Place>>(emptyList()) }
    var status by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var granted by remember { mutableStateOf(ctx.checkSelfPermission(Manifest.permission.READ_CALENDAR) == PackageManager.PERMISSION_GRANTED) }
    val permLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok ->
        granted = ok; bump()
        if (ok) scope.launch(Dispatchers.IO) { WidgetUpdater.updateBlocking(ctx) }
    }

    SectionTitle("Weather location")
    Text(if (d.hasLocation) "Current: ${d.place}" else "No location chosen yet.", color = MaterialTheme.colorScheme.onSurfaceVariant)
    OutlinedTextField(q, { q = it }, singleLine = true, label = { Text("Search a city") }, modifier = Modifier.fillMaxWidth().padding(top = 8.dp))
    Button(enabled = !busy && q.isNotBlank(), modifier = Modifier.padding(top = 8.dp), onClick = {
        scope.launch {
            busy = true; status = ""
            results = try { withContext(Dispatchers.IO) { WeatherRepo.search(q) } } catch (e: Exception) { status = "No internet connection — could not search."; emptyList() }
            if (results.isEmpty() && status.isEmpty()) status = "No matches."
            busy = false
        }
    }) { Text(if (busy) "Searching…" else "Search") }
    if (status.isNotEmpty()) Text(status, color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(top = 6.dp))
    results.forEach { p ->
        Card(
            Modifier.fillMaxWidth().padding(top = 8.dp).clickable {
                val nd = d.copy(place = p.label, lat = p.lat, lon = p.lon)
                onChange(nd); results = emptyList(); status = "Loading weather…"
                scope.launch {
                    val ok = withContext(Dispatchers.IO) { WeatherRepo.refresh(ctx, nd, force = true) }
                    status = if (ok) "Weather loaded." else "Saved. Weather will load when you are online."
                    bump()
                }
            },
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
        ) {
            Column(Modifier.padding(12.dp)) { Text(p.name, style = MaterialTheme.typography.titleSmall); Text(p.sub, style = MaterialTheme.typography.bodySmall) }
        }
    }
    SectionTitle("Units")
    ChipRow(listOf("°C", "°F"), if (d.fahrenheit) 1 else 0) { onChange(d.copy(fahrenheit = it == 1)) }

    SectionTitle("Calendar events")
    if (granted) Text("Calendar access granted. \"Upcoming events\" shows your next events.", color = MaterialTheme.colorScheme.onSurfaceVariant)
    else {
        Text("Only needed for the \"Upcoming events\" element. Nothing leaves your phone.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Button(onClick = { permLauncher.launch(Manifest.permission.READ_CALENDAR) }, modifier = Modifier.padding(top = 8.dp)) { Text("Allow calendar access") }
    }
}
