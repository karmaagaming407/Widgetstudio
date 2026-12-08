package com.widgetstudio.app.model

import java.util.UUID

object Templates {
    data class Tpl(val id: String, val name: String, val category: String, val description: String, val base: WidgetDesign)

    val categories = listOf("Clock", "Calendar", "Weather", "Battery", "Notes", "System", "Custom")

    private const val W = -1                      // white
    private const val DIM = 0xB3FFFFFF.toInt()   // 70% white
    private const val TRACK = 0x33FFFFFF
    private val GOLD = 0xFFFFC857.toInt()
    private val RED = 0xFFFF6B6B.toInt()
    private val GREEN = 0xFF34D399.toInt()

    private fun el(
        t: ElType, x: Float, y: Float, w: Float, h: Float, sp: Float = 20f, c: Int = W, a: Int = 1,
        font: String = "sans", bold: Boolean = false, text: String = "", flag: Int = 0, acc: Int = GOLD
    ) = Element(
        type = t, x = x, y = y, w = w, h = h, textSp = sp, color = c, align = a, font = font,
        bold = bold, text = text, flag = flag, accent = acc
    )

    private fun tpl(
        id: String, name: String, cat: String, desc: String, style: WidgetDesign,
        tall: List<Element>, wide: List<Element>, strip: List<Element> = wide, large: List<Element> = tall
    ) = Tpl(
        id, name, cat, desc,
        style.copy(
            name = name, category = cat, templateId = id,
            layouts = mapOf(SizeClass.SMALL to tall, SizeClass.LARGE to large, SizeClass.MEDIUM to wide, SizeClass.WIDE to strip)
        )
    )

    private fun solid(c: Int, r: Float = 24f) = WidgetDesign(bgType = BgType.SOLID, color1 = c, cornerDp = r)
    private fun grad(a: Int, b: Int, ang: Float = 135f, r: Float = 24f) =
        WidgetDesign(bgType = BgType.GRADIENT, color1 = a, color2 = b, gradAngle = ang, cornerDp = r)

    val all: List<Tpl> by lazy {
        listOf(
            tpl("clock_minimal", "Minimal Clock", "Clock", "Thin digits and a quiet date line.", solid(0xFF0E0F12.toInt(), 28f),
                tall = listOf(el(ElType.TIME, .04f, .22f, .92f, .34f, 46f, font = "light"), el(ElType.DATE, .04f, .58f, .92f, .16f, 14f, DIM, text = "EEE, d MMM")),
                large = listOf(el(ElType.TIME, .04f, .30f, .92f, .20f, 80f, font = "light"), el(ElType.DATE, .04f, .52f, .92f, .08f, 20f, DIM, text = "EEEE, d MMMM")),
                wide = listOf(el(ElType.TIME, .05f, .12f, .90f, .56f, 72f, font = "light"), el(ElType.DATE, .05f, .70f, .90f, .18f, 16f, DIM, text = "EEEE, d MMMM")),
                strip = listOf(el(ElType.TIME, .04f, .08f, .46f, .84f, 44f, a = 0, font = "light"), el(ElType.DATE, .50f, .20f, .46f, .60f, 16f, DIM, a = 2, text = "EEE, d MMM"))),

            tpl("clock_bigtype", "Big Type", "Clock", "Giant stacked hours and minutes.", grad(0xFF6D28D9.toInt(), 0xFF2563EB.toInt(), 135f, 30f),
                tall = listOf(el(ElType.HOURS, .05f, .02f, .90f, .50f, 90f, font = "condensed", bold = true), el(ElType.MINUTES, .05f, .48f, .90f, .50f, 90f, 0xFFFFD166.toInt(), font = "condensed", bold = true)),
                large = listOf(el(ElType.HOURS, .05f, .04f, .90f, .40f, 130f, font = "condensed", bold = true), el(ElType.MINUTES, .05f, .42f, .90f, .40f, 130f, 0xFFFFD166.toInt(), font = "condensed", bold = true), el(ElType.DATE, .05f, .86f, .90f, .08f, 20f, DIM, text = "EEEE, d MMMM")),
                wide = listOf(el(ElType.HOURS, .02f, .05f, .46f, .90f, 110f, a = 2, font = "condensed", bold = true), el(ElType.MINUTES, .52f, .05f, .46f, .90f, 110f, 0xFFFFD166.toInt(), a = 0, font = "condensed", bold = true)),
                strip = listOf(el(ElType.HOURS, .05f, .05f, .43f, .90f, 60f, a = 2, font = "condensed", bold = true), el(ElType.MINUTES, .52f, .05f, .43f, .90f, 60f, 0xFFFFD166.toInt(), a = 0, font = "condensed", bold = true))),

            tpl("clock_datetime", "Date & Time", "Clock", "Big day number with weekday and time.", solid(0xFF1B1B2F.toInt(), 28f),
                tall = listOf(el(ElType.DATE, .06f, .06f, .88f, .48f, 90f, RED, a = 0, bold = true, text = "d"), el(ElType.DATE, .06f, .55f, .88f, .15f, 20f, a = 0, text = "EEEE"), el(ElType.TIME, .06f, .72f, .88f, .20f, 24f, DIM, a = 0)),
                wide = listOf(el(ElType.DATE, .04f, .08f, .28f, .84f, 90f, RED, bold = true, text = "d"), el(ElType.DATE, .36f, .14f, .60f, .28f, 22f, a = 0, text = "EEEE"), el(ElType.DATE, .36f, .42f, .60f, .20f, 14f, DIM, a = 0, text = "MMMM yyyy"), el(ElType.TIME, .36f, .64f, .60f, .28f, 28f, a = 0)),
                strip = listOf(el(ElType.DATE, .03f, .05f, .20f, .90f, 60f, RED, bold = true, text = "d"), el(ElType.DATE, .26f, .10f, .40f, .80f, 18f, a = 0, text = "EEEE, MMMM"), el(ElType.TIME, .68f, .10f, .29f, .80f, 30f, a = 2))),

            tpl("clock_photo", "Photo Clock", "Clock", "Your photo with a bold clock. Add an image in Background.", solid(0xFF0F2027.toInt(), 28f).copy(bgType = BgType.IMAGE, color2 = 0xFF2C5364.toInt(), overlayAlpha = 0.25f, gradOverImage = true, textShadow = true),
                tall = listOf(el(ElType.TIME, .06f, .55f, .88f, .25f, 56f, a = 0, bold = true), el(ElType.DATE, .06f, .80f, .88f, .12f, 16f, a = 0, text = "EEEE, d MMMM")),
                wide = listOf(el(ElType.TIME, .05f, .35f, .90f, .40f, 72f, a = 0, bold = true), el(ElType.DATE, .05f, .76f, .90f, .16f, 16f, a = 0, text = "EEEE, d MMMM")),
                strip = listOf(el(ElType.TIME, .04f, .10f, .50f, .80f, 44f, a = 0, bold = true), el(ElType.DATE, .50f, .20f, .46f, .60f, 16f, a = 2, text = "EEE, d MMM"))),

            tpl("cal_month", "Month Calendar", "Calendar", "The whole month at a glance.", solid(0xFF14171C.toInt()),
                tall = listOf(el(ElType.CAL_MONTH, .02f, .02f, .96f, .96f, 12f, acc = RED)),
                large = listOf(el(ElType.CAL_MONTH, .02f, .02f, .96f, .96f, 16f, acc = RED)),
                wide = listOf(el(ElType.DATE, .03f, .10f, .30f, .50f, 64f, RED, bold = true, text = "d"), el(ElType.DATE, .03f, .62f, .30f, .20f, 18f, text = "EEEE"), el(ElType.CAL_MONTH, .38f, .02f, .60f, .96f, 12f, acc = RED)),
                strip = listOf(el(ElType.CAL_WEEK, .02f, .04f, .96f, .92f, 14f, acc = RED))),

            tpl("cal_week", "Week Overview", "Calendar", "This week with today highlighted.", grad(0xFF0F766E.toInt(), 0xFF115E59.toInt(), 120f),
                tall = listOf(el(ElType.DATE, .06f, .06f, .88f, .18f, 18f, bold = true, text = "MMMM yyyy"), el(ElType.CAL_WEEK, .03f, .30f, .94f, .60f, 12f)),
                wide = listOf(el(ElType.DATE, .05f, .05f, .90f, .25f, 18f, a = 0, bold = true, text = "EEEE, d MMMM"), el(ElType.CAL_WEEK, .03f, .35f, .94f, .60f, 14f)),
                strip = listOf(el(ElType.CAL_WEEK, .02f, .06f, .96f, .88f, 14f))),

            tpl("cal_agenda", "Agenda", "Calendar", "Your next events (asks calendar access once).", solid(0xFF18181B.toInt()),
                tall = listOf(el(ElType.DATE, .06f, .05f, .88f, .15f, 16f, a = 0, bold = true, text = "EEE, d MMM"), el(ElType.EVENTS, .06f, .24f, .88f, .70f, 12f, acc = GOLD)),
                wide = listOf(el(ElType.DATE, .04f, .06f, .30f, .40f, 20f, a = 0, bold = true, text = "EEEE"), el(ElType.DATE, .04f, .46f, .30f, .20f, 14f, DIM, a = 0, text = "d MMMM"), el(ElType.EVENTS, .38f, .08f, .58f, .84f, 13f)),
                strip = listOf(el(ElType.EVENTS, .03f, .10f, .94f, .80f, 13f))),

            tpl("weather_now", "Weather Now", "Weather", "Temperature, icon and conditions.", grad(0xFF38BDF8.toInt(), 0xFF2563EB.toInt(), 120f, 30f),
                tall = listOf(el(ElType.WEATHER_ICON, .10f, .05f, .80f, .38f), el(ElType.WEATHER_TEMP, .05f, .44f, .90f, .28f, 48f, bold = true), el(ElType.WEATHER_COND, .05f, .72f, .90f, .12f, 14f), el(ElType.WEATHER_PLACE, .05f, .85f, .90f, .10f, 12f, DIM)),
                wide = listOf(el(ElType.WEATHER_ICON, .04f, .10f, .28f, .80f), el(ElType.WEATHER_TEMP, .36f, .10f, .60f, .50f, 64f, a = 0, bold = true), el(ElType.WEATHER_COND, .36f, .60f, .60f, .16f, 16f, a = 0), el(ElType.WEATHER_PLACE, .36f, .78f, .60f, .14f, 12f, DIM, a = 0)),
                strip = listOf(el(ElType.WEATHER_ICON, .03f, .10f, .20f, .80f), el(ElType.WEATHER_TEMP, .26f, .05f, .30f, .90f, 40f, a = 0, bold = true), el(ElType.WEATHER_COND, .58f, .15f, .40f, .40f, 16f, a = 2), el(ElType.WEATHER_PLACE, .58f, .55f, .40f, .30f, 12f, DIM, a = 2))),

            tpl("weather_forecast", "Forecast", "Weather", "Now plus the days ahead.", solid(0xFF0B1220.toInt(), 28f),
                tall = listOf(el(ElType.WEATHER_TEMP, .05f, .04f, .45f, .25f, 36f, a = 0, bold = true), el(ElType.WEATHER_COND, .50f, .06f, .45f, .20f, 14f, DIM, a = 2), el(ElType.FORECAST, .04f, .35f, .92f, .60f, 12f)),
                wide = listOf(el(ElType.WEATHER_TEMP, .04f, .08f, .26f, .50f, 44f, bold = true), el(ElType.WEATHER_COND, .04f, .58f, .26f, .16f, 13f, DIM), el(ElType.WEATHER_PLACE, .04f, .76f, .26f, .14f, 11f, DIM), el(ElType.FORECAST, .34f, .06f, .64f, .88f, 12f)),
                strip = listOf(el(ElType.WEATHER_TEMP, .03f, .10f, .20f, .80f, 30f, bold = true), el(ElType.FORECAST, .26f, .06f, .72f, .88f, 12f))),

            tpl("battery_ring", "Battery Ring", "Battery", "A ring that fills as you charge.", solid(0xFF0D1117.toInt(), 28f),
                tall = listOf(el(ElType.BATTERY_RING, .12f, .06f, .76f, .62f, c = TRACK, acc = GREEN), el(ElType.BATTERY_TEXT, .12f, .06f, .76f, .62f, 30f, bold = true), el(ElType.BATTERY_STATUS, .05f, .76f, .90f, .14f, 13f, DIM)),
                wide = listOf(el(ElType.BATTERY_RING, .04f, .08f, .32f, .84f, c = TRACK, acc = GREEN), el(ElType.BATTERY_TEXT, .04f, .08f, .32f, .84f, 26f, bold = true), el(ElType.BATTERY_STATUS, .42f, .30f, .54f, .40f, 22f, a = 0)),
                strip = listOf(el(ElType.BATTERY_RING, .03f, .08f, .20f, .84f, c = TRACK, acc = GREEN), el(ElType.BATTERY_TEXT, .03f, .08f, .20f, .84f, 14f, bold = true), el(ElType.BATTERY_STATUS, .28f, .20f, .68f, .60f, 22f, a = 0))),

            tpl("battery_bar", "Battery Bar", "Battery", "Big percentage with a slim bar.", grad(0xFF111827.toInt(), 0xFF1F2937.toInt(), 120f),
                tall = listOf(el(ElType.BATTERY_TEXT, .06f, .12f, .88f, .36f, 48f, a = 0, bold = true), el(ElType.BATTERY_BAR, .06f, .55f, .88f, .10f, c = TRACK, acc = GREEN), el(ElType.BATTERY_STATUS, .06f, .72f, .88f, .15f, 13f, DIM, a = 0)),
                wide = listOf(el(ElType.BATTERY_TEXT, .05f, .10f, .40f, .55f, 56f, a = 0, bold = true), el(ElType.BATTERY_STATUS, .05f, .66f, .40f, .20f, 14f, DIM, a = 0), el(ElType.BATTERY_BAR, .50f, .40f, .45f, .20f, c = TRACK, acc = GREEN)),
                strip = listOf(el(ElType.BATTERY_TEXT, .04f, .10f, .25f, .80f, 34f, a = 0, bold = true), el(ElType.BATTERY_BAR, .34f, .38f, .38f, .24f, c = TRACK, acc = GREEN), el(ElType.BATTERY_STATUS, .76f, .20f, .20f, .60f, 12f, DIM, a = 2))),

            tpl("note_sticky", "Sticky Note", "Notes", "Tap the widget to edit the text.", solid(0xFFFDE68A.toInt(), 16f).copy(note = "Tap this note to edit it."),
                tall = listOf(el(ElType.NOTE, .04f, .04f, .92f, .92f, 16f, 0xFF3B2F00.toInt(), a = 0, font = "medium")),
                wide = listOf(el(ElType.NOTE, .04f, .06f, .92f, .88f, 18f, 0xFF3B2F00.toInt(), a = 0, font = "medium"))),

            tpl("note_reminders", "Quick Reminders", "Notes", "A titled checklist-style note.", solid(0xFF1E293B.toInt()).copy(note = "• Buy milk\n• Call mom\n• Book dentist"),
                tall = listOf(el(ElType.TEXT, .06f, .05f, .88f, .15f, 16f, GOLD, a = 0, bold = true, text = "Reminders"), el(ElType.NOTE, .06f, .22f, .88f, .72f, 14f, a = 0)),
                wide = listOf(el(ElType.TEXT, .04f, .06f, .92f, .18f, 14f, GOLD, a = 0, bold = true, text = "Reminders"), el(ElType.NOTE, .04f, .26f, .92f, .68f, 14f, a = 0)),
                strip = listOf(el(ElType.NOTE, .04f, .10f, .92f, .80f, 14f, a = 0))),

            tpl("system_info", "Device Info", "System", "Time, date, battery and device details.", grad(0xFF1F1C2C.toInt(), 0xFF4B4A67.toInt(), 150f),
                tall = listOf(el(ElType.TIME, .06f, .04f, .88f, .22f, 34f, a = 0, bold = true), el(ElType.DATE, .06f, .27f, .88f, .10f, 13f, DIM, a = 0, text = "EEEE, d MMM"), el(ElType.BATTERY_BAR, .06f, .42f, .88f, .05f, c = TRACK, acc = GREEN), el(ElType.DEVICE_INFO, .06f, .52f, .88f, .42f, 12f, a = 0)),
                wide = listOf(el(ElType.TIME, .04f, .08f, .40f, .40f, 40f, a = 0, bold = true), el(ElType.DATE, .04f, .50f, .40f, .14f, 14f, DIM, a = 0, text = "EEE, d MMM"), el(ElType.BATTERY_TEXT, .04f, .68f, .40f, .22f, 18f, GREEN, a = 0), el(ElType.DEVICE_INFO, .50f, .08f, .46f, .84f, 13f, a = 0)),
                strip = listOf(el(ElType.TIME, .03f, .10f, .30f, .80f, 30f, a = 0, bold = true), el(ElType.BATTERY_TEXT, .70f, .10f, .27f, .80f, 22f, GREEN, a = 2))),

            tpl("custom_everything", "Everything", "Custom", "Time, date, weather and battery in one.", grad(0xFF4F46E5.toInt(), 0xFF9333EA.toInt(), 135f, 30f),
                tall = listOf(el(ElType.TIME, .05f, .04f, .90f, .28f, 42f, bold = true), el(ElType.DATE, .05f, .33f, .90f, .10f, 14f, DIM, text = "EEEE, d MMM"), el(ElType.WEATHER_ICON, .05f, .50f, .30f, .24f), el(ElType.WEATHER_TEMP, .38f, .50f, .57f, .24f, 30f, a = 0, bold = true), el(ElType.BATTERY_TEXT, .05f, .78f, .90f, .08f, 12f, DIM, a = 2), el(ElType.BATTERY_BAR, .05f, .88f, .90f, .04f, c = TRACK, acc = GREEN)),
                wide = listOf(el(ElType.TIME, .04f, .10f, .46f, .50f, 48f, a = 0, bold = true), el(ElType.DATE, .04f, .62f, .46f, .18f, 14f, DIM, a = 0, text = "EEEE, d MMM"), el(ElType.WEATHER_ICON, .56f, .10f, .18f, .50f), el(ElType.WEATHER_TEMP, .76f, .10f, .20f, .50f, 28f, a = 0, bold = true), el(ElType.BATTERY_BAR, .56f, .76f, .40f, .08f, c = TRACK, acc = GREEN)),
                strip = listOf(el(ElType.TIME, .03f, .08f, .30f, .84f, 34f, a = 0, bold = true), el(ElType.WEATHER_TEMP, .40f, .10f, .25f, .80f, 26f), el(ElType.BATTERY_TEXT, .72f, .10f, .25f, .80f, 20f, a = 2))),

            tpl("blank", "Blank Canvas", "Custom", "Start empty and add your own elements.", solid(0xFF1F2937.toInt()),
                tall = listOf(el(ElType.TEXT, .10f, .35f, .80f, .30f, 28f, text = "Hello Widget Studio")),
                wide = listOf(el(ElType.TEXT, .10f, .25f, .80f, .50f, 32f, text = "Hello Widget Studio")))
        )
    }

    fun byId(id: String): Tpl? = all.firstOrNull { it.id == id }

    fun create(t: Tpl): WidgetDesign = t.base.copy(id = UUID.randomUUID().toString(), createdAt = System.currentTimeMillis())

    fun resetLayout(d: WidgetDesign, c: SizeClass): WidgetDesign =
        byId(d.templateId)?.let { d.withLayout(c, it.base.layout(c)) } ?: d

    fun defaultElement(t: ElType): Element = when (t) {
        ElType.TIME -> el(t, .1f, .1f, .8f, .3f, 40f)
        ElType.HOURS, ElType.MINUTES -> el(t, .1f, .1f, .8f, .4f, 80f, bold = true)
        ElType.DATE -> el(t, .1f, .5f, .8f, .15f, 16f, text = "EEEE, d MMMM")
        ElType.TEXT -> el(t, .1f, .4f, .8f, .2f, 20f, text = "Your text")
        ElType.NOTE -> el(t, .05f, .05f, .9f, .9f, 16f, a = 0)
        ElType.CAL_MONTH -> el(t, .05f, .05f, .9f, .9f, 12f, acc = RED)
        ElType.CAL_WEEK -> el(t, .05f, .3f, .9f, .4f, 12f, acc = RED)
        ElType.EVENTS -> el(t, .05f, .1f, .9f, .8f, 12f)
        ElType.WEATHER_ICON -> el(t, .1f, .1f, .3f, .3f)
        ElType.WEATHER_TEMP -> el(t, .45f, .1f, .45f, .3f, 36f, bold = true)
        ElType.WEATHER_COND -> el(t, .1f, .5f, .8f, .12f, 14f)
        ElType.WEATHER_PLACE -> el(t, .1f, .65f, .8f, .1f, 12f, DIM)
        ElType.FORECAST -> el(t, .05f, .4f, .9f, .5f, 12f)
        ElType.BATTERY_TEXT -> el(t, .1f, .1f, .5f, .2f, 24f, bold = true)
        ElType.BATTERY_STATUS -> el(t, .1f, .3f, .8f, .1f, 12f, DIM)
        ElType.BATTERY_BAR -> el(t, .1f, .8f, .8f, .08f, c = TRACK, acc = GREEN)
        ElType.BATTERY_RING -> el(t, .3f, .1f, .4f, .5f, c = TRACK, acc = GREEN)
        ElType.DEVICE_INFO -> el(t, .05f, .1f, .9f, .8f, 13f, a = 0)
        ElType.ICON -> el(t, .4f, .3f, .2f, .3f, text = "star", acc = GOLD)
        ElType.IMAGE -> el(t, .1f, .1f, .4f, .5f, flag = 12)
        ElType.SHAPE -> el(t, .1f, .1f, .8f, .8f, c = 0x33FFFFFF, flag = 16)
    }

    fun placeholder(): WidgetDesign = solid(0xFF1F2937.toInt()).copy(
        name = "Placeholder", layouts = SizeClass.values().associateWith {
            listOf(el(ElType.TEXT, .06f, .2f, .88f, .6f, 16f, DIM, text = "Tap to choose a design"))
        }
    )
}
