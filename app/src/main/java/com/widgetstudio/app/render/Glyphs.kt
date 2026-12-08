package com.widgetstudio.app.render

import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import com.widgetstudio.app.data.WxCat
import com.widgetstudio.app.data.WeatherRepo
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

/** Vector-style icons drawn with Canvas so they scale crisply at any widget size. */
object Glyphs {
    val iconNames = listOf("star", "heart", "bolt", "sun", "moon", "cloud", "check", "circle")

    private fun fill(color: Int) = Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = color; style = Paint.Style.FILL }
    private fun stroke(color: Int, w: Float) = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        this.color = color; style = Paint.Style.STROKE; strokeWidth = w
        strokeCap = Paint.Cap.ROUND; strokeJoin = Paint.Join.ROUND
    }

    fun square(r: RectF): RectF {
        val s = min(r.width(), r.height())
        return RectF(r.centerX() - s / 2, r.centerY() - s / 2, r.centerX() + s / 2, r.centerY() + s / 2)
    }

    fun icon(c: Canvas, name: String, r: RectF, color: Int) {
        val s = min(r.width(), r.height()); val cx = r.centerX(); val cy = r.centerY()
        when (name) {
            "heart" -> {
                val p = Path()
                p.moveTo(cx, cy + 0.42f * s)
                p.cubicTo(cx - 0.62f * s, cy - 0.02f * s, cx - 0.36f * s, cy - 0.5f * s, cx, cy - 0.16f * s)
                p.cubicTo(cx + 0.36f * s, cy - 0.5f * s, cx + 0.62f * s, cy - 0.02f * s, cx, cy + 0.42f * s)
                c.drawPath(p, fill(color))
            }
            "bolt" -> bolt(c, cx, cy, s, color)
            "sun" -> sun(c, cx, cy, s, color)
            "moon" -> moon(c, cx, cy, s, color)
            "cloud" -> cloud(c, cx, cy, s * 0.95f, color)
            "check" -> {
                val p = Path()
                p.moveTo(cx - 0.3f * s, cy + 0.02f * s); p.lineTo(cx - 0.08f * s, cy + 0.24f * s); p.lineTo(cx + 0.32f * s, cy - 0.22f * s)
                c.drawPath(p, stroke(color, s * 0.11f))
            }
            "circle" -> c.drawCircle(cx, cy, s * 0.42f, fill(color))
            else -> { // star
                val p = Path()
                for (i in 0 until 10) {
                    val rad = if (i % 2 == 0) 0.5f * s else 0.22f * s
                    val a = -PI / 2 + i * PI / 5
                    val x = cx + (rad * cos(a)).toFloat(); val y = cy + (rad * sin(a)).toFloat()
                    if (i == 0) p.moveTo(x, y) else p.lineTo(x, y)
                }
                p.close()
                c.drawPath(p, fill(color))
            }
        }
    }

    fun bolt(c: Canvas, cx: Float, cy: Float, s: Float, color: Int) {
        val pts = floatArrayOf(0.1f, -0.5f, -0.22f, 0.05f, -0.02f, 0.05f, -0.1f, 0.5f, 0.22f, -0.1f, 0.02f, -0.1f)
        val p = Path()
        for (i in 0 until 6) {
            val x = cx + pts[i * 2] * s; val y = cy + pts[i * 2 + 1] * s
            if (i == 0) p.moveTo(x, y) else p.lineTo(x, y)
        }
        p.close()
        c.drawPath(p, fill(color))
    }

    fun sun(c: Canvas, cx: Float, cy: Float, s: Float, color: Int) {
        c.drawCircle(cx, cy, s * 0.22f, fill(color))
        val sp = stroke(color, s * 0.07f)
        for (i in 0 until 8) {
            val a = i * PI / 4
            c.drawLine(
                cx + (cos(a) * s * 0.33f).toFloat(), cy + (sin(a) * s * 0.33f).toFloat(),
                cx + (cos(a) * s * 0.46f).toFloat(), cy + (sin(a) * s * 0.46f).toFloat(), sp
            )
        }
    }

    fun moon(c: Canvas, cx: Float, cy: Float, s: Float, color: Int) {
        val a = Path().apply { addCircle(cx, cy, s * 0.32f, Path.Direction.CW) }
        val b = Path().apply { addCircle(cx + s * 0.16f, cy - s * 0.1f, s * 0.27f, Path.Direction.CW) }
        a.op(b, Path.Op.DIFFERENCE)
        c.drawPath(a, fill(color))
    }

    fun cloud(c: Canvas, cx: Float, cy: Float, w: Float, color: Int) {
        val p = fill(color)
        val h = w * 0.5f
        val bottom = cy + h * 0.35f
        c.drawRoundRect(RectF(cx - w / 2, bottom - h * 0.45f, cx + w / 2, bottom), h * 0.225f, h * 0.225f, p)
        c.drawCircle(cx - w * 0.16f, bottom - h * 0.45f, w * 0.18f, p)
        c.drawCircle(cx + w * 0.08f, bottom - h * 0.62f, w * 0.24f, p)
    }

    fun weather(c: Canvas, code: Int, day: Boolean, r: RectF, main: Int, accent: Int, dim: Boolean = false) {
        val s = min(r.width(), r.height()); val cx = r.centerX(); val cy = r.centerY()
        val mainC = if (dim) (main and 0x00FFFFFF) or 0x66000000 else main
        val accC = if (dim) (accent and 0x00FFFFFF) or 0x66000000 else accent
        when (WeatherRepo.category(code)) {
            WxCat.CLEAR -> if (day) sun(c, cx, cy, s * 1.05f, accC) else moon(c, cx, cy, s, accC)
            WxCat.PARTLY -> {
                if (day) sun(c, cx - s * 0.14f, cy - s * 0.16f, s * 0.8f, accC) else moon(c, cx - s * 0.14f, cy - s * 0.16f, s * 0.8f, accC)
                cloud(c, cx + s * 0.05f, cy + s * 0.1f, s * 0.8f, mainC)
            }
            WxCat.CLOUD -> cloud(c, cx, cy, s * 0.92f, mainC)
            WxCat.FOG -> {
                val sp = stroke(mainC, s * 0.07f)
                for (i in 0..2) c.drawLine(cx - s * 0.32f, cy - s * 0.18f + i * s * 0.18f, cx + s * 0.32f, cy - s * 0.18f + i * s * 0.18f, sp)
            }
            WxCat.RAIN -> {
                cloud(c, cx, cy - s * 0.12f, s * 0.86f, mainC)
                val sp = stroke(accC, s * 0.06f)
                for (i in -1..1) c.drawLine(cx + i * s * 0.2f, cy + s * 0.22f, cx + i * s * 0.2f - s * 0.06f, cy + s * 0.4f, sp)
            }
            WxCat.SNOW -> {
                cloud(c, cx, cy - s * 0.12f, s * 0.86f, mainC)
                val fp = fill(accC)
                for (i in -1..1) c.drawCircle(cx + i * s * 0.2f, cy + s * 0.32f, s * 0.05f, fp)
            }
            WxCat.STORM -> {
                cloud(c, cx, cy - s * 0.14f, s * 0.86f, mainC)
                bolt(c, cx + s * 0.02f, cy + s * 0.3f, s * 0.42f, accC)
            }
        }
    }
}
