package com.widgetstudio.app.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.widgetstudio.app.AppViewModel
import com.widgetstudio.app.Fallback
import com.widgetstudio.app.SizeOption
import com.widgetstudio.app.data.DataCollector
import com.widgetstudio.app.model.BgType
import com.widgetstudio.app.model.WidgetDesign
import com.widgetstudio.app.render.Renderer
import kotlin.math.max
import kotlin.math.min

/** Shows the widget at its (estimated) real size on a wallpaper-like backdrop. */
@Composable
fun DevicePreview(d: WidgetDesign, size: SizeOption, modifier: Modifier = Modifier) {
    val ctx = LocalContext.current
    val dims = size.dims(ctx)
    val w = dims.first
    val h = dims.second
    val bmp = remember(d, size) {
        Renderer.render(ctx, d, w, h, DataCollector.collect(ctx, d, preview = true), maxPixels = 700_000).asImageBitmap()
    }
    BoxWithConstraints(
        modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp))
            .background(Brush.linearGradient(listOf(Color(0xFF3B82F6), Color(0xFFEC4899), Color(0xFFF59E0B))))
            .padding(20.dp),
        contentAlignment = Alignment.Center
    ) {
        val scale = min(1f, min(maxWidth.value / w, 320f / h))
        Image(
            bitmap = bmp, contentDescription = "Widget preview", contentScale = ContentScale.FillBounds,
            modifier = Modifier.size((w * scale).dp, (h * scale).dp)
        )
    }
}

private fun caption(ctx: android.content.Context, size: SizeOption): String {
    val d = size.dims(ctx)
    return "About ${d.first.toInt()}×${d.second.toInt()} dp on this phone. Other launchers differ a little; the widget adapts to whatever size it gets."
}

@Composable
fun NewWidgetScreen(vm: AppViewModel) {
    val d = vm.creating ?: return
    val ctx = LocalContext.current
    var size by remember { mutableStateOf(SizeOption.M4X2) }
    BackHandler { vm.cancelNew() }

    Column(
        Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).statusBarsPadding().navigationBarsPadding()
            .verticalScroll(rememberScrollState()).padding(20.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = { vm.cancelNew() }) { Icon(Icons.Default.ArrowBack, "Back") }
            Text("New widget", style = MaterialTheme.typography.headlineMedium)
        }
        Spacer(Modifier.height(12.dp))
        Text("1. Choose a size", style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(8.dp))
        ChipRow(SizeOption.values().map { it.label }, size.ordinal) { size = SizeOption.values()[it] }
        Spacer(Modifier.height(16.dp))
        Text("2. Preview", style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(8.dp))
        DevicePreview(d, size)
        Text(caption(ctx, size), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 8.dp))
        Spacer(Modifier.height(20.dp))

        Text("3. Add a photo (optional)", style = MaterialTheme.typography.titleMedium)
        Text(
            "The photo fills the whole widget, edge to edge, without stretching. Set the corner radius to 0 so it reaches every corner.",
            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 4.dp, bottom = 8.dp)
        )
        val pick = rememberImagePicker { f ->
            vm.updateNew(
                d.copy(
                    bgType = BgType.IMAGE, bgImage = f, imgZoom = 1f, imgX = 0f, imgY = 0f,
                    overlayAlpha = max(d.overlayAlpha, 0.15f), textShadow = true
                )
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = pick) { Text(if (d.bgImage == null) "Add photo" else "Change photo") }
            if (d.bgImage != null) OutlinedButton(onClick = { vm.updateNew(d.copy(bgType = BgType.GRADIENT, bgImage = null)) }) { Text("Remove photo") }
        }
        if (d.bgImage != null) {
            LabeledSlider("Zoom", d.imgZoom, 1f..3f, { vm.updateNew(d.copy(imgZoom = it)) }) { "${String.format("%.1f", it)}×" }
            LabeledSlider("Move left / right", d.imgX, -1f..1f, { vm.updateNew(d.copy(imgX = it)) })
            LabeledSlider("Move up / down", d.imgY, -1f..1f, { vm.updateNew(d.copy(imgY = it)) })
            LabeledSlider("Darken photo", d.overlayAlpha, 0f..0.9f, { vm.updateNew(d.copy(overlayAlpha = it)) })
        }
        LabeledSlider("Corner radius", d.cornerDp, 0f..60f, { vm.updateNew(d.copy(cornerDp = it)) }) { "${it.toInt()} dp" }
        Spacer(Modifier.height(20.dp))
        Text("4. Save and place it", style = MaterialTheme.typography.titleMedium)
        Text(
            "Save opens Android's own widget placement. If your launcher doesn't support that, you'll get steps for adding it from the widget picker.",
            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 4.dp, bottom = 12.dp)
        )
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
            OutlinedButton(onClick = { vm.customizeNew(size) }, modifier = Modifier.weight(1f)) { Text("Customize") }
            Button(onClick = { vm.addToHome(d, size) { vm.cancelNew() } }, modifier = Modifier.weight(1f)) { Text("Save") }
        }
    }
}

@Composable
fun TemplateDetailScreen(vm: AppViewModel) {
    val t = vm.detail ?: return
    val ctx = LocalContext.current
    val favs by vm.favs.collectAsState()
    var size by remember { mutableStateOf(SizeOption.M4X2) }
    BackHandler { vm.closeTemplate() }

    Column(
        Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).statusBarsPadding().navigationBarsPadding()
            .verticalScroll(rememberScrollState()).padding(20.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = { vm.closeTemplate() }) { Icon(Icons.Default.ArrowBack, "Back") }
            Text(t.name, style = MaterialTheme.typography.headlineMedium, modifier = Modifier.weight(1f))
            IconButton(onClick = { vm.toggleFavorite(t.id) }) {
                Icon(if (t.id in favs) Icons.Default.Favorite else Icons.Default.FavoriteBorder, "Favorite", tint = MaterialTheme.colorScheme.primary)
            }
        }
        Text(
            (listOf(t.category) + t.tags).joinToString(" · ") + "  —  " + t.description,
            style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(start = 12.dp, bottom = 12.dp)
        )
        DevicePreview(t.base, size)
        Text(caption(ctx, size), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 8.dp, bottom = 12.dp))
        Text("Size", style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(8.dp))
        ChipRow(SizeOption.values().map { it.label }, size.ordinal) { size = SizeOption.values()[it] }
        Spacer(Modifier.height(20.dp))
        Button(onClick = { vm.addTemplateToHome(t, size) }, modifier = Modifier.fillMaxWidth()) { Text("Add to Home Screen") }
        OutlinedButton(onClick = { vm.customizeTemplate(t, size) }, modifier = Modifier.fillMaxWidth().padding(top = 8.dp)) { Text("Customize first") }
        Text(
            "Templates stay fully editable: after adding, open the widget in Easy Widget to change anything.",
            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 12.dp)
        )
    }
}

/** Pick a size for an existing design, then hand over to Android's widget placement. */
@Composable
fun AddToHomeDialog(vm: AppViewModel, d: WidgetDesign, onDone: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDone,
        title = { Text("Add to home screen") },
        text = {
            Column {
                Text("Pick a starting size. You can resize it on the home screen afterwards.", style = MaterialTheme.typography.bodyMedium)
                Spacer(Modifier.height(8.dp))
                SizeOption.values().forEach { s ->
                    TextButton(onClick = { vm.addToHome(d, s); onDone() }, modifier = Modifier.fillMaxWidth()) { Text("${s.label}  ·  ${s.pin.label}") }
                }
            }
        },
        confirmButton = {},
        dismissButton = { TextButton(onClick = onDone) { Text("Cancel") } }
    )
}

@Composable
fun FallbackDialog(info: Fallback, onDone: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDone,
        title = { Text("Add it from the widget picker") },
        text = {
            Text(
                "Your launcher didn't open the placement screen, so add it manually:\n\n" +
                    "1. Go to your home screen and long-press an empty spot.\n" +
                    "2. Tap Widgets and find Easy Widget.\n" +
                    "3. Choose \"${info.size.pin.label}\" and drag it onto the home screen.\n\n" +
                    "For the next 10 minutes that widget automatically shows \"${info.designName}\". Afterwards you'll be asked to choose a design."
            )
        },
        confirmButton = { TextButton(onClick = onDone) { Text("Got it") } }
    )
}
