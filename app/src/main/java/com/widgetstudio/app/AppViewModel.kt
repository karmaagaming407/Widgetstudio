package com.widgetstudio.app

import android.app.Application
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.widgetstudio.app.data.Repo
import com.widgetstudio.app.data.ThemePrefs
import com.widgetstudio.app.model.Templates
import com.widgetstudio.app.model.WidgetDesign
import com.widgetstudio.app.widget.CompactWidget
import com.widgetstudio.app.widget.LargeWidget
import com.widgetstudio.app.widget.MediumWidget
import com.widgetstudio.app.widget.PinResultReceiver
import com.widgetstudio.app.widget.SmallWidget
import com.widgetstudio.app.widget.TallWidget
import com.widgetstudio.app.widget.WideWidget
import com.widgetstudio.app.widget.WidgetUpdater
import com.widgetstudio.app.widget.XLargeWidget
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.UUID

/** The launcher-visible widget providers (one per default size). */
enum class PinSize(val label: String, val cls: Class<*>) {
    SMALL("Small (2×2)", SmallWidget::class.java),
    COMPACT("Compact (2×1)", CompactWidget::class.java),
    TALL("Tall (1×2)", TallWidget::class.java),
    MEDIUM("Medium (4×2)", MediumWidget::class.java),
    WIDE("Wide (4×1)", WideWidget::class.java),
    LARGE("Large (4×4)", LargeWidget::class.java),
    XLARGE("Extra large (flexible)", XLargeWidget::class.java)
}

/**
 * A size the user can pick. dims() estimates the real widget size on THIS phone from the screen width
 * (4 launcher columns); other launchers differ slightly, which is why widgets always re-render from the
 * size the launcher actually reports.
 */
enum class SizeOption(val label: String, val cols: Int, val rows: Int, val pin: PinSize) {
    S2X2("2×2", 2, 2, PinSize.SMALL),
    W4X1("4×1", 4, 1, PinSize.WIDE),
    M4X2("4×2", 4, 2, PinSize.MEDIUM),
    L4X4("4×4", 4, 4, PinSize.LARGE),
    C2X1("2×1", 2, 1, PinSize.COMPACT),
    T1X2("1×2", 1, 2, PinSize.TALL),
    XL("4×5 flexible", 4, 5, PinSize.XLARGE);

    fun dims(ctx: Context): Pair<Float, Float> {
        val c = ctx.resources.configuration
        val base = minOf(c.screenWidthDp, c.screenHeightDp).toFloat().coerceAtLeast(280f)
        val cell = (base - 16f) / 4f
        return Pair(cols * cell - 8f, rows * cell * 1.15f - 8f)
    }
}

data class Fallback(val designName: String, val size: SizeOption)

class AppViewModel(app: Application) : AndroidViewModel(app) {
    val repo = Repo.get(app)

    /** null until DataStore has delivered the first value */
    val designs: StateFlow<List<WidgetDesign>?> = repo.designs.stateIn(viewModelScope, SharingStarted.Eagerly, null)
    val favs: StateFlow<Set<String>> = repo.favorites.stateIn(viewModelScope, SharingStarted.Eagerly, emptySet())
    val theme: StateFlow<ThemePrefs> = repo.theme.stateIn(viewModelScope, SharingStarted.Eagerly, ThemePrefs())

    var tab by mutableIntStateOf(0)

    /** Draft being edited in the editor. */
    var editing by mutableStateOf<WidgetDesign?>(null)
        private set

    /** Draft created by the + button, waiting for a size choice. */
    var creating by mutableStateOf<WidgetDesign?>(null)
        private set

    /** Template whose detail page is open. */
    var detail by mutableStateOf<Templates.Tpl?>(null)
        private set

    var editorSize by mutableStateOf(SizeOption.M4X2)
    var fallback by mutableStateOf<Fallback?>(null)

    // ---- + button flow ----
    fun startNew() { creating = Templates.newBlank() }
    fun cancelNew() { creating = null }
    fun updateNew(d: WidgetDesign) { creating = d }
    fun customizeNew(size: SizeOption) {
        val d = creating ?: return
        editorSize = size; creating = null; editing = d
    }

    // ---- templates ----
    fun openTemplate(t: Templates.Tpl) { detail = t }
    fun closeTemplate() { detail = null }
    fun customizeTemplate(t: Templates.Tpl, size: SizeOption) {
        editorSize = size; detail = null; editing = Templates.create(t)
    }
    /** Square-ish designs start as 2×2, everything else as 4×2; the user can pick any size on the detail page. */
    fun suggestedSize(t: Templates.Tpl): SizeOption =
        if (t.id in setOf("battery_ring", "mono_date", "cal_month", "clock_bigtype", "stack_gradient", "sunset_soft", "polaroid", "lavender_quote")) SizeOption.S2X2
        else SizeOption.M4X2

    fun addTemplateToHome(t: Templates.Tpl, size: SizeOption) {
        addToHome(Templates.create(t), size) { detail = null }
    }

    // ---- editor ----
    fun edit(id: String) {
        viewModelScope.launch {
            val d = withContext(Dispatchers.IO) { repo.allDesigns().firstOrNull { it.id == id } }
            if (d != null) editing = d
        }
    }

    fun update(d: WidgetDesign) { editing = d }
    fun discard() { editing = null }

    fun saveAndClose() {
        val d = editing ?: return
        editing = null
        viewModelScope.launch(Dispatchers.IO) {
            repo.saveDesign(d)
            WidgetUpdater.updateBlocking(getApplication(), designId = d.id)
        }
    }

    fun duplicate(d: WidgetDesign) {
        viewModelScope.launch(Dispatchers.IO) {
            repo.saveDesign(d.copy(id = UUID.randomUUID().toString(), name = d.name + " copy", createdAt = System.currentTimeMillis()))
        }
    }

    fun delete(d: WidgetDesign) {
        viewModelScope.launch(Dispatchers.IO) {
            repo.deleteDesign(d.id)
            WidgetUpdater.updateBlocking(getApplication()) // widgets that used it show the "choose a design" placeholder
        }
    }

    fun toggleFavorite(templateId: String) { viewModelScope.launch(Dispatchers.IO) { repo.toggleFavorite(templateId) } }
    fun setTheme(mode: Int, accent: Int) { viewModelScope.launch(Dispatchers.IO) { repo.setTheme(mode, accent) } }

    /**
     * Saves [d], then asks Android to place a REAL widget (requestPinAppWidget). The launcher shows its own
     * confirmation / placement UI. If the launcher can't do that we show a step-by-step fallback and keep the
     * design "armed" for 10 minutes so the widget picked from the picker adopts it automatically.
     */
    fun addToHome(d: WidgetDesign, size: SizeOption, onDone: () -> Unit = {}) {
        val app = getApplication<Application>()
        viewModelScope.launch {
            val mgr = AppWidgetManager.getInstance(app)
            val canPin = mgr.isRequestPinAppWidgetSupported
            withContext(Dispatchers.IO) {
                repo.saveDesign(d)
                repo.setPending(d.id, if (canPin) 120_000L else 600_000L)
            }
            var ok = false
            if (canPin) {
                val cb = PendingIntent.getBroadcast(
                    app, 0, Intent(app, PinResultReceiver::class.java),
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE
                )
                ok = try { mgr.requestPinAppWidget(ComponentName(app, size.pin.cls), null, cb) } catch (e: Exception) { false }
            }
            if (ok) Toast.makeText(app, "Confirm in your launcher to place the widget. Nothing showing? Allow \"Home screen shortcuts\" for Easy Widget in the app settings.", Toast.LENGTH_LONG).show()
            else fallback = Fallback(d.name, size)
            onDone()
        }
    }
}
