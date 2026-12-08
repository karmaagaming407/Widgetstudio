package com.widgetstudio.app.ui

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.Image
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.widgetstudio.app.data.DataCollector
import com.widgetstudio.app.data.Images
import com.widgetstudio.app.model.WidgetDesign
import com.widgetstudio.app.render.Fonts
import com.widgetstudio.app.render.Renderer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun DesignThumb(d: WidgetDesign, modifier: Modifier = Modifier, wDp: Float = 320f, hDp: Float = 160f) {
    val ctx = LocalContext.current
    val bmp = remember(d, wDp, hDp) {
        Renderer.render(ctx, d, wDp, hDp, DataCollector.collect(ctx, d, preview = true), maxPixels = 260_000).asImageBitmap()
    }
    Image(
        bitmap = bmp, contentDescription = d.name, contentScale = ContentScale.Fit,
        modifier = modifier.aspectRatio(wDp / hDp).clip(RoundedCornerShape(12.dp))
    )
}

@Composable
fun SectionTitle(text: String) {
    Text(text, style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 16.dp, bottom = 6.dp))
}

@Composable
fun ChipRow(options: List<String>, selected: Int, onSelect: (Int) -> Unit) {
    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        options.forEachIndexed { i, o ->
            FilterChip(selected = i == selected, onClick = { onSelect(i) }, label = { Text(o) })
        }
    }
}

@Composable
fun LabeledSlider(
    label: String, value: Float, range: ClosedFloatingPointRange<Float>, onChange: (Float) -> Unit,
    fmt: (Float) -> String = { String.format("%.2f", it) }
) {
    Column(Modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, style = MaterialTheme.typography.bodyMedium)
            Text(fmt(value), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Slider(value = value.coerceIn(range.start, range.endInclusive), onValueChange = onChange, valueRange = range)
    }
}

private val swatches = listOf(
    0xFFFFFFFF, 0xFF000000, 0xFF9CA3AF, 0xFFFF6B6B, 0xFFFB923C, 0xFFFFC857, 0xFF34D399,
    0xFF14B8A6, 0xFF38BDF8, 0xFF2563EB, 0xFF7C5CFF, 0xFFEC4899, 0x00000000
).map { it.toInt() }

/** Tap to expand: swatches plus hue / saturation / brightness / opacity sliders. */
@Composable
fun ColorField(label: String, color: Int, onChange: (Int) -> Unit, withAlpha: Boolean = true) {
    var open by remember { mutableStateOf(false) }
    val init = remember { FloatArray(3).also { android.graphics.Color.colorToHSV(color, it) } }
    var h by remember { mutableFloatStateOf(init[0]) }
    var s by remember { mutableFloatStateOf(init[1]) }
    var v by remember { mutableFloatStateOf(init[2]) }
    var a by remember { mutableFloatStateOf(android.graphics.Color.alpha(color) / 255f) }
    fun emit() = onChange(android.graphics.Color.HSVToColor((if (withAlpha) a else 1f).times(255).toInt(), floatArrayOf(h, s, v)))

    Column(Modifier.fillMaxWidth().animateContentSize()) {
        Row(Modifier.fillMaxWidth().clickable { open = !open }.padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(28.dp).clip(CircleShape).background(Color(color)).border(1.dp, MaterialTheme.colorScheme.outline, CircleShape))
            Spacer(Modifier.width(12.dp))
            Text(label, Modifier.weight(1f))
            Text(String.format("#%08X", color), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        if (open) {
            Row(Modifier.horizontalScroll(rememberScrollState()).padding(bottom = 4.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                swatches.forEach { sw ->
                    Box(
                        Modifier.size(30.dp).clip(CircleShape).background(Color(sw))
                            .border(1.dp, MaterialTheme.colorScheme.outline, CircleShape)
                            .clickable {
                                val hsv = FloatArray(3); android.graphics.Color.colorToHSV(sw, hsv)
                                h = hsv[0]; s = hsv[1]; v = hsv[2]; a = android.graphics.Color.alpha(sw) / 255f
                                onChange(sw)
                            }
                    )
                }
            }
            LabeledSlider("Hue", h, 0f..360f, { h = it; emit() }) { "${it.toInt()}°" }
            LabeledSlider("Saturation", s, 0f..1f, { s = it; emit() })
            LabeledSlider("Brightness", v, 0f..1f, { v = it; emit() })
            if (withAlpha) LabeledSlider("Opacity", a, 0f..1f, { a = it; emit() })
        }
    }
}

@Composable
fun FontPicker(value: String, onChange: (String) -> Unit) {
    var open by remember { mutableStateOf(false) }
    Box {
        OutlinedButton(onClick = { open = true }) { Text("Font: $value") }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            Fonts.names.forEach { n -> DropdownMenuItem(text = { Text(n) }, onClick = { onChange(n); open = false }) }
        }
    }
}

/** Returns a function that opens the system photo picker (no storage permission needed). */
@Composable
fun rememberImagePicker(onPicked: (String) -> Unit): () -> Unit {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val cb by rememberUpdatedState(onPicked)
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) scope.launch {
            val f = withContext(Dispatchers.IO) { Images.import(ctx, uri) }
            if (f != null) cb(f) else Toast.makeText(ctx, "Could not read that image", Toast.LENGTH_SHORT).show()
        }
    }
    return { launcher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }
}
