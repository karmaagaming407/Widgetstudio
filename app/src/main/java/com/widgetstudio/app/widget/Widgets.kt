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
 * Launcher-visible widget providers.
 * Every widget is freely resizable and renders according to its real size.
 */
abstract class BaseProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        runAsync(context) {
            WidgetUpdater.updateBlocking(context, appWidgetIds)
        }
    }

    override fun onAppWidgetOptionsChanged(
        context: Context,
        mgr: AppWidgetManager,
        id: Int,
        newOptions: android.os.Bundle
    ) {
        runAsync(context) {
            WidgetUpdater.updateBlocking(context, intArrayOf(id))
        }
    }

    override fun onDeleted(context: Context, appWidgetIds: IntArray) {
        runAsync(context) {
            runBlocking {
                Repo.get(context).unbind(appWidgetIds.toList())
            }
            WidgetUpdater.rescheduleOnly(context)
        }
    }

    override fun onEnabled(context: Context) {
        runAsync(context) {
            WidgetUpdater.rescheduleOnly(context)
        }
    }

    override fun onDisabled(context: Context) {
        runAsync(context) {
            WidgetUpdater.rescheduleOnly(context)
        }
    }

    private fun runAsync(ctx: Context, block: () -> Unit) {
        val pending = goAsync()

        thread {
            try {
                block()
            } catch (t: Throwable) {
                Log.w("WidgetStudio", "update failed", t)
            } finally {
                pending.finish()
            }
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

/** Receives boot, time, timezone and scheduled refresh events. */
class SystemEventReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val pending = goAsync()
        val app = context.applicationContext

        thread {
            try {
                WidgetUpdater.updateBlocking(app)
            } catch (t: Throwable) {
                Log.w("WidgetStudio", "tick failed", t)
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
        SmallWidget::class.java,
        CompactWidget::class.java,
        TallWidget::class.java,
        MediumWidget::class.java,
        WideWidget::class.java,
        LargeWidget::class.java,
        XLargeWidget::class.java
    )

    fun allIds(ctx: Context): IntArray {
        val manager = AppWidgetManager.getInstance(ctx)

        return providers
            .flatMap { provider ->
                manager.getAppWidgetIds(
                    ComponentName(ctx, provider)
                ).toList()
            }
            .toIntArray()
    }

    /** Blocking: always call from a background thread. */
    fun updateBlocking(
        ctx: Context,
        onlyIds: IntArray? = null,
        designId: String? = null,
        forceWeather: Boolean = false
    ) {
        val app = ctx.applicationContext
        val mgr = AppWidgetManager.getInstance(app)
        val repo = Repo.get(app)

        val designs = runBlocking {
            repo.allDesigns()
        }

        val binds = runBlocking {
            repo.bindings()
        }

        val everyId = allIds(app)

        val ids = (onlyIds ?: everyId).filter { widgetId ->
            designId == null || binds[widgetId] == designId
        }

        // Refresh weather once per distinct location.
        val seen = HashSet<String>()

        for (id in ids) {
            val design = designs.firstOrNull {
                it.id == binds[id]
            } ?: continue

            if (
                design.usesWeather &&
                design.hasLocation &&
                seen.add("${design.lat},${design.lon}")
            ) {
                try {
                    WeatherRepo.refresh(app, design, forceWeather)
                } catch (e: Exception) {
                    Log.w(TAG, "weather", e)
                }
            }
        }

        for (id in ids) {
            try {
                val design = designs.firstOrNull {
                    it.id == binds[id]
                }

                mgr.updateAppWidget(
                    id,
                    build(app, mgr, id, design)
                )
            } catch (e: Exception) {
                Log.w(TAG, "render widget $id failed", e)
            }
        }

        schedule(app, designs, binds, everyId)
    }

    fun rescheduleOnly(ctx: Context) {
        val app = ctx.applicationContext
        val repo = Repo.get(app)

        val designs = runBlocking {
            repo.allDesigns()
        }

        val binds = runBlocking {
            repo.bindings()
        }

        schedule(app, designs, binds, allIds(app))
    }

    private fun build(
        ctx: Context,
        mgr: AppWidgetManager,
        id: Int,
        d: WidgetDesign?
    ): RemoteViews {
        val density = ctx.resources.displayMetrics.density
        val info = mgr.getAppWidgetInfo(id)

        val defW = (info?.minWidth ?: 250) / density
        val defH = (info?.minHeight ?: 110) / density

        val options = mgr.getAppWidgetOptions(id)

        fun opt(key: String, default: Float): Float {
            val value = options.getInt(key, 0)
            return if (value > 0) value.toFloat() else default
        }

        val minW = opt(
            AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH,
            defW
        )

        val minH = opt(
            AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT,
            defH
        )

        val maxW = max(
            opt(AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH, minW),
            minW
        )

        val maxH = max(
            opt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, minH),
            minH
        )

        val portrait = SizeF(minW, maxH)
        val land = SizeF(maxW, minH)

        val design = d ?: Templates.placeholder()
        val data = DataCollector.collect(ctx, design)

        return if (
            Build.VERSION.SDK_INT >= 31 &&
            (
                abs(portrait.width - land.width) > 2f ||
                abs(portrait.height - land.height) > 2f
            )
        ) {
            RemoteViews(
                mapOf(
                    portrait to single(
                        ctx, id, d, design, data, portrait, 700_000
                    ),
                    land to single(
                        ctx, id, d, design, data, land, 700_000
                    )
                )
            )
        } else {
            single(
                ctx, id, d, design, data, portrait, 1_000_000
            )
        }
    }

    private fun single(
        ctx: Context,
        id: Int,
        d: WidgetDesign?,
        design: WidgetDesign,
        data: com.widgetstudio.app.data.WidgetData,
        size: SizeF,
        maxPx: Int
    ): RemoteViews {
        val views = RemoteViews(
            ctx.packageName,
            R.layout.widget_root
        )

        val bitmap = Renderer.render(
            ctx,
            design,
            size.width,
            size.height,
            data,
            maxPixels = maxPx
        )

        views.setImageViewBitmap(
            R.id.widget_image,
            bitmap
        )

        val pendingIntent = clickIntent(ctx, id, d)

        views.setOnClickPendingIntent(
            R.id.widget_root,
            pendingIntent
        )

        views.setOnClickPendingIntent(
            R.id.widget_image,
            pendingIntent
        )

        return views
    }

    private fun clickIntent(
        ctx: Context,
        id: Int,
        d: WidgetDesign?
    ): PendingIntent {
        val intent = if (d != null && d.hasNote) {
            Intent(
                ctx,
                QuickNoteActivity::class.java
            ).putExtra("design", d.id)
        } else {
            Intent(
                ctx,
                MainActivity::class.java
            ).apply {
                if (d != null) {
                    putExtra("edit", d.id)
                }
            }
        }

        intent.data = Uri.parse("widgetstudio://widget/$id")
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

        return PendingIntent.getActivity(
            ctx,
            id,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or
                PendingIntent.FLAG_IMMUTABLE
        )
    }

    /**
     * Battery-friendly refresh scheduling.
     */
    private fun schedule(
        ctx: Context,
        designs: List<WidgetDesign>,
        binds: Map<Int, String>,
        ids: IntArray
    ) {
        val alarmManager =
            ctx.getSystemService(Context.ALARM_SERVICE) as AlarmManager

        val pendingIntent = PendingIntent.getBroadcast(
            ctx,
            0,
            Intent(ctx, SystemEventReceiver::class.java)
                .setAction(ACTION_TICK),
            PendingIntent.FLAG_IMMUTABLE or
                PendingIntent.FLAG_UPDATE_CURRENT
        )

        // Explicit collection building instead of mapNotNull.
        val used = mutableListOf<WidgetDesign>()

        for (widgetId in ids) {
            val boundDesignId = binds[widgetId]

            val design = designs.firstOrNull { candidate ->
                candidate.id == boundDesignId
            }

            if (design != null) {
                used.add(design)
            }
        }

        var clock = false
        var slow = false

        for (design in used) {
            if (
                design.uses(ElType.TIME) ||
                design.uses(ElType.HOURS) ||
                design.uses(ElType.MINUTES)
            ) {
                clock = true
            }

            if (
                design.uses(ElType.BATTERY_TEXT) ||
                design.uses(ElType.BATTERY_BAR) ||
                design.uses(ElType.BATTERY_RING) ||
                design.uses(ElType.BATTERY_STATUS) ||
                design.uses(ElType.EVENTS) ||
                design.uses(ElType.DATE) ||
                design.uses(ElType.CAL_MONTH) ||
                design.uses(ElType.CAL_WEEK)
            ) {
                slow = true
            }
        }

        if (!clock && !slow) {
            alarmManager.cancel(pendingIntent)
            return
        }

        val now = System.currentTimeMillis()

        val next = if (clock) {
            (now / 60_000L + 1) * 60_000L
        } else {
            now + 15 * 60_000L
        }

        alarmManager.setAndAllowWhileIdle(
            AlarmManager.RTC,
            next,
            pendingIntent
        )
    }
}
