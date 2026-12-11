package com.widgetstudio.app.render

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.DashPathEffect
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import android.text.TextUtils
import android.text.format.DateFormat as AndroidDateFormat
import com.widgetstudio.app.data.Images
import com.widgetstudio.app.data.WeatherRepo
import com.widgetstudio.app.data.WidgetData
import com.widgetstudio.app.model.BgType
import com.widgetstudio.app.model.ElType
import com.widgetstudio.app.model.Element
import com.widgetstudio.app.model.SizeClass
import com.widgetstudio.app.model.WidgetDesign
import java.text.DateFormatSymbols
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

object Fonts {
    val names = listOf("sans", "light", "medium", "thin", "condensed", "serif", "mono", "cursive")
    private val cache = ConcurrentHashMap<String, Typeface>()
    fun get(name: String, bold: Boolean): Typeface = cache.getOrPut("$name/$bold") {
        val fam = when (name) {
            "light" -> "sans-serif-light"
            "medium" -> "sans-serif-medium"
            "thin" -> "sans-serif-thin"
            "condensed" -> "sans-serif-condensed"
            "serif" -> "serif"
            "mono" -> "monospace"
            "cursive" -> "cursive"
            else -> "sans-serif"
        }
        Typeface.create(fam, if (bold) Typeface.BOLD else Typeface.NORMAL)
    }
}

/**
 * Renders a design to a bitmap at the exact size the launcher reports (in dp). The same renderer drives the
 * live editor preview and the real home screen widget, so what you see is what you get.
 */
object Renderer {

    fun render(
        ctx: Context, d: WidgetDesign, wDp: Float, hDp: Float, data: WidgetData,
        selectedId: String? = null, maxPixels: Int = 900_000
    ): Bitmap {
        var dens = ctx.resources.displayMetrics.density
        val px = (wDp * dens) * (hDp * dens)
        if (px > maxPixels) dens *= sqrt(maxPixels / px)
        val w = max(1, (wDp * dens).roundToInt())
        val h = max(1, (hDp * dens).roundToInt())
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val full = RectF(0f, 0f, w.toFloat(), h.toFloat())
        val radius = min(d.cornerDp * dens, min(w, h) / 2f)
        val clip = Path().apply { addRoundRect(full, radius, radius, Path.Direction.CW) }

        // background (own alpha layer so only the background becomes transparent, not the content)
        c.save()
        c.clipPath(clip)
        val layer = c.saveLayerAlpha(full, (d.opacity.coerceIn(0f, 1f) * 255).toInt())
        drawBackground(ctx, c, d, full)
        c.restoreToCount(layer)
        c.restore()

        if (d.borderDp > 0f) {
            val bp = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = d.borderDp * dens; color = d.borderColor }
            val inset = bp.strokeWidth / 2
            val rr = RectF(full).apply { inset(inset, inset) }
            c.drawRoundRect(rr, max(0f, radius - inset), max(0f, radius - inset), bp)
        }

        val cls = SizeClass.forDp(wDp, hDp)
        val sc = min(wDp / cls.refW, hDp / cls.refH).coerceIn(0.5f, 2.2f)
        val pad = d.paddingDp * dens
        val content = RectF(pad, pad, w - pad, h - pad)

        c.save()
        c.clipPath(clip)
        val elements = d.layout(cls)
        for (e in elements) {
            if (!e.visible) continue
            try {
                drawElement(ctx, c, d, e, rectOf(e, content), dens, sc, data)
            } catch (ex: Exception) {
                // never let one broken element blank the whole widget
            }
        }
        c.restore()

        if (selectedId != null) {
            elements.firstOrNull { it.id == selectedId }?.let { e ->
                val sp = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE; strokeWidth = 1.5f * dens; color = 0xFF00E5FF.toInt()
                    pathEffect = DashPathEffect(floatArrayOf(6 * dens, 4 * dens), 0f)
                }
                val rr = rectOf(e, content)
                c.drawRect(rr, sp)
                c.drawCircle(rr.right, rr.bottom, 6f * dens, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF00E5FF.toInt() })
            }
        }
        return bmp
    }

    private fun rectOf(e: Element, c: RectF) = RectF(
        c.left + e.x * c.width(), c.top + e.y * c.height(),
        c.left + (e.x + e.w) * c.width(), c.top + (e.y + e.h) * c.height()
    )

    // ---------- background ----------

    private fun withAlpha(c: Int, a: Float): Int = (c and 0x00FFFFFF) or ((a.coerceIn(0f, 1f) * 255).toInt() shl 24)
    private fun scaleAlpha(c: Int, m: Float): Int = withAlpha(c, Color.alpha(c) / 255f * m)

    private fun linear(r: RectF, angle: Float, c1: Int, c2: Int): LinearGradient {
        val rad = Math.toRadians(angle.toDouble())
        val cs = cos(rad).toFloat(); val sn = sin(rad).toFloat()
        val l = abs(r.width() / 2 * cs) + abs(r.height() / 2 * sn)
        return LinearGradient(
            r.centerX() - cs * l, r.centerY() - sn * l, r.centerX() + cs * l, r.centerY() + sn * l,
            c1, c2, Shader.TileMode.CLAMP
        )
    }

    private fun drawBackground(ctx: Context, c: Canvas, d: WidgetDesign, r: RectF) {
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        fun gradient(mul: Float) {
            p.shader = linear(r, d.gradAngle, scaleAlpha(d.color1, mul), scaleAlpha(d.color2, mul))
            c.drawRect(r, p); p.shader = null
        }
        when (d.bgType) {
            BgType.SOLID -> { p.color = d.color1; c.drawRect(r, p) }
            BgType.GRADIENT -> gradient(1f)
            BgType.IMAGE -> {
                val bmp = Images.load(ctx, d.bgImage)
                if (bmp == null) {
                    gradient(1f) // missing image: fall back to the gradient colours
                } else {
                    val ip = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        isFilterBitmap = true
                        val b = d.imgBrightness
                        colorFilter = ColorMatrixColorFilter(ColorMatrix(floatArrayOf(b, 0f, 0f, 0f, 0f, 0f, b, 0f, 0f, 0f, 0f, 0f, b, 0f, 0f, 0f, 0f, 0f, 1f, 0f)))
                    }
                    drawCover(c, bmp, r, d.imgZoom, d.imgX, d.imgY, ip)
                    if (d.gradOverImage) gradient(0.7f)
                }
            }
        }
        if (d.overlayAlpha > 0f) {
            p.color = withAlpha(d.overlayColor, d.overlayAlpha)
            c.drawRect(r, p)
        }
    }

    private fun drawCover(c: Canvas, bmp: Bitmap, r: RectF, zoom: Float, ox: Float, oy: Float, paint: Paint) {
        val s = max(r.width() / bmp.width, r.height() / bmp.height) * max(1f, zoom)
        val dw = bmp.width * s; val dh = bmp.height * s
        val slackX = (dw - r.width()) / 2; val slackY = (dh - r.height()) / 2
        val left = r.centerX() - dw / 2 + ox.coerceIn(-1f, 1f) * slackX
        val top = r.centerY() - dh / 2 + oy.coerceIn(-1f, 1f) * slackY
        c.drawBitmap(bmp, null, RectF(left, top, left + dw, top + dh), paint)
    }

    // ---------- text helpers ----------

    private fun fmt(pattern: String, t: Long): String = try {
        SimpleDateFormat(pattern, Locale.getDefault()).format(Date(t))
    } catch (e: IllegalArgumentException) {
        "?"
    }

    private fun is24(ctx: Context, flag: Int) = when (flag) {
        1 -> true
        2 -> false
        else -> AndroidDateFormat.is24HourFormat(ctx)
    }

    private fun paint(e: Element, d: WidgetDesign, dens: Float, size: Float): TextPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        color = e.color
        typeface = Fonts.get(e.font, e.bold)
        textSize = size
        if (d.textShadow) setShadowLayer(3f * dens, 0f, 1.5f * dens, 0x99000000.toInt())
    }

    /** Single line, shrunk to fit the box, centred on the glyph bounds. */
    private fun drawFit(c: Canvas, text: String, r: RectF, p: Paint, align: Int, maxSize: Float) {
        if (text.isEmpty() || r.width() <= 1f || r.height() <= 1f) return
        p.textSize = maxSize
        val b = Rect()
        p.getTextBounds(text, 0, text.length, b)
        var k = 1f
        if (b.height() > r.height()) k = min(k, r.height() / b.height())
        val wt = p.measureText(text)
        if (wt > r.width()) k = min(k, r.width() / wt)
        if (k < 1f) {
            p.textSize = maxSize * k
            p.getTextBounds(text, 0, text.length, b)
        }
        val x = when (align) {
            0 -> { p.textAlign = Paint.Align.LEFT; r.left }
            2 -> { p.textAlign = Paint.Align.RIGHT; r.right }
            else -> { p.textAlign = Paint.Align.CENTER; r.centerX() }
        }
        c.drawText(text, x, r.centerY() - (b.top + b.bottom) / 2f, p)
    }

    /** Wrapping text that shrinks until it fits the box height. */
    private fun drawMulti(c: Canvas, text: String, r: RectF, p: TextPaint, align: Int, maxSize: Float, dens: Float) {
        if (r.width() <= 1f || r.height() <= 1f) return
        val al = when (align) {
            0 -> Layout.Alignment.ALIGN_NORMAL
            2 -> Layout.Alignment.ALIGN_OPPOSITE
            else -> Layout.Alignment.ALIGN_CENTER
        }
        var size = maxSize
        val floor = 7f * dens
        while (true) {
            p.textSize = size
            val layout = StaticLayout.Builder.obtain(text, 0, text.length, p, max(1, r.width().toInt()))
                .setAlignment(al).setLineSpacing(0f, 1.08f).setIncludePad(false).build()
            if (layout.height <= r.height() || size <= floor) {
                c.save(); c.clipRect(r); c.translate(r.left, r.top); layout.draw(c); c.restore()
                return
            }
            size *= 0.92f
        }
    }

    private fun lum(c: Int) = (0.299 * Color.red(c) + 0.587 * Color.green(c) + 0.114 * Color.blue(c)) / 255.0
    private fun onColor(bg: Int) = if (lum(bg) > 0.6) Color.BLACK else Color.WHITE
    private fun temp(c: Double, f: Boolean) = "${(if (f) c * 9 / 5 + 32 else c).roundToInt()}°"

    // ---------- elements ----------

    private fun drawElement(ctx: Context, c: Canvas, d: WidgetDesign, e: Element, r: RectF, dens: Float, sc: Float, data: WidgetData) {
        val size = e.textSp * sc * dens
        val wx = data.weather
        when (e.type) {
            ElType.TIME -> {
                val pat = (if (is24(ctx, e.flag)) "HH:mm" else "h:mm") + (if (e.flag2) ":ss" else "")
                drawFit(c, fmt(pat, data.now), r, paint(e, d, dens, size), e.align, size)
            }
            ElType.HOURS -> drawFit(c, fmt(if (is24(ctx, e.flag)) "HH" else "hh", data.now), r, paint(e, d, dens, size), e.align, size)
            ElType.MINUTES -> drawFit(c, fmt("mm", data.now), r, paint(e, d, dens, size), e.align, size)
            ElType.DATE -> drawFit(c, fmt(e.text.ifBlank { "EEEE, d MMMM" }, data.now), r, paint(e, d, dens, size), e.align, size)
            ElType.TEXT -> {
                val t = e.text.ifBlank { " " }
                if (t.contains('\n')) drawMulti(c, t, r, paint(e, d, dens, size), e.align, size, dens)
                else drawFit(c, t, r, paint(e, d, dens, size), e.align, size)
            }
            ElType.NOTE -> drawMulti(c, d.note.ifBlank { "Tap to write a note" }, r, paint(e, d, dens, size), e.align, size, dens)
            ElType.CAL_MONTH -> drawMonth(c, r, e, d, dens, size, data.now)
            ElType.CAL_WEEK -> drawWeek(c, r, e, d, dens, size, data.now)
            ElType.EVENTS -> drawEvents(ctx, c, r, e, d, dens, size, data)
            ElType.WEATHER_ICON -> Glyphs.weather(c, wx?.code ?: 3, wx?.isDay ?: true, Glyphs.square(r), e.color, e.accent, dim = wx == null)
            ElType.WEATHER_TEMP -> drawFit(c, wx?.let { temp(it.temp, d.fahrenheit) } ?: "--°", r, paint(e, d, dens, size), e.align, size)
            ElType.WEATHER_COND -> drawFit(
                c, wx?.let { WeatherRepo.describe(it.code) } ?: (if (d.hasLocation) "No weather data" else "Set a location"),
                r, paint(e, d, dens, size), e.align, size
            )
            ElType.WEATHER_PLACE -> drawFit(c, d.place.ifBlank { "No location" }, r, paint(e, d, dens, size), e.align, size)
            ElType.FORECAST -> drawForecast(c, r, e, d, dens, size, data)
            ElType.BATTERY_TEXT -> drawFit(c, "${data.batteryPct}%", r, paint(e, d, dens, size), e.align, size)
            ElType.BATTERY_STATUS -> drawFit(
                c, when { data.charging -> "Charging"; data.full -> "Fully charged"; else -> "On battery" },
                r, paint(e, d, dens, size), e.align, size
            )
            ElType.BATTERY_BAR -> {
                val rad = r.height() / 2
                val track = Path().apply { addRoundRect(r, rad, rad, Path.Direction.CW) }
                val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = e.color }
                c.drawPath(track, p)
                if (data.batteryPct > 0) {
                    c.save(); c.clipPath(track)
                    p.color = e.accent
                    c.drawRect(r.left, r.top, r.left + r.width() * data.batteryPct / 100f, r.bottom, p)
                    c.restore()
                }
            }
            ElType.BATTERY_RING -> {
                val q = Glyphs.square(r)
                val sw = min(q.width(), q.height()) * 0.12f
                val oval = RectF(q).apply { inset(sw / 2, sw / 2) }
                val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = sw; strokeCap = Paint.Cap.ROUND; color = e.color }
                c.drawArc(oval, 0f, 360f, false, p)
                if (data.batteryPct > 0) {
                    p.color = e.accent
                    c.drawArc(oval, -90f, 360f * data.batteryPct / 100f, false, p)
                }
            }
            ElType.DEVICE_INFO -> drawMulti(
                c, "${data.model}\nAndroid ${data.android}\nStorage free: ${data.freeStorage}\nRAM: ${data.ram}",
                r, paint(e, d, dens, size), e.align, size, dens
            )
            ElType.ICON -> Glyphs.icon(c, e.text.ifBlank { "star" }, Glyphs.square(r), e.color)
            ElType.IMAGE -> {
                val rad = e.flag * dens
                val bmp = Images.load(ctx, e.image)
                c.save()
                c.clipPath(Path().apply { addRoundRect(r, rad, rad, Path.Direction.CW) })
                if (bmp != null) {
                    drawCover(c, bmp, r, e.imgZoom, e.imgX, e.imgY, Paint(Paint.ANTI_ALIAS_FLAG).apply { isFilterBitmap = true })
                } else {
                    c.drawRect(r, Paint().apply { color = 0x33808080 })
                    val ts = 14f * sc * dens
                    drawFit(c, "Add photo", RectF(r.left + r.width() * 0.1f, r.centerY() - r.height() * 0.15f, r.right - r.width() * 0.1f, r.centerY() + r.height() * 0.15f), paint(e, d, dens, ts), 1, ts)
                }
                c.restore()
            }
            ElType.SHAPE -> {
                val rad = e.flag * dens
                c.drawRoundRect(r, rad, rad, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = e.color })
            }
        }
    }

    private fun drawMonth(c: Canvas, r: RectF, e: Element, d: WidgetDesign, dens: Float, maxText: Float, now: Long) {
        val cal = Calendar.getInstance().apply { timeInMillis = now }
        val today = cal.get(Calendar.DAY_OF_MONTH)
        cal.set(Calendar.DAY_OF_MONTH, 1)
        val first = cal.firstDayOfWeek
        val offset = (cal.get(Calendar.DAY_OF_WEEK) - first + 7) % 7
        val days = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
        val rows = ceil((offset + days) / 7f).toInt()
        val cellW = r.width() / 7f
        val cellH = r.height() / (rows + 2)
        val p = paint(e, d, dens, maxText)

        p.isFakeBoldText = true
        drawFit(c, fmt("MMMM yyyy", now), RectF(r.left, r.top, r.right, r.top + cellH), p, 1, min(maxText * 1.15f, cellH * 0.8f))
        p.isFakeBoldText = false

        val symbols = DateFormatSymbols.getInstance().shortWeekdays
        val small = minOf(maxText * 0.85f, cellH * 0.55f, cellW * 0.5f)
        p.alpha = 150
        for (i in 0..6) {
            val dow = (first - 1 + i) % 7 + 1
            val name = symbols.getOrNull(dow)?.take(1)?.uppercase() ?: ""
            drawFit(c, name, RectF(r.left + i * cellW, r.top + cellH, r.left + (i + 1) * cellW, r.top + 2 * cellH), p, 1, small)
        }
        p.alpha = 255
        val daySize = minOf(maxText, cellH * 0.55f, cellW * 0.55f)
        val circle = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = e.accent }
        for (day in 1..days) {
            val idx = offset + day - 1
            val cell = RectF(r.left + (idx % 7) * cellW, r.top + (idx / 7 + 2) * cellH, r.left + (idx % 7 + 1) * cellW, r.top + (idx / 7 + 3) * cellH)
            if (day == today) {
                c.drawCircle(cell.centerX(), cell.centerY(), min(cellW, cellH) * 0.46f, circle)
                p.color = onColor(e.accent)
            } else p.color = e.color
            drawFit(c, day.toString(), cell, p, 1, daySize)
        }
    }

    private fun drawWeek(c: Canvas, r: RectF, e: Element, d: WidgetDesign, dens: Float, maxText: Float, now: Long) {
        val cal = Calendar.getInstance().apply { timeInMillis = now }
        val todayKey = cal.get(Calendar.YEAR) * 1000 + cal.get(Calendar.DAY_OF_YEAR)
        cal.set(Calendar.DAY_OF_WEEK, cal.firstDayOfWeek)
        val symbols = DateFormatSymbols.getInstance().shortWeekdays
        val colW = r.width() / 7f
        val labelH = r.height() * 0.38f
        val p = paint(e, d, dens, maxText)
        val circle = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = e.accent }
        for (i in 0..6) {
            val x0 = r.left + i * colW
            val isToday = cal.get(Calendar.YEAR) * 1000 + cal.get(Calendar.DAY_OF_YEAR) == todayKey
            val name = (symbols.getOrNull(cal.get(Calendar.DAY_OF_WEEK)) ?: "").take(3)
            p.color = e.color; p.alpha = 150
            drawFit(c, name, RectF(x0, r.top, x0 + colW, r.top + labelH), p, 1, maxText * 0.8f)
            p.alpha = 255
            val cell = RectF(x0, r.top + labelH, x0 + colW, r.bottom)
            if (isToday) {
                c.drawCircle(cell.centerX(), cell.centerY(), min(colW, cell.height()) * 0.46f, circle)
                p.color = onColor(e.accent)
            }
            drawFit(c, cal.get(Calendar.DAY_OF_MONTH).toString(), cell, p, 1, min(maxText, min(colW, cell.height()) * 0.55f))
            cal.add(Calendar.DAY_OF_YEAR, 1)
        }
    }

    private fun drawEvents(ctx: Context, c: Canvas, r: RectF, e: Element, d: WidgetDesign, dens: Float, size: Float, data: WidgetData) {
        val evs = data.events
        val p = paint(e, d, dens, size)
        if (evs == null) { drawMulti(c, "Allow calendar access in Easy Widget (editor → Data tab)", r, p, 0, size, dens); return }
        if (evs.isEmpty()) { drawMulti(c, "No upcoming events", r, p, 0, size, dens); return }
        val rowH = size * 1.55f
        val maxRows = max(1, (r.height() / rowH).toInt())
        val h24 = is24(ctx, e.flag)
        val tp = paint(e, d, dens, size).apply { color = e.accent; isFakeBoldText = true; textAlign = Paint.Align.LEFT }
        p.textAlign = Paint.Align.LEFT
        var y = r.top
        for (ev in evs.take(maxRows)) {
            val ts = if (ev.allDay) fmt("EEE", ev.begin) else fmt(if (h24) "EEE HH:mm" else "EEE h:mm a", ev.begin)
            val tw = tp.measureText(ts) + size * 0.6f
            val fm = tp.fontMetrics
            val base = y + rowH / 2 - (fm.ascent + fm.descent) / 2
            c.drawText(ts, r.left, base, tp)
            val title = TextUtils.ellipsize(ev.title, p, max(1f, r.width() - tw), TextUtils.TruncateAt.END).toString()
            c.drawText(title, r.left + tw, base, p)
            y += rowH
        }
    }

    private fun drawForecast(c: Canvas, r: RectF, e: Element, d: WidgetDesign, dens: Float, size: Float, data: WidgetData) {
        val wx = data.weather
        val p = paint(e, d, dens, size)
        if (wx == null || wx.days.isEmpty()) {
            drawFit(c, if (d.hasLocation) "No weather data" else "Set a location", r, p, 1, size)
            return
        }
        val colW0 = max(r.height() * 0.55f, 44f * dens)
        val n = (r.width() / colW0).toInt().coerceIn(1, wx.days.size)
        val colW = r.width() / n
        val parse = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val dayName = SimpleDateFormat("EEE", Locale.getDefault())
        for (i in 0 until n) {
            val x0 = r.left + i * colW
            val day = wx.days[i]
            val label = runCatching { dayName.format(parse.parse(day.date)!!) }.getOrDefault(day.date.takeLast(5))
            p.color = e.color; p.alpha = 170
            drawFit(c, label, RectF(x0, r.top, x0 + colW, r.top + r.height() * 0.24f), p, 1, size)
            p.alpha = 255
            Glyphs.weather(c, day.code, true, Glyphs.square(RectF(x0 + colW * 0.1f, r.top + r.height() * 0.27f, x0 + colW * 0.9f, r.top + r.height() * 0.68f)), e.color, e.accent)
            drawFit(c, "${temp(day.max, d.fahrenheit)}/${temp(day.min, d.fahrenheit)}", RectF(x0, r.top + r.height() * 0.72f, x0 + colW, r.bottom), p, 1, size)
        }
    }
}
