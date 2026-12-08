package com.widgetstudio.app.data

import android.Manifest
import android.app.ActivityManager
import android.content.ContentUris
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.os.BatteryManager
import android.os.Build
import android.os.Environment
import android.os.StatFs
import android.provider.CalendarContract
import com.widgetstudio.app.model.ElType
import com.widgetstudio.app.model.WidgetDesign
import java.util.Locale

data class CalEvent(val title: String, val begin: Long, val allDay: Boolean)

data class WidgetData(
    val now: Long,
    val batteryPct: Int,
    val charging: Boolean,
    val full: Boolean,
    val weather: Weather?,
    val events: List<CalEvent>?,   // null = no calendar permission
    val model: String,
    val android: String,
    val freeStorage: String,
    val ram: String
)

object DataCollector {
    fun collect(ctx: Context, d: WidgetDesign, preview: Boolean = false, now: Long = System.currentTimeMillis()): WidgetData {
        val bi = ctx.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val level = bi?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale = bi?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
        val status = bi?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
        val pct = if (level >= 0 && scale > 0) level * 100 / scale else 0

        val weather: Weather? = if (!d.usesWeather) null else (WeatherRepo.cached(ctx, d) ?: (if (preview) WeatherRepo.sample(now) else null))

        var events: List<CalEvent>? = null
        if (d.uses(ElType.EVENTS)) {
            events = queryEvents(ctx, now)
            if (events == null && preview) {
                events = listOf(
                    CalEvent("Team stand-up", now + 3_600_000L, false),
                    CalEvent("Lunch with Sam", now + 7_200_000L, false),
                    CalEvent("Project review", now + 90_000_000L, false)
                )
            }
        }

        val free = try { StatFs(Environment.getDataDirectory().path).availableBytes } catch (e: Exception) { 0L }
        val mi = ActivityManager.MemoryInfo()
        (ctx.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager).getMemoryInfo(mi)

        return WidgetData(
            now = now, batteryPct = pct,
            charging = status == BatteryManager.BATTERY_STATUS_CHARGING,
            full = status == BatteryManager.BATTERY_STATUS_FULL,
            weather = weather, events = events,
            model = Build.MODEL ?: "Device", android = Build.VERSION.RELEASE ?: "?",
            freeStorage = gb(free), ram = gb(mi.totalMem)
        )
    }

    private fun gb(b: Long) = String.format(Locale.getDefault(), "%.1f GB", b / 1_073_741_824.0)

    private fun queryEvents(ctx: Context, now: Long): List<CalEvent>? {
        if (ctx.checkSelfPermission(Manifest.permission.READ_CALENDAR) != PackageManager.PERMISSION_GRANTED) return null
        val out = ArrayList<CalEvent>()
        try {
            val b = CalendarContract.Instances.CONTENT_URI.buildUpon()
            ContentUris.appendId(b, now)
            ContentUris.appendId(b, now + 7 * 86_400_000L)
            ctx.contentResolver.query(
                b.build(),
                arrayOf(CalendarContract.Instances.TITLE, CalendarContract.Instances.BEGIN, CalendarContract.Instances.ALL_DAY),
                null, null, "${CalendarContract.Instances.BEGIN} ASC"
            )?.use { c ->
                while (c.moveToNext() && out.size < 8) {
                    out.add(CalEvent(c.getString(0) ?: "(no title)", c.getLong(1), c.getInt(2) == 1))
                }
            }
        } catch (e: Exception) {
            // revoked permission or provider error: show what we have
        }
        return out
    }
}
