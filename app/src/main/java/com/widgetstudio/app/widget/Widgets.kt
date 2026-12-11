package com.widgetstudio.app.widget

import android.app.AlarmManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.util.Log
import android.util.SizeF
import android.widget.RemoteViews
import com.widgetstudio.app.ConfigureActivity
import com.widgetstudio.app.MainActivity
import com.widgetstudio.app.QuickNoteActivity
import com.widgetstudio.app.R
import com.widgetstudio.app.data.DataCollector
import com.widgetstudio.app.data.Repo
import com.widgetstudio.app.data.WeatherRepo
import com.widgetstudio.app.model.ElType
import com.widgetstudio.app.model.Templates
import com.widgetstudio.app.model.WidgetDesign
import com.widgetstudio.app.render.Renderer
import kotlinx.coroutines.runBlocking
import kotlin.concurrent.thread
import kotlin.math.abs
import kotlin.math.max

/**
 * Five launcher-visible providers (Small, Medium, Wide, Large, Extra large). They differ only in the default
 * size the launcher offers; every instance is freely resizable and renders its layout from the REAL size.
 */
abstract class BaseProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        runAsync(context) { WidgetUpdater.updateBlocking(context, appWidgetIds) }
    }

    override fun onAppWidgetOptionsChanged(context: Context, mgr: AppWidgetManager, id: Int, newOptions: android.os.Bundle) {
        runAsync(context) { WidgetUpdater.updateBlocking(context, intArrayOf(id)) }
    }

    override fun onDeleted(context: Context, appWidgetIds: IntArray) {
        runAsync(context) {
            runBlocking { Repo.get(context).unbind(appWidgetIds.toList()) }
            WidgetUpdater.rescheduleOnly(context)
        }
    }

    override fun onEnabled(context: Context) {
        runAsync(context) { WidgetUpdater.rescheduleOnly(context) }
    }

    override fun onDisabled(context: Context) {
        runAsync(context) { WidgetUpdater.rescheduleOnly(context) }
    }

    private fun runAsync(ctx: Context, block: () -> Unit) {
        val pending = goAsync()
        thread {
            try { block() } catch (t: Throwable) { Log.w("WidgetStudio", "update failed", t) } finally { pending.finish() }
        }
    }
}

class SmallWidget : BaseProvider()
class CompactWidget : BaseProvider()
class TallWidget : BaseProvider()
class MediumWidget : BaseProvider()
class WideWidget : BaseProvider()
class LargeWidget : BaseProvider()
class XLargeWidget : BaseProvider()

/** Boot, time/zone change, app update and the self-scheduled refresh alarm all land here. */
class SystemEventReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val pending = goAsync()
        val app = context.applicationContext
        thread {
            try { WidgetUpdater.updateBlocking(app) } catch (t: Throwable) { Log.w("WidgetStudio", "tick failed", t) } finally { pending.finish() }
        }
    }
}

/** Called by the launcher after a widget requested through "Add to home screen" was actually placed. */
class PinResultReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val id = intent.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID)
        if (id == AppWidgetManager.INVALID_APPWIDGET_ID) return
        val pending = goAsync()
        val app = context.applicationContext
        thread {
            try {
                val repo = Repo.get(app)
                if (runBlocking { repo.bindings() }[id] == null) {
                    val design = runBlocking { repo.recentPin() }
                    if (design != null) {
                        runBlocking { repo.bind(id, design) }
                        WidgetUpdater.updateBlocking(app, intArrayOf(id))
                    }
                }
            } catch (t: Throwable) {
                Log.w("WidgetStudio", "pin result failed", t)
            } finally {
                pending.finish()
            }
        }
    }
}

object WidgetUpdater {
    private const val TAG = "WidgetStudio"
    const val ACTION_TICK = "com.widgetstudio.app.TICK"

    private val providers = listOf(
        SmallWidget::class.java, CompactWidget::class.java, TallWidget::class.java, MediumWidget::class.java, WideWidget::class.java,
        LargeWidget::class.java, XLargeWidget::class.java
    )

    fun allIds(ctx: Context): IntArray {
        val m = AppWidgetManager.getInstance(ctx)
        return providers.flatMap { m.getAppWidgetIds(ComponentName(ctx, it)).toList() }.toIntArray()
    }

    /** Blocking – always call from a background thread. */
    fun updateBlocking(ctx: Context, onlyIds: IntArray? = null, designId: String? = null, forceWeather: Boolean = false) {
        val app = ctx.applicationContext
        val mgr = AppWidgetManager.getInstance(app)
        val repo = Repo.get(app)
        val designs = runBlocking { repo.allDesigns() }
        val binds = runBlocking { repo.bindings() }
        val everyId = allIds(app)
        val ids = (onlyIds ?: everyId).filter { designId == null || binds[it] == designId }

        // refresh weather once per distinct location (cached on disk; falls back to old data offline)
        val seen = HashSet<String>()
        for (id in ids) {
            val d = designs.firstOrNull { it.id == binds[id] } ?: continue
            if (d.usesWeather && d.hasLocation && seen.add("${d.lat},${d.lon}")) {
                try { WeatherRepo.refresh(app, d, forceWeather) } catch (e: Exception) { Log.w(TAG, "weather", e) }
            }
        }
        for (id in ids) {
            try {
                val d = designs.firstOrNull { it.id == binds[id] }
                mgr.updateAppWidget(id, build(app, mgr, id, d))
            } catch (e: Exception) {
                Log.w(TAG, "render widget $id failed", e)
            }
        }
        schedule(app, designs, binds, everyId)
    }

    fun rescheduleOnly(ctx: Context) {
        val app = ctx.applicationContext
        val repo = Repo.get(app)
        schedule(app, runBlocking { repo.allDesigns() }, runBlocking { repo.bindings() }, allIds(app))
    }

    private fun build(ctx: Context, mgr: AppWidgetManager, id: Int, d: WidgetDesign?): RemoteViews {
        val dens = ctx.resources.displayMetrics.density
        val info = mgr.getAppWidgetInfo(id)
        val defW = (info?.minWidth ?: 250) / dens
        val defH = (info?.minHeight ?: 110) / dens
        val o = mgr.getAppWidgetOptions(id)
        fun opt(k: String, def: Float): Float = o.getInt(k, 0).let { if (it > 0) it.toFloat() else def }
        val minW = opt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, defW)
        val minH = opt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, defH)
        val maxW = max(opt(AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH, minW), minW)
        val maxH = max(opt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, minH), minH)
        val portrait = SizeF(minW, maxH)
        val land = SizeF(maxW, minH)
        val design = d ?: Templates.placeholder()
        val data = DataCollector.collect(ctx, design)

        // Android 12+: hand the launcher both orientations so rotation needs no extra update
        return if (Build.VERSION.SDK_INT >= 31 && (abs(portrait.width - land.width) > 2f || abs(portrait.height - land.height) > 2f)) {
            RemoteViews(mapOf(portrait to single(ctx, id, d, design, data, portrait, 700_000), land to single(ctx, id, d, design, data, land, 700_000)))
        } else {
            single(ctx, id, d, design, data, portrait, 1_000_000)
        }
    }

    private fun single(
        ctx: Context, id: Int, d: WidgetDesign?, design: WidgetDesign,
        data: com.widgetstudio.app.data.WidgetData, size: SizeF, maxPx: Int
    ): RemoteViews {
        val rv = RemoteViews(ctx.packageName, R.layout.widget_root)
        val bmp = Renderer.render(ctx, design, size.width, size.height, data, maxPixels = maxPx)
        rv.setImageViewBitmap(R.id.widget_image, bmp)
        val pi = clickIntent(ctx, id, d)
        rv.setOnClickPendingIntent(R.id.widget_root, pi)
        rv.setOnClickPendingIntent(R.id.widget_image, pi)
        return rv
    }

    private fun clickIntent(ctx: Context, id: Int, d: WidgetDesign?): PendingIntent {
        val intent = if (d == null) {
            // design was deleted: tapping lets the user pick a new one for THIS widget
            Intent(ctx, ConfigureActivity::class.java).putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id)
        } else if (d.hasNote) {
            Intent(ctx, QuickNoteActivity::class.java).putExtra("design", d.id)
        } else {
            Intent(ctx, MainActivity::class.java).putExtra("edit", d.id)
        }
        intent.data = Uri.parse("widgetstudio://widget/$id")
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return PendingIntent.getActivity(ctx, id, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
    }

    /**
     * Battery-friendly refresh: one inexact, non-waking alarm. Every minute only while a clock is on screen,
     * every 15 minutes for battery/calendar, none otherwise (the system's 30-minute update period still applies).
     */
    private fun schedule(ctx: Context, designs: List<WidgetDesign>, binds: Map<Int, String>, ids: IntArray) {
        val am = ctx.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val pi = PendingIntent.getBroadcast(
            ctx, 0, Intent(ctx, SystemEventReceiver::class.java).setAction(ACTION_TICK),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val used = ids.toList().mapNotNull { id -> designs.firstOrNull { it.id == binds[id] } }
        val clock = used.any { it.uses(ElType.TIME) || it.uses(ElType.HOURS) || it.uses(ElType.MINUTES) }
        val slow = used.any {
            it.uses(ElType.BATTERY_TEXT) || it.uses(ElType.BATTERY_BAR) || it.uses(ElType.BATTERY_RING) ||
                it.uses(ElType.BATTERY_STATUS) || it.uses(ElType.EVENTS) || it.uses(ElType.DATE) || it.uses(ElType.CAL_MONTH) || it.uses(ElType.CAL_WEEK)
        }
        if (!clock && !slow) { am.cancel(pi); return }
        val now = System.currentTimeMillis()
        val next = if (clock) (now / 60_000L + 1) * 60_000L else now + 15 * 60_000L
        am.setAndAllowWhileIdle(AlarmManager.RTC, next, pi)
    }
}
