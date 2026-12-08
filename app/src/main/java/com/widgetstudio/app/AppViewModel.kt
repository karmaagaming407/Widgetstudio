package com.widgetstudio.app

import android.app.Application
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.widgetstudio.app.data.Repo
import com.widgetstudio.app.data.ThemePrefs
import com.widgetstudio.app.model.SizeClass
import com.widgetstudio.app.model.Templates
import com.widgetstudio.app.model.WidgetDesign
import com.widgetstudio.app.widget.CompactWidget
import com.widgetstudio.app.widget.LargeWidget
import com.widgetstudio.app.widget.MediumWidget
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

enum class PinSize(val label: String, val cls: Class<*>) {
    SMALL("Small (2×2)", SmallWidget::class.java),
    COMPACT("Compact (2×1)", CompactWidget::class.java),
    TALL("Tall (1×2)", TallWidget::class.java),
    MEDIUM("Medium (4×2)", MediumWidget::class.java),
    WIDE("Wide (4×1)", WideWidget::class.java),
    LARGE("Large (4×4)", LargeWidget::class.java),
    XLARGE("Extra large (flexible)", XLargeWidget::class.java)
}

class AppViewModel(app: Application) : AndroidViewModel(app) {
    val repo = Repo.get(app)

    /** null until DataStore has delivered the first value */
    val designs: StateFlow<List<WidgetDesign>?> = repo.designs.stateIn(viewModelScope, SharingStarted.Eagerly, null)
    val favs: StateFlow<Set<String>> = repo.favorites.stateIn(viewModelScope, SharingStarted.Eagerly, emptySet())
    val theme: StateFlow<ThemePrefs> = repo.theme.stateIn(viewModelScope, SharingStarted.Eagerly, ThemePrefs())

    var tab by mutableIntStateOf(0)
    var editing by mutableStateOf<WidgetDesign?>(null)
        private set

    fun startFromTemplate(t: Templates.Tpl) { editing = Templates.create(t); }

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

    /** Asks the launcher to pin a new widget that adopts [d]. Returns false if the launcher can't do that. */
    fun pin(ctx: Context, d: WidgetDesign, size: PinSize): Boolean {
        val mgr = AppWidgetManager.getInstance(ctx)
        if (!mgr.isRequestPinAppWidgetSupported) return false
        viewModelScope.launch {
            withContext(Dispatchers.IO) { repo.saveDesign(d); repo.setPending(d.id) }
            mgr.requestPinAppWidget(ComponentName(ctx, size.cls), null, null)
        }
        return true
    }
}
