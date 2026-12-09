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
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalButton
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
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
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
import com.widgetstudio.app.SizeOption
import com.widgetstudio.app.data.DataCollector
import com.widgetstudio.app.data.Images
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

private enum class DragMode { NONE, MOVE, RESIZE, BG }

@Composable
fun EditorScreen(vm: AppViewModel) {
    val d = vm.editing ?: return
    val ctx = LocalContext.current
    var tab by rememberSaveable { mutableIntStateOf(0) }
    var selId by rememberSaveable { mutableStateOf<String?>(null) }
    var previewKey by remember { mutableIntStateOf(0) }
    var addOpen by remember { mutableStateOf(false) }
    val size = vm.editorSize
    val dims = size.dims(ctx)
    val cls = SizeClass.forDp(dims.first, dims.second)
    BackHandler { vm.saveAndClose() }

    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).statusBarsPadding().navigationBarsPadding().imePadding()) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = { vm.saveAndClose() }) { Icon(Icons.Default.ArrowBack, "Save and close") }
            OutlinedTextField(
                value = d.name, onValueChange = { vm.update(d.copy(name = it)) }, singleLine = true,
                modifier = Modifier.weight(1f), label = { Text("Name") }
            )
            Spacer(Modifier.width(8.dp))
            Button(onClick = { vm.saveAndClose() }) { Text("Save") }
        }

        PreviewPane(d, dims.first, dims.second, cls, selId, previewKey, { selId = it }) { vm.update(it) }
        Text(
            "${dims.first.toInt()}×${dims.second.toInt()} dp · ${cls.label} layout · drag items to move, drag the blue dot to resize" +
                (if (d.bgType == BgType.IMAGE && d.bgImage != null) ", drag empty space to move the photo" else ""),
            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 2.dp)
        )

        ChipRow(SizeOption.values().map { it.label }, size.ordinal) { vm.editorSize = SizeOption.values()[it] }
        Spacer(Modifier.height(4.dp))
        ChipRow(listOf("Elements", "Background", "Style", "Data"), tab) { tab = it }

        Crossfade(targetState = tab, modifier = Modifier.weight(1f), label = "editorTab") { t ->
            Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp)) {
                when (t) {
                    0 -> ElementsTab(d, cls, selId, { selId = it }, { vm.update(it) })
                    1 -> BackgroundTab(d) { vm.update(it) }
                    2 -> StyleTab(d, { vm.update(it) }, { addOpen = true }, { vm.discard() })
                    else -> DataTab(d, { vm.update(it) }) { previewKey++ }
                }
                Spacer(Modifier.height(24.dp))
            }
        }
    }
    if (addOpen) AddToHomeDialog(vm, d) { addOpen = false }
}

// ---------------- live preview: tap to select, drag to move, corner dot to resize, empty space moves the photo ----------------

private fun hit(d: WidgetDesign, cls: SizeClass, w: Float, h: Float, fx: Float, fy: Float): Element? {
    val pad = d.paddingDp
    val lx = (fx * w - pad) / (w - 2 * pad)
    val ly = (fy * h - pad) / (h - 2 * pad)
    return d.layout(cls).lastOrNull { it.visible && lx >= it.x && lx <= it.x + it.w && ly >= it.y && ly <= it.y + it.h }
}

private fun nearHandle(d: WidgetDesign, e: Element, w: Float, h: Float, fx: Float, fy: Float): Boolean {
    val pad = d.paddingDp
    val hx = pad + (e.x + e.w) * (w - 2 * pad)
    val hy = pad + (e.y + e.h) * (h - 2 * pad)
    val dx = fx * w - hx
    val dy = fy * h - hy
    return dx * dx + dy * dy <= 30f * 30f
}

@Composable
private fun PreviewPane(
    d: WidgetDesign, w: Float, h: Float, cls: SizeClass, selId: String?, previewKey: Int,
    onSelect: (String?) -> Unit, onChange: (WidgetDesign) -> Unit
) {
    val ctx = LocalContext.current
    val dState by rememberUpdatedState(d)
    val selState by rememberUpdatedState(selId)
    val data = remember(d.place, d.lat, d.lon, previewKey, d.usesWeather, d.uses(ElType.EVENTS)) { DataCollector.collect(ctx, d, preview = true) }
    val bmp = remember(d, w, h, selId, data) { Renderer.render(ctx, d, w, h, data, selId).asImageBitmap() }

    BoxWithConstraints(
        Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp).heightIn(max = 300.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(Brush.linearGradient(listOf(Color(0xFF3B82F6), Color(0xFFEC4899), Color(0xFFF59E0B)))),
        contentAlignment = Alignment.Center
    ) {
        val scale = min(1f, min((maxWidth.value - 24f) / w, (maxHeight.value - 24f) / h))
        Image(
            bitmap = bmp, contentDescription = "Live preview", contentScale = ContentScale.FillBounds,
            modifier = Modifier.padding(12.dp).size((w * scale).dp, (h * scale).dp)
                .pointerInput(w, h, cls) {
                    detectTapGestures { off ->
                        onSelect(hit(dState, cls, w, h, off.x / this.size.width, off.y / this.size.height)?.id)
                    }
                }
                .pointerInput(w, h, cls) {
                    var mode = DragMode.NONE
                    var activeId: String? = null
                    detectDragGestures(
                        onDragStart = { off ->
                            val cur = dState
                            val fx = off.x / this.size.width
                            val fy = off.y / this.size.height
                            val sel = cur.layout(cls).firstOrNull { it.id == selState }
                            if (sel != null && nearHandle(cur, sel, w, h, fx, fy)) {
                                mode = DragMode.RESIZE; activeId = sel.id
                            } else {
                                val hitEl = hit(cur, cls, w, h, fx, fy)
                                if (hitEl != null) {
                                    mode = DragMode.MOVE; activeId = hitEl.id; onSelect(hitEl.id)
                                } else if (cur.bgType == BgType.IMAGE && cur.bgImage != null) {
                                    mode = DragMode.BG; activeId = null
                                } else {
                                    mode = DragMode.NONE; activeId = null
                                }
                            }
                        },
                        onDragEnd = { mode = DragMode.NONE },
                        onDragCancel = { mode = DragMode.NONE },
                        onDrag = { change, drag ->
                            change.consume()
                            val cur = dState
                            val dxDp = drag.x / this.size.width * w
                            val dyDp = drag.y / this.size.height * h
                            val cw = w - 2 * cur.paddingDp
                            val ch = h - 2 * cur.paddingDp
                            val id = activeId
                            when (mode) {
                                DragMode.MOVE -> if (id != null) {
                                    onChange(cur.withLayout(cls, cur.layout(cls).map {
                                        if (it.id == id) it.copy(
                                            x = (it.x + dxDp / cw).coerceIn(0f, max(0f, 1f - it.w)),
                                            y = (it.y + dyDp / ch).coerceIn(0f, max(0f, 1f - it.h))
                                        ) else it
                                    }))
                                }
                                DragMode.RESIZE -> if (id != null) {
                                    onChange(cur.withLayout(cls, cur.layout(cls).map {
                                        if (it.id == id) it.copy(
                                            w = (it.w + dxDp / cw).coerceIn(0.05f, max(0.05f, 1f - it.x)),
                                            h = (it.h + dyDp / ch).coerceIn(0.05f, max(0.05f, 1f - it.y))
                                        ) else it
                                    }))
                                }
                                DragMode.BG -> {
                                    val bm = Images.load(ctx, cur.bgImage)
                                    if (bm != null) {
                                        val s = max(w / bm.width, h / bm.height) * max(1f, cur.imgZoom)
                                        val slackX = (bm.width * s - w) / 2f
                                        val slackY = (bm.height * s - h) / 2f
                                        var nx = cur.imgX
                                        var ny = cur.imgY
                                        if (slackX > 1f) nx = (cur.imgX + dxDp / slackX).coerceIn(-1f, 1f)
                                        if (slackY > 1f) ny = (cur.imgY + dyDp / slackY).coerceIn(-1f, 1f)
                                        onChange(cur.copy(imgX = nx, imgY = ny))
                                    }
                                }
                                DragMode.NONE -> {}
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
    var moreMenu by remember { mutableStateOf(false) }
    fun setList(l: List<Element>) = onChange(d.withLayout(cls, l))
    fun upd(n: Element) = setList(list.map { if (it.id == n.id) n else it })
    fun add(t: ElType) {
        val n = Templates.defaultElement(t)
        setList(list + n); onSelect(n.id)
    }
    val pickPhoto = rememberImagePicker { file ->
        val n = Templates.defaultElement(ElType.IMAGE).copy(image = file)
        setList(list + n); onSelect(n.id)
    }

    Text("Add something", style = MaterialTheme.typography.titleMedium)
    Spacer(Modifier.height(8.dp))
    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        FilledTonalButton(onClick = { add(ElType.TEXT) }) { Text("+ Text") }
        FilledTonalButton(onClick = pickPhoto) { Text("+ Photo") }
        FilledTonalButton(onClick = { add(ElType.SHAPE) }) { Text("+ Shape") }
        FilledTonalButton(onClick = { add(ElType.ICON) }) { Text("+ Icon") }
        Box {
            FilledTonalButton(onClick = { moreMenu = true }) { Text("+ Clock, date, weather…") }
            DropdownMenu(expanded = moreMenu, onDismissRequest = { moreMenu = false }) {
                ElType.values().filter { it != ElType.TEXT && it != ElType.IMAGE && it != ElType.SHAPE && it != ElType.ICON }.forEach { t ->
                    DropdownMenuItem(text = { Text(t.label) }, onClick = { moreMenu = false; add(t) })
                }
            }
        }
    }

    Spacer(Modifier.height(16.dp))
    Text("On this layout (${cls.label})", style = MaterialTheme.typography.titleMedium)
    Spacer(Modifier.height(8.dp))
    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        list.forEach { e ->
            FilterChip(selected = e.id == selId, onClick = { onSelect(e.id) }, label = { Text(if (e.visible) e.type.label else e.type.label + " (hidden)") })
        }
    }

    val e = list.firstOrNull { it.id == selId }
    if (e == null) {
        Spacer(Modifier.height(12.dp))
        Text("Tap an item in the preview or the list above to edit it.", color = MaterialTheme.colorScheme.onSurfaceVariant)
    } else key(e.id) {
        var fine by remember { mutableStateOf(false) }
        Card(Modifier.padding(top = 12.dp).fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)) {
            Column(Modifier.padding(14.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(e.type.label, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                    Text("Visible  ")
                    Switch(checked = e.visible, onCheckedChange = { upd(e.copy(visible = it)) })
                    IconButton(onClick = { setList(list.filter { it.id != e.id }); onSelect(null) }) { Icon(Icons.Default.Delete, "Delete element") }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    TextButton(onClick = {
                        val copy = e.copy(id = java.util.UUID.randomUUID().toString().take(8), x = min(e.x + 0.04f, max(0f, 1f - e.w)), y = min(e.y + 0.04f, max(0f, 1f - e.h)))
                        setList(list + copy); onSelect(copy.id)
                    }) { Text("Duplicate") }
                    TextButton(onClick = { setList(list.filter { it.id != e.id } + e) }) { Text("Bring to front") }
                    TextButton(onClick = { fine = !fine }) { Text(if (fine) "Hide fine-tune" else "Fine-tune size and position") }
                }
                if (fine) {
                    LabeledSlider("Position X", e.x, 0f..1f, { upd(e.copy(x = min(it, max(0f, 1f - e.w)))) })
                    LabeledSlider("Position Y", e.y, 0f..1f, { upd(e.copy(y = min(it, max(0f, 1f - e.h)))) })
                    LabeledSlider("Width", e.w, 0.05f..1f, { upd(e.copy(w = it, x = min(e.x, max(0f, 1f - it)))) })
                    LabeledSlider("Height", e.h, 0.05f..1f, { upd(e.copy(h = it, y = min(e.y, max(0f, 1f - it)))) })
                }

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
                if (e.type != ElType.IMAGE) {
                    val barLike = e.type == ElType.BATTERY_BAR || e.type == ElType.BATTERY_RING
                    ColorField(if (barLike) "Track color" else "Color", e.color, { upd(e.copy(color = it)) })
                    if (e.type.usesAccent) ColorField(if (barLike) "Fill color" else "Accent color", e.accent, { upd(e.copy(accent = it)) })
                }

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
                        val replace = rememberImagePicker { upd(e.copy(image = it)) }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 4.dp)) {
                            OutlinedButton(onClick = replace) { Text(if (e.image == null) "Choose photo" else "Replace photo") }
                            if (e.image != null) OutlinedButton(onClick = {
                                onChange(
                                    d.copy(bgType = BgType.IMAGE, bgImage = e.image, imgZoom = 1f, imgX = 0f, imgY = 0f)
                                        .withLayout(cls, list.filter { it.id != e.id })
                                )
                                onSelect(null)
                            }) { Text("Use as background") }
                        }
                        LabeledSlider("Zoom", e.imgZoom, 1f..3f, { upd(e.copy(imgZoom = it)) }) { "${String.format("%.1f", it)}×" }
                        LabeledSlider("Move left / right", e.imgX, -1f..1f, { upd(e.copy(imgX = it)) })
                        LabeledSlider("Move up / down", e.imgY, -1f..1f, { upd(e.copy(imgY = it)) })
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
    ChipRow(listOf("Solid color", "Gradient", "Photo"), d.bgType.ordinal) { onChange(d.copy(bgType = BgType.values()[it])) }
    if (d.bgType == BgType.IMAGE) {
        SectionTitle("Photo")
        val pick = rememberImagePicker { onChange(d.copy(bgImage = it, imgZoom = 1f, imgX = 0f, imgY = 0f)) }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = pick) { Text(if (d.bgImage == null) "Choose from gallery" else "Change photo") }
            if (d.bgImage != null) OutlinedButton(onClick = { onChange(d.copy(bgImage = null)) }) { Text("Remove") }
        }
        Text(
            if (d.bgImage == null) "No photo yet — the colors below are used until you pick one."
            else "The photo always fills the whole widget without stretching. Drag on empty space in the preview to choose which part shows.",
            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 6.dp)
        )
        if (d.bgImage != null) {
            LabeledSlider("Zoom", d.imgZoom, 1f..3f, { onChange(d.copy(imgZoom = it)) }) { "${String.format("%.1f", it)}×" }
            LabeledSlider("Position left / right", d.imgX, -1f..1f, { onChange(d.copy(imgX = it)) })
            LabeledSlider("Position up / down", d.imgY, -1f..1f, { onChange(d.copy(imgY = it)) })
            LabeledSlider("Brightness", d.imgBrightness, 0.2f..1.8f, { onChange(d.copy(imgBrightness = it)) })
            TextButton(onClick = { onChange(d.copy(imgZoom = 1f, imgX = 0f, imgY = 0f, imgBrightness = 1f)) }) { Text("Reset photo position") }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Color fade over photo", Modifier.weight(1f)); Switch(checked = d.gradOverImage, onCheckedChange = { onChange(d.copy(gradOverImage = it)) })
            }
        }
    }
    SectionTitle(if (d.bgType == BgType.IMAGE) "Fallback / fade colors" else "Colors")
    ColorField(if (d.bgType == BgType.SOLID) "Color" else "Color 1", d.color1, { onChange(d.copy(color1 = it)) })
    if (d.bgType != BgType.SOLID) {
        ColorField("Color 2", d.color2, { onChange(d.copy(color2 = it)) })
        LabeledSlider("Gradient angle", d.gradAngle, 0f..360f, { onChange(d.copy(gradAngle = it)) }) { "${it.toInt()}°" }
    }
    SectionTitle("Darken / tint")
    ColorField("Overlay color", d.overlayColor, { onChange(d.copy(overlayColor = it or (0xFF shl 24))) }, withAlpha = false)
    LabeledSlider("Overlay strength", d.overlayAlpha, 0f..0.9f, { onChange(d.copy(overlayAlpha = it)) })
    SectionTitle("Transparency")
    LabeledSlider("Background opacity", d.opacity, 0f..1f, { onChange(d.copy(opacity = it)) }) { "${(it * 100).toInt()}%" }
}

// ---------------- Style tab ----------------

@Composable
private fun StyleTab(d: WidgetDesign, onChange: (WidgetDesign) -> Unit, onAdd: () -> Unit, onDiscard: () -> Unit) {
    LabeledSlider("Corner radius", d.cornerDp, 0f..60f, { onChange(d.copy(cornerDp = it)) }) { "${it.toInt()} dp" }
    LabeledSlider("Margins (inner spacing)", d.paddingDp, 0f..32f, { onChange(d.copy(paddingDp = it)) }) { "${it.toInt()} dp" }
    LabeledSlider("Border width", d.borderDp, 0f..8f, { onChange(d.copy(borderDp = it)) }) { "${String.format("%.1f", it)} dp" }
    if (d.borderDp > 0f) ColorField("Border color", d.borderColor, { onChange(d.copy(borderColor = it)) })
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 8.dp)) {
        Text("Text shadow", Modifier.weight(1f)); Switch(checked = d.textShadow, onCheckedChange = { onChange(d.copy(textShadow = it)) })
    }
    SectionTitle("Home screen")
    Text(
        "Saves this design and opens Android's widget placement. Widgets already on your home screen update when you press Save.",
        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant
    )
    Button(onClick = onAdd, modifier = Modifier.padding(top = 8.dp)) { Text("Add to home screen…") }
    TextButton(onClick = onDiscard, modifier = Modifier.padding(top = 8.dp)) { Text("Discard changes and close") }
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
