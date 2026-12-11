package com.widgetstudio.app.model

import java.util.UUID

object Templates {
    data class Tpl(
        val id: String, val name: String, val category: String, val description: String,
        val base: WidgetDesign, val tags: List<String> = emptyList()
    )

    val categories = listOf("Minimal", "Modern", "Aesthetic", "Photography", "Clock", "Calendar", "Weather", "Battery", "Productivity", "Custom")

    /** Extra categories a template also shows up under in the filter. */
    private val extraTags = mapOf(
        "clock_minimal" to listOf("Clock"), "clock_bigtype" to listOf("Clock"), "clock_photo" to listOf("Clock"),
        "mono_light" to listOf("Clock"), "mono_date" to listOf("Calendar"), "glass_dash" to listOf("Clock", "Weather", "Battery"),
        "stack_gradient" to listOf("Clock"), "sunset_soft" to listOf("Clock"), "lavender_quote" to listOf("Productivity"),
        "cozy_mono" to listOf("Clock", "Battery"), "photo_date" to listOf("Calendar"), "photo_weather" to listOf("Weather"),
        "polaroid" to listOf("Clock"), "cal_agenda" to listOf("Calendar"), "day_planner" to listOf("Calendar", "Clock"),
        "system_info" to listOf("Battery", "Clock"), "note_sticky" to listOf("Aesthetic"), "custom_everything" to listOf("Modern", "Weather", "Battery")
    )

    private val INK = 0xFF111827.toInt()
    private val GRAYT = 0xFF6B7280.toInt()
    private val GLASS = 0x1AFFFFFF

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
        tags = extraTags[id].orEmpty(),
        base = style.copy(
            name = name, category = cat, templateId = id,
            layouts = mapOf(SizeClass.SMALL to tall, SizeClass.LARGE to large, SizeClass.MEDIUM to wide, SizeClass.WIDE to strip)
        )
    )

    private fun solid(c: Int, r: Float = 24f) = WidgetDesign(bgType = BgType.SOLID, color1 = c, cornerDp = r)
    private fun grad(a: Int, b: Int, ang: Float = 135f, r: Float = 24f) =
        WidgetDesign(bgType = BgType.GRADIENT, color1 = a, color2 = b, gradAngle = ang, cornerDp = r)

    val all: List<Tpl> by lazy {
        listOf(
            tpl("clock_minimal", "Minimal Clock", "Minimal", "Thin digits and a quiet date line.", solid(0xFF0E0F12.toInt(), 28f),
                tall = listOf(el(ElType.TIME, .04f, .22f, .92f, .34f, 46f, font = "light"), el(ElType.DATE, .04f, .58f, .92f, .16f, 14f, DIM, text = "EEE, d MMM")),
                large = listOf(el(ElType.TIME, .04f, .30f, .92f, .20f, 80f, font = "light"), el(ElType.DATE, .04f, .52f, .92f, .08f, 20f, DIM, text = "EEEE, d MMMM")),
                wide = listOf(el(ElType.TIME, .05f, .12f, .90f, .56f, 72f, font = "light"), el(ElType.DATE, .05f, .70f, .90f, .18f, 16f, DIM, text = "EEEE, d MMMM")),
                strip = listOf(el(ElType.TIME, .04f, .08f, .46f, .84f, 44f, a = 0, font = "light"), el(ElType.DATE, .50f, .20f, .46f, .60f, 16f, DIM, a = 2, text = "EEE, d MMM"))),

            tpl("clock_bigtype", "Big Type", "Modern", "Giant stacked hours and minutes.", grad(0xFF6D28D9.toInt(), 0xFF2563EB.toInt(), 135f, 30f),
                tall = listOf(el(ElType.HOURS, .05f, .02f, .90f, .50f, 90f, font = "condensed", bold = true), el(ElType.MINUTES, .05f, .48f, .90f, .50f, 90f, 0xFFFFD166.toInt(), font = "condensed", bold = true)),
                large = listOf(el(ElType.HOURS, .05f, .04f, .90f, .40f, 130f, font = "condensed", bold = true), el(ElType.MINUTES, .05f, .42f, .90f, .40f, 130f, 0xFFFFD166.toInt(), font = "condensed", bold = true), el(ElType.DATE, .05f, .86f, .90f, .08f, 20f, DIM, text = "EEEE, d MMMM")),
                wide = listOf(el(ElType.HOURS, .02f, .05f, .46f, .90f, 110f, a = 2, font = "condensed", bold = true), el(ElType.MINUTES, .52f, .05f, .46f, .90f, 110f, 0xFFFFD166.toInt(), a = 0, font = "condensed", bold = true)),
                strip = listOf(el(ElType.HOURS, .05f, .05f, .43f, .90f, 60f, a = 2, font = "condensed", bold = true), el(ElType.MINUTES, .52f, .05f, .43f, .90f, 60f, 0xFFFFD166.toInt(), a = 0, font = "condensed", bold = true))),

            tpl("clock_datetime", "Date & Time", "Clock", "Big day number with weekday and time.", solid(0xFF1B1B2F.toInt(), 28f),
                tall = listOf(el(ElType.DATE, .06f, .06f, .88f, .48f, 90f, RED, a = 0, bold = true, text = "d"), el(ElType.DATE, .06f, .55f, .88f, .15f, 20f, a = 0, text = "EEEE"), el(ElType.TIME, .06f, .72f, .88f, .20f, 24f, DIM, a = 0)),
                wide = listOf(el(ElType.DATE, .04f, .08f, .28f, .84f, 90f, RED, bold = true, text = "d"), el(ElType.DATE, .36f, .14f, .60f, .28f, 22f, a = 0, text = "EEEE"), el(ElType.DATE, .36f, .42f, .60f, .20f, 14f, DIM, a = 0, text = "MMMM yyyy"), el(ElType.TIME, .36f, .64f, .60f, .28f, 28f, a = 0)),
                strip = listOf(el(ElType.DATE, .03f, .05f, .20f, .90f, 60f, RED, bold = true, text = "d"), el(ElType.DATE, .26f, .10f, .40f, .80f, 18f, a = 0, text = "EEEE, MMMM"), el(ElType.TIME, .68f, .10f, .29f, .80f, 30f, a = 2))),

            tpl("clock_photo", "Photo Clock", "Photography", "Your photo with a bold clock. Add an image in Background.", solid(0xFF0F2027.toInt(), 28f).copy(bgType = BgType.IMAGE, color2 = 0xFF2C5364.toInt(), overlayAlpha = 0.25f, gradOverImage = true, textShadow = true),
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

            tpl("cal_agenda", "Agenda", "Productivity", "Your next events (asks calendar access once).", solid(0xFF18181B.toInt()),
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

            tpl("note_sticky", "Sticky Note", "Productivity", "Tap the widget to edit the text.", solid(0xFFFDE68A.toInt(), 16f).copy(note = "Tap this note to edit it."),
                tall = listOf(el(ElType.NOTE, .04f, .04f, .92f, .92f, 16f, 0xFF3B2F00.toInt(), a = 0, font = "medium")),
                wide = listOf(el(ElType.NOTE, .04f, .06f, .92f, .88f, 18f, 0xFF3B2F00.toInt(), a = 0, font = "medium"))),

            tpl("note_reminders", "Quick Reminders", "Productivity", "A titled checklist-style note.", solid(0xFF1E293B.toInt()).copy(note = "• Buy milk\n• Call mom\n• Book dentist"),
                tall = listOf(el(ElType.TEXT, .06f, .05f, .88f, .15f, 16f, GOLD, a = 0, bold = true, text = "Reminders"), el(ElType.NOTE, .06f, .22f, .88f, .72f, 14f, a = 0)),
                wide = listOf(el(ElType.TEXT, .04f, .06f, .92f, .18f, 14f, GOLD, a = 0, bold = true, text = "Reminders"), el(ElType.NOTE, .04f, .26f, .92f, .68f, 14f, a = 0)),
                strip = listOf(el(ElType.NOTE, .04f, .10f, .92f, .80f, 14f, a = 0))),

            tpl("system_info", "Device Info", "Productivity", "Time, date, battery and device details.", grad(0xFF1F1C2C.toInt(), 0xFF4B4A67.toInt(), 150f),
                tall = listOf(el(ElType.TIME, .06f, .04f, .88f, .22f, 34f, a = 0, bold = true), el(ElType.DATE, .06f, .27f, .88f, .10f, 13f, DIM, a = 0, text = "EEEE, d MMM"), el(ElType.BATTERY_BAR, .06f, .42f, .88f, .05f, c = TRACK, acc = GREEN), el(ElType.DEVICE_INFO, .06f, .52f, .88f, .42f, 12f, a = 0)),
                wide = listOf(el(ElType.TIME, .04f, .08f, .40f, .40f, 40f, a = 0, bold = true), el(ElType.DATE, .04f, .50f, .40f, .14f, 14f, DIM, a = 0, text = "EEE, d MMM"), el(ElType.BATTERY_TEXT, .04f, .68f, .40f, .22f, 18f, GREEN, a = 0), el(ElType.DEVICE_INFO, .50f, .08f, .46f, .84f, 13f, a = 0)),
                strip = listOf(el(ElType.TIME, .03f, .10f, .30f, .80f, 30f, a = 0, bold = true), el(ElType.BATTERY_TEXT, .70f, .10f, .27f, .80f, 22f, GREEN, a = 2))),

            tpl("custom_everything", "Everything", "Custom", "Time, date, weather and battery in one.", grad(0xFF4F46E5.toInt(), 0xFF9333EA.toInt(), 135f, 30f),
                tall = listOf(el(ElType.TIME, .05f, .04f, .90f, .28f, 42f, bold = true), el(ElType.DATE, .05f, .33f, .90f, .10f, 14f, DIM, text = "EEEE, d MMM"), el(ElType.WEATHER_ICON, .05f, .50f, .30f, .24f), el(ElType.WEATHER_TEMP, .38f, .50f, .57f, .24f, 30f, a = 0, bold = true), el(ElType.BATTERY_TEXT, .05f, .78f, .90f, .08f, 12f, DIM, a = 2), el(ElType.BATTERY_BAR, .05f, .88f, .90f, .04f, c = TRACK, acc = GREEN)),
                wide = listOf(el(ElType.TIME, .04f, .10f, .46f, .50f, 48f, a = 0, bold = true), el(ElType.DATE, .04f, .62f, .46f, .18f, 14f, DIM, a = 0, text = "EEEE, d MMM"), el(ElType.WEATHER_ICON, .56f, .10f, .18f, .50f), el(ElType.WEATHER_TEMP, .76f, .10f, .20f, .50f, 28f, a = 0, bold = true), el(ElType.BATTERY_BAR, .56f, .76f, .40f, .08f, c = TRACK, acc = GREEN)),
                strip = listOf(el(ElType.TIME, .03f, .08f, .30f, .84f, 34f, a = 0, bold = true), el(ElType.WEATHER_TEMP, .40f, .10f, .25f, .80f, 26f), el(ElType.BATTERY_TEXT, .72f, .10f, .25f, .80f, 20f, a = 2))),

            tpl("mono_light", "Mono Light", "Minimal", "Hairline type on warm white.", solid(0xFFF5F5F2.toInt(), 22f),
                tall = listOf(
                    el(ElType.TIME, .08f, .16f, .84f, .34f, 54f, c = INK, a = 0, font = "thin"),
                    el(ElType.SHAPE, .08f, .54f, .16f, .012f, c = INK),
                    el(ElType.DATE, .08f, .60f, .84f, .12f, 13f, c = GRAYT, a = 0, text = "EEEE d MMMM")),
                wide = listOf(
                    el(ElType.TIME, .06f, .15f, .50f, .70f, 72f, c = INK, a = 0, font = "thin"),
                    el(ElType.SHAPE, .60f, .18f, .004f, .64f, c = INK),
                    el(ElType.DATE, .66f, .10f, .30f, .48f, 48f, c = INK, a = 0, font = "light", text = "d"),
                    el(ElType.DATE, .66f, .58f, .30f, .26f, 18f, c = GRAYT, a = 0, text = "MMMM")),
                strip = listOf(
                    el(ElType.TIME, .04f, .10f, .40f, .80f, 40f, c = INK, a = 0, font = "thin"),
                    el(ElType.DATE, .50f, .10f, .46f, .80f, 14f, c = GRAYT, a = 2, text = "EEE d MMM"))),

            tpl("mono_date", "Quiet Date", "Minimal", "One huge day number, nothing else.", solid(0xFFECE9E2.toInt(), 22f),
                tall = listOf(
                    el(ElType.DATE, .05f, .04f, .90f, .60f, 120f, c = INK, a = 0, font = "light", text = "d"),
                    el(ElType.DATE, .08f, .66f, .84f, .12f, 18f, c = INK, a = 0, text = "EEEE"),
                    el(ElType.DATE, .08f, .78f, .84f, .10f, 14f, c = GRAYT, a = 0, text = "MMMM")),
                wide = listOf(
                    el(ElType.DATE, .05f, .04f, .40f, .92f, 110f, c = INK, a = 0, font = "light", text = "d"),
                    el(ElType.DATE, .50f, .26f, .45f, .22f, 24f, c = INK, a = 0, text = "EEEE"),
                    el(ElType.DATE, .50f, .50f, .45f, .18f, 14f, c = GRAYT, a = 0, text = "MMMM yyyy")),
                strip = listOf(
                    el(ElType.DATE, .03f, .05f, .20f, .90f, 50f, c = INK, a = 0, font = "light", text = "d"),
                    el(ElType.DATE, .26f, .10f, .70f, .80f, 18f, c = INK, a = 0, text = "EEEE, d MMMM"))),

            tpl("glass_dash", "Glass Dashboard", "Modern", "Frosted cards for time, weather and battery.", grad(0xFF0F172A.toInt(), 0xFF312E81.toInt(), 135f, 28f),
                tall = listOf(
                    el(ElType.SHAPE, .02f, .02f, .96f, .46f, c = GLASS, flag = 20),
                    el(ElType.TIME, .08f, .06f, .84f, .26f, 40f, bold = true),
                    el(ElType.DATE, .08f, .32f, .84f, .10f, 13f, c = DIM, text = "EEE d MMM"),
                    el(ElType.SHAPE, .02f, .52f, .46f, .46f, c = GLASS, flag = 20),
                    el(ElType.WEATHER_TEMP, .04f, .60f, .42f, .22f, 26f, bold = true),
                    el(ElType.WEATHER_ICON, .12f, .80f, .26f, .14f),
                    el(ElType.SHAPE, .52f, .52f, .46f, .46f, c = GLASS, flag = 20),
                    el(ElType.BATTERY_RING, .58f, .58f, .34f, .34f, c = TRACK, acc = GREEN),
                    el(ElType.BATTERY_TEXT, .58f, .58f, .34f, .34f, 14f, bold = true)),
                wide = listOf(
                    el(ElType.SHAPE, .02f, .06f, .46f, .88f, c = GLASS, flag = 20),
                    el(ElType.TIME, .05f, .14f, .40f, .48f, 52f, bold = true),
                    el(ElType.DATE, .05f, .64f, .40f, .20f, 14f, c = DIM, text = "EEEE d MMM"),
                    el(ElType.SHAPE, .51f, .06f, .22f, .88f, c = GLASS, flag = 20),
                    el(ElType.WEATHER_ICON, .53f, .12f, .18f, .44f),
                    el(ElType.WEATHER_TEMP, .53f, .58f, .18f, .28f, 22f, bold = true),
                    el(ElType.SHAPE, .76f, .06f, .22f, .88f, c = GLASS, flag = 20),
                    el(ElType.BATTERY_RING, .79f, .14f, .16f, .52f, c = TRACK, acc = GREEN),
                    el(ElType.BATTERY_TEXT, .79f, .14f, .16f, .52f, 12f, bold = true)),
                strip = listOf(
                    el(ElType.SHAPE, .02f, .08f, .96f, .84f, c = GLASS, flag = 18),
                    el(ElType.TIME, .05f, .16f, .30f, .68f, 34f, a = 0, bold = true),
                    el(ElType.WEATHER_TEMP, .42f, .16f, .22f, .68f, 24f),
                    el(ElType.BATTERY_TEXT, .70f, .16f, .25f, .68f, 20f, c = GREEN, a = 2))),

            tpl("stack_gradient", "Gradient Stack", "Modern", "Chunky hours over soft minutes.", grad(0xFFFF512F.toInt(), 0xFFDD2476.toInt(), 135f, 32f),
                tall = listOf(
                    el(ElType.HOURS, .05f, .02f, .90f, .40f, 100f, a = 0, font = "condensed", bold = true),
                    el(ElType.MINUTES, .05f, .38f, .90f, .40f, 100f, c = 0x80FFFFFF.toInt(), a = 0, font = "condensed", bold = true),
                    el(ElType.DATE, .06f, .82f, .88f, .10f, 14f, a = 0, text = "EEE d MMM")),
                wide = listOf(
                    el(ElType.HOURS, .04f, .05f, .30f, .90f, 110f, a = 2, font = "condensed", bold = true),
                    el(ElType.MINUTES, .36f, .05f, .30f, .90f, 110f, c = 0x80FFFFFF.toInt(), a = 0, font = "condensed", bold = true),
                    el(ElType.DATE, .70f, .20f, .27f, .30f, 18f, a = 2, text = "EEEE"),
                    el(ElType.BATTERY_TEXT, .70f, .52f, .27f, .26f, 16f, c = DIM, a = 2)),
                strip = listOf(
                    el(ElType.HOURS, .03f, .05f, .24f, .90f, 60f, a = 2, font = "condensed", bold = true),
                    el(ElType.MINUTES, .29f, .05f, .24f, .90f, 60f, c = 0x80FFFFFF.toInt(), a = 0, font = "condensed", bold = true),
                    el(ElType.DATE, .58f, .10f, .38f, .80f, 16f, a = 2, text = "EEE d MMM"))),

            tpl("sunset_soft", "Sunset Soft", "Aesthetic", "Peach gradient with a gentle serif.", grad(0xFFFFC6A8.toInt(), 0xFFFF8FA3.toInt(), 120f, 34f),
                tall = listOf(
                    el(ElType.TIME, .06f, .18f, .88f, .32f, 50f, c = 0xFF4A2C2A.toInt(), a = 0, font = "serif"),
                    el(ElType.SHAPE, .06f, .54f, .14f, .012f, c = 0xFF4A2C2A.toInt()),
                    el(ElType.DATE, .06f, .60f, .88f, .12f, 15f, c = 0xFF4A2C2A.toInt(), a = 0, font = "serif", text = "EEEE, d MMMM")),
                wide = listOf(
                    el(ElType.TIME, .06f, .10f, .55f, .58f, 70f, c = 0xFF4A2C2A.toInt(), a = 0, font = "serif"),
                    el(ElType.DATE, .06f, .72f, .60f, .18f, 16f, c = 0xFF4A2C2A.toInt(), a = 0, font = "serif", text = "EEEE, d MMMM"),
                    el(ElType.WEATHER_TEMP, .66f, .12f, .28f, .40f, 36f, c = 0xFF4A2C2A.toInt(), a = 2, font = "serif"),
                    el(ElType.WEATHER_COND, .62f, .56f, .32f, .16f, 13f, c = 0xFF4A2C2A.toInt(), a = 2, font = "serif")),
                strip = listOf(
                    el(ElType.TIME, .04f, .10f, .40f, .80f, 40f, c = 0xFF4A2C2A.toInt(), a = 0, font = "serif"),
                    el(ElType.DATE, .48f, .10f, .48f, .80f, 14f, c = 0xFF4A2C2A.toInt(), a = 2, font = "serif", text = "EEEE d MMMM"))),

            tpl("lavender_quote", "Lavender Quote", "Aesthetic", "A line you love. Tap the widget to change it.", grad(0xFFE0C3FC.toInt(), 0xFF8EC5FC.toInt(), 135f, 30f).copy(note = "Make today beautiful."),
                tall = listOf(
                    el(ElType.NOTE, .10f, .10f, .80f, .62f, 20f, c = 0xFF3B2F5C.toInt(), a = 1, font = "serif"),
                    el(ElType.DATE, .10f, .78f, .80f, .12f, 12f, c = 0xFF3B2F5C.toInt(), a = 1, text = "EEEE d MMMM")),
                wide = listOf(
                    el(ElType.NOTE, .06f, .10f, .88f, .55f, 22f, c = 0xFF3B2F5C.toInt(), a = 1, font = "serif"),
                    el(ElType.DATE, .06f, .72f, .88f, .18f, 13f, c = 0xFF3B2F5C.toInt(), a = 1, text = "EEEE d MMMM")),
                strip = listOf(
                    el(ElType.NOTE, .04f, .10f, .62f, .80f, 16f, c = 0xFF3B2F5C.toInt(), a = 0, font = "serif"),
                    el(ElType.DATE, .70f, .10f, .26f, .80f, 12f, c = 0xFF3B2F5C.toInt(), a = 2, text = "d MMM"))),

            tpl("cozy_mono", "Cozy Terminal", "Aesthetic", "Warm monospace for a retro feel.", solid(0xFF2B2118.toInt(), 20f),
                tall = listOf(
                    el(ElType.DATE, .08f, .08f, .84f, .12f, 14f, c = 0xFF9C8B6E.toInt(), a = 0, font = "mono", text = "yyyy-MM-dd"),
                    el(ElType.TIME, .08f, .22f, .84f, .32f, 40f, c = 0xFFE8D5B5.toInt(), a = 0, font = "mono", bold = true),
                    el(ElType.BATTERY_TEXT, .08f, .60f, .84f, .12f, 14f, c = 0xFFE8D5B5.toInt(), a = 0, font = "mono"),
                    el(ElType.BATTERY_BAR, .08f, .78f, .84f, .05f, c = 0x33E8D5B5, acc = 0xFFE8B96A.toInt())),
                wide = listOf(
                    el(ElType.DATE, .05f, .10f, .50f, .18f, 14f, c = 0xFF9C8B6E.toInt(), a = 0, font = "mono", text = "yyyy-MM-dd"),
                    el(ElType.TIME, .05f, .30f, .55f, .46f, 56f, c = 0xFFE8D5B5.toInt(), a = 0, font = "mono", bold = true),
                    el(ElType.BATTERY_TEXT, .66f, .20f, .30f, .20f, 16f, c = 0xFFE8D5B5.toInt(), a = 2, font = "mono"),
                    el(ElType.BATTERY_BAR, .66f, .48f, .30f, .08f, c = 0x33E8D5B5, acc = 0xFFE8B96A.toInt())),
                strip = listOf(
                    el(ElType.TIME, .04f, .10f, .40f, .80f, 36f, c = 0xFFE8D5B5.toInt(), a = 0, font = "mono", bold = true),
                    el(ElType.DATE, .50f, .10f, .46f, .80f, 13f, c = 0xFF9C8B6E.toInt(), a = 2, font = "mono", text = "yyyy-MM-dd"))),

            tpl("photo_date", "Photo Date", "Photography", "Your photo, a big date. Add a photo under Background.", solid(0xFF3A6073.toInt(), 28f).copy(bgType = BgType.IMAGE, color2 = 0xFF16222A.toInt(), gradAngle = 90f, overlayAlpha = 0.22f, textShadow = true),
                tall = listOf(
                    el(ElType.DATE, .06f, .42f, .60f, .32f, 80f, a = 0, bold = true, text = "d"),
                    el(ElType.DATE, .06f, .74f, .88f, .10f, 16f, a = 0, text = "EEEE"),
                    el(ElType.DATE, .06f, .84f, .88f, .08f, 12f, c = DIM, a = 0, text = "MMMM yyyy")),
                wide = listOf(
                    el(ElType.DATE, .04f, .08f, .30f, .84f, 90f, a = 0, bold = true, text = "d"),
                    el(ElType.DATE, .36f, .40f, .60f, .20f, 22f, a = 0, text = "EEEE"),
                    el(ElType.DATE, .36f, .62f, .60f, .15f, 14f, c = DIM, a = 0, text = "MMMM yyyy")),
                strip = listOf(
                    el(ElType.DATE, .04f, .10f, .92f, .80f, 22f, a = 0, text = "EEEE d MMMM"))),

            tpl("photo_weather", "Photo Weather", "Photography", "Temperature over your favourite view.", solid(0xFF4CA1AF.toInt(), 28f).copy(bgType = BgType.IMAGE, color2 = 0xFF2C3E50.toInt(), gradAngle = 120f, overlayAlpha = 0.18f, textShadow = true),
                tall = listOf(
                    el(ElType.WEATHER_ICON, .62f, .06f, .32f, .26f),
                    el(ElType.WEATHER_TEMP, .06f, .52f, .60f, .28f, 56f, a = 0, bold = true),
                    el(ElType.WEATHER_COND, .06f, .80f, .88f, .10f, 15f, a = 0)),
                wide = listOf(
                    el(ElType.WEATHER_ICON, .04f, .10f, .22f, .80f),
                    el(ElType.WEATHER_TEMP, .30f, .14f, .40f, .56f, 70f, a = 0, bold = true),
                    el(ElType.WEATHER_COND, .30f, .72f, .66f, .16f, 16f, a = 0),
                    el(ElType.WEATHER_PLACE, .70f, .14f, .26f, .20f, 12f, c = DIM, a = 2)),
                strip = listOf(
                    el(ElType.WEATHER_TEMP, .04f, .08f, .30f, .84f, 44f, a = 0, bold = true),
                    el(ElType.WEATHER_COND, .38f, .10f, .58f, .80f, 18f, a = 2))),

            tpl("polaroid", "Polaroid", "Photography", "A framed photo with a handwritten date.", solid(0xFFF8F5EE.toInt(), 16f).copy(paddingDp = 10f),
                tall = listOf(
                    el(ElType.IMAGE, .02f, .02f, .96f, .72f, flag = 6),
                    el(ElType.DATE, .04f, .78f, .92f, .16f, 20f, c = 0xFF3B3B3B.toInt(), font = "cursive", text = "d MMM yyyy")),
                wide = listOf(
                    el(ElType.IMAGE, .02f, .04f, .52f, .92f, flag = 6),
                    el(ElType.DATE, .58f, .16f, .38f, .34f, 26f, c = 0xFF3B3B3B.toInt(), a = 0, font = "cursive", text = "d MMM yyyy"),
                    el(ElType.TIME, .58f, .54f, .38f, .30f, 22f, c = GRAYT, a = 0)),
                strip = listOf(
                    el(ElType.IMAGE, .01f, .06f, .30f, .88f, flag = 6),
                    el(ElType.DATE, .36f, .10f, .60f, .80f, 20f, c = 0xFF3B3B3B.toInt(), a = 0, font = "cursive", text = "EEEE d MMM"))),

            tpl("focus_todo", "Focus List", "Productivity", "Today's priorities. Tap the widget to edit.", solid(0xFF111827.toInt(), 24f).copy(note = "- Design review\n- Reply to emails\n- Workout"),
                tall = listOf(
                    el(ElType.TEXT, .06f, .05f, .88f, .13f, 18f, c = GREEN, a = 0, bold = true, text = "Today"),
                    el(ElType.DATE, .06f, .18f, .88f, .08f, 12f, c = DIM, a = 0, text = "EEE d MMM"),
                    el(ElType.NOTE, .06f, .30f, .88f, .64f, 14f, a = 0)),
                wide = listOf(
                    el(ElType.TEXT, .04f, .08f, .30f, .26f, 20f, c = GREEN, a = 0, bold = true, text = "Today"),
                    el(ElType.DATE, .04f, .36f, .30f, .18f, 13f, c = DIM, a = 0, text = "EEE d MMM"),
                    el(ElType.NOTE, .38f, .08f, .58f, .84f, 14f, a = 0)),
                strip = listOf(
                    el(ElType.NOTE, .04f, .10f, .92f, .80f, 14f, a = 0))),

            tpl("day_planner", "Day Planner", "Productivity", "Time, date and your next events.", grad(0xFF0F2027.toInt(), 0xFF2C5364.toInt(), 150f, 24f),
                tall = listOf(
                    el(ElType.TIME, .06f, .04f, .88f, .20f, 30f, a = 0, bold = true),
                    el(ElType.DATE, .06f, .24f, .88f, .09f, 12f, c = DIM, a = 0, text = "EEEE d MMMM"),
                    el(ElType.EVENTS, .06f, .38f, .88f, .56f, 12f)),
                wide = listOf(
                    el(ElType.TIME, .04f, .10f, .30f, .42f, 40f, a = 0, bold = true),
                    el(ElType.DATE, .04f, .56f, .30f, .20f, 13f, c = DIM, a = 0, text = "EEEE d MMM"),
                    el(ElType.EVENTS, .38f, .08f, .58f, .84f, 13f)),
                strip = listOf(
                    el(ElType.EVENTS, .03f, .10f, .94f, .80f, 13f))),

            tpl("blank", "Blank Canvas", "Custom", "Start empty and add your own elements.", solid(0xFF1F2937.toInt()),
                tall = listOf(el(ElType.TEXT, .10f, .35f, .80f, .30f, 28f, text = "Hello Easy Widget")),
                wide = listOf(el(ElType.TEXT, .10f, .25f, .80f, .50f, 32f, text = "Hello Easy Widget")))
        )
    }

    fun byId(id: String): Tpl? = all.firstOrNull { it.id == id }

    fun create(t: Tpl): WidgetDesign = t.base.copy(id = UUID.randomUUID().toString(), createdAt = System.currentTimeMillis())

    /** What the + button creates: a plain black widget with nothing on it. The user adds a photo or elements. */
    fun newBlank(): WidgetDesign = WidgetDesign(
        name = "My widget", category = "Custom", templateId = "empty",
        bgType = BgType.SOLID, color1 = 0xFF000000.toInt(), cornerDp = 24f, layouts = emptyMap()
    )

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
