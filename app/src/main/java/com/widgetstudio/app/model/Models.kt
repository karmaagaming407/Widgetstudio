package com.widgetstudio.app.model

import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

/** Layout class chosen from the REAL size the launcher gives the widget (never hard-coded pixels). */
enum class SizeClass(val label: String, val refW: Float, val refH: Float) {
    SMALL("Small 2×2", 160f, 160f),
    COMPACT("Compact 2×1", 160f, 80f),
    TALL("Tall 1×2", 80f, 160f),
    MEDIUM("Medium 4×2", 320f, 160f),
    WIDE("Wide 4×1", 320f, 80f),
    LARGE("Large 4×4", 320f, 320f);

    companion object {
        fun forDp(w: Float, h: Float): SizeClass = when {
            w < 200f && h < 120f -> COMPACT
            w < 120f -> TALL
            w < 200f -> SMALL
            h < 120f -> WIDE
            h >= 240f -> LARGE
            else -> MEDIUM
        }
    }
}

enum class ElType(val label: String, val usesText: Boolean, val usesAccent: Boolean = false) {
    TIME("Time", true),
    HOURS("Hours", true),
    MINUTES("Minutes", true),
    DATE("Date", true),
    TEXT("Text", true),
    NOTE("Note", true),
    CAL_MONTH("Month calendar", true, true),
    CAL_WEEK("Week overview", true, true),
    EVENTS("Upcoming events", true, true),
    WEATHER_ICON("Weather icon", false, true),
    WEATHER_TEMP("Temperature", true),
    WEATHER_COND("Conditions", true),
    WEATHER_PLACE("Location name", true),
    FORECAST("Daily forecast", true, true),
    BATTERY_TEXT("Battery %", true),
    BATTERY_STATUS("Charging status", true),
    BATTERY_BAR("Battery bar", false, true),
    BATTERY_RING("Battery ring", false, true),
    DEVICE_INFO("Device info", true),
    ICON("Icon", false),
    IMAGE("Image", false),
    SHAPE("Shape", false)
}

val WEATHER_TYPES = setOf(
    ElType.WEATHER_ICON, ElType.WEATHER_TEMP, ElType.WEATHER_COND, ElType.WEATHER_PLACE, ElType.FORECAST
)

enum class BgType { SOLID, GRADIENT, IMAGE }

/** One element on a widget. x/y/w/h are fractions (0..1) of the padded content area => fully responsive. */
data class Element(
    val id: String = UUID.randomUUID().toString().take(8),
    val type: ElType,
    val visible: Boolean = true,
    val x: Float = 0f,
    val y: Float = 0f,
    val w: Float = 1f,
    val h: Float = 1f,
    val textSp: Float = 20f,
    val color: Int = 0xFFFFFFFF.toInt(),
    val accent: Int = 0xFFFFC857.toInt(),
    val align: Int = 1,          // 0 left, 1 center, 2 right
    val font: String = "sans",
    val bold: Boolean = false,
    val text: String = "",       // date pattern / free text / icon name
    val flag: Int = 0,           // clock mode 0 auto,1 24h,2 12h ; shape radius dp
    val flag2: Boolean = false,  // show seconds
    val image: String? = null,
    val imgZoom: Float = 1f,
    val imgX: Float = 0f,
    val imgY: Float = 0f
)

data class WidgetDesign(
    val id: String = UUID.randomUUID().toString(),
    val name: String = "My widget",
    val category: String = "Custom",
    val templateId: String = "blank",
    val createdAt: Long = System.currentTimeMillis(),
    val bgType: BgType = BgType.GRADIENT,
    val color1: Int = 0xFF1F2937.toInt(),
    val color2: Int = 0xFF111827.toInt(),
    val gradAngle: Float = 90f,
    val bgImage: String? = null,
    val imgZoom: Float = 1f,
    val imgX: Float = 0f,
    val imgY: Float = 0f,
    val imgBrightness: Float = 1f,
    val overlayColor: Int = 0xFF000000.toInt(),
    val overlayAlpha: Float = 0f,
    val gradOverImage: Boolean = false,
    val opacity: Float = 1f,
    val cornerDp: Float = 24f,
    val paddingDp: Float = 12f,
    val borderDp: Float = 0f,
    val borderColor: Int = 0x55FFFFFF,
    val textShadow: Boolean = false,
    val fahrenheit: Boolean = false,
    val place: String = "",
    val lat: Double = 0.0,
    val lon: Double = 0.0,
    val note: String = "",
    val layouts: Map<SizeClass, List<Element>> = emptyMap()
) {
    fun layout(c: SizeClass): List<Element> =
        layouts[c] ?: when (c) {
            SizeClass.COMPACT -> layouts[SizeClass.WIDE]
            SizeClass.TALL -> layouts[SizeClass.SMALL]
            else -> null
        } ?: emptyList()
    fun withLayout(c: SizeClass, list: List<Element>): WidgetDesign = copy(layouts = layouts + (c to list))
    fun uses(t: ElType): Boolean = layouts.values.any { l -> l.any { it.visible && it.type == t } }
    val usesWeather: Boolean get() = WEATHER_TYPES.any { uses(it) }
    val hasLocation: Boolean get() = place.isNotBlank()
    val hasNote: Boolean get() = uses(ElType.NOTE)
}

// ---------- JSON (org.json, no extra plugin needed) ----------

fun Element.toJson(): JSONObject = JSONObject()
    .put("id", id).put("type", type.name).put("v", visible)
    .put("x", x.toDouble()).put("y", y.toDouble()).put("w", w.toDouble()).put("h", h.toDouble())
    .put("sp", textSp.toDouble()).put("c", color).put("ac", accent).put("al", align)
    .put("f", font).put("b", bold).put("t", text).put("fl", flag).put("f2", flag2)
    .put("img", image ?: JSONObject.NULL)
    .put("iz", imgZoom.toDouble()).put("ix", imgX.toDouble()).put("iy", imgY.toDouble())

fun elementFromJson(o: JSONObject): Element = Element(
    id = o.optString("id", UUID.randomUUID().toString().take(8)),
    type = runCatching { ElType.valueOf(o.getString("type")) }.getOrDefault(ElType.TEXT),
    visible = o.optBoolean("v", true),
    x = o.optDouble("x", 0.0).toFloat(),
    y = o.optDouble("y", 0.0).toFloat(),
    w = o.optDouble("w", 1.0).toFloat(),
    h = o.optDouble("h", 1.0).toFloat(),
    textSp = o.optDouble("sp", 20.0).toFloat(),
    color = o.optInt("c", -1),
    accent = o.optInt("ac", 0xFFFFC857.toInt()),
    align = o.optInt("al", 1),
    font = o.optString("f", "sans"),
    bold = o.optBoolean("b", false),
    text = o.optString("t", ""),
    flag = o.optInt("fl", 0),
    flag2 = o.optBoolean("f2", false),
    image = if (o.isNull("img")) null else o.optString("img"),
    imgZoom = o.optDouble("iz", 1.0).toFloat(),
    imgX = o.optDouble("ix", 0.0).toFloat(),
    imgY = o.optDouble("iy", 0.0).toFloat()
)

fun WidgetDesign.toJson(): JSONObject {
    val lay = JSONObject()
    layouts.forEach { (k, v) -> lay.put(k.name, JSONArray().also { a -> v.forEach { a.put(it.toJson()) } }) }
    return JSONObject()
        .put("id", id).put("name", name).put("cat", category).put("tpl", templateId).put("created", createdAt)
        .put("bg", bgType.name).put("c1", color1).put("c2", color2).put("ang", gradAngle.toDouble())
        .put("bgImg", bgImage ?: JSONObject.NULL).put("zoom", imgZoom.toDouble())
        .put("ix", imgX.toDouble()).put("iy", imgY.toDouble()).put("bright", imgBrightness.toDouble())
        .put("ovC", overlayColor).put("ovA", overlayAlpha.toDouble()).put("gOver", gradOverImage)
        .put("op", opacity.toDouble()).put("rad", cornerDp.toDouble()).put("pad", paddingDp.toDouble())
        .put("bw", borderDp.toDouble()).put("bc", borderColor).put("shadow", textShadow)
        .put("fahr", fahrenheit).put("place", place).put("lat", lat).put("lon", lon).put("note", note)
        .put("layouts", lay)
}

fun designFromJson(o: JSONObject): WidgetDesign {
    val d = WidgetDesign()
    val lay = HashMap<SizeClass, List<Element>>()
    val lo = o.optJSONObject("layouts")
    SizeClass.values().forEach { sc ->
        val arr = lo?.optJSONArray(sc.name)
        if (arr != null) lay[sc] = (0 until arr.length()).map { elementFromJson(arr.getJSONObject(it)) }
    }
    return WidgetDesign(
        id = o.optString("id", d.id), name = o.optString("name", d.name), category = o.optString("cat", d.category),
        templateId = o.optString("tpl", d.templateId), createdAt = o.optLong("created", d.createdAt),
        bgType = runCatching { BgType.valueOf(o.getString("bg")) }.getOrDefault(d.bgType),
        color1 = o.optInt("c1", d.color1), color2 = o.optInt("c2", d.color2),
        gradAngle = o.optDouble("ang", d.gradAngle.toDouble()).toFloat(),
        bgImage = if (o.isNull("bgImg")) null else o.optString("bgImg"),
        imgZoom = o.optDouble("zoom", 1.0).toFloat(), imgX = o.optDouble("ix", 0.0).toFloat(),
        imgY = o.optDouble("iy", 0.0).toFloat(), imgBrightness = o.optDouble("bright", 1.0).toFloat(),
        overlayColor = o.optInt("ovC", d.overlayColor), overlayAlpha = o.optDouble("ovA", 0.0).toFloat(),
        gradOverImage = o.optBoolean("gOver", false), opacity = o.optDouble("op", 1.0).toFloat(),
        cornerDp = o.optDouble("rad", d.cornerDp.toDouble()).toFloat(),
        paddingDp = o.optDouble("pad", d.paddingDp.toDouble()).toFloat(),
        borderDp = o.optDouble("bw", 0.0).toFloat(), borderColor = o.optInt("bc", d.borderColor),
        textShadow = o.optBoolean("shadow", false), fahrenheit = o.optBoolean("fahr", false),
        place = o.optString("place", ""), lat = o.optDouble("lat", 0.0), lon = o.optDouble("lon", 0.0),
        note = o.optString("note", ""), layouts = lay
    )
}

fun encodeDesigns(list: List<WidgetDesign>): String = JSONArray().also { a -> list.forEach { a.put(it.toJson()) } }.toString()

fun decodeDesigns(s: String?): List<WidgetDesign> = runCatching {
    val arr = JSONArray(s ?: "[]")
    (0 until arr.length()).mapNotNull { runCatching { designFromJson(arr.getJSONObject(it)) }.getOrNull() }
}.getOrDefault(emptyList())
