package com.widgetstudio.app.data

import android.content.Context
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.widgetstudio.app.model.WidgetDesign
import com.widgetstudio.app.model.decodeDesigns
import com.widgetstudio.app.model.encodeDesigns
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import org.json.JSONObject

private val Context.store by preferencesDataStore(name = "widget_studio")

private val K_DESIGNS = stringPreferencesKey("designs")
private val K_BIND = stringPreferencesKey("bindings")
private val K_FAVS = stringSetPreferencesKey("favorites")
private val K_MODE = intPreferencesKey("theme_mode")
private val K_ACCENT = intPreferencesKey("accent")
private val K_PENDING = stringPreferencesKey("pending")
private val K_LASTPIN = stringPreferencesKey("last_pin")

data class ThemePrefs(val mode: Int = 0, val accent: Int = 0xFF7C5CFF.toInt()) // mode: 0 system,1 light,2 dark,3 AMOLED

/** All persistence lives here (Jetpack DataStore). Widget bindings are keyed by appWidgetId. */
class Repo private constructor(private val ctx: Context) {
    companion object {
        fun get(c: Context) = Repo(c.applicationContext)
    }

    private val ds get() = ctx.store

    val designs: Flow<List<WidgetDesign>> = ds.data.map { decodeDesigns(it[K_DESIGNS]) }
    val favorites: Flow<Set<String>> = ds.data.map { it[K_FAVS] ?: emptySet() }
    val theme: Flow<ThemePrefs> = ds.data.map { ThemePrefs(it[K_MODE] ?: 0, it[K_ACCENT] ?: ThemePrefs().accent) }

    suspend fun allDesigns(): List<WidgetDesign> = designs.first()
    suspend fun bindings(): Map<Int, String> = decodeBindings(ds.data.first()[K_BIND])

    suspend fun saveDesign(d: WidgetDesign) {
        ds.edit { p ->
            val l = decodeDesigns(p[K_DESIGNS]).toMutableList()
            val i = l.indexOfFirst { it.id == d.id }
            if (i >= 0) l[i] = d else l.add(d)
            p[K_DESIGNS] = encodeDesigns(l)
        }
    }

    suspend fun deleteDesign(id: String) {
        ds.edit { p ->
            p[K_DESIGNS] = encodeDesigns(decodeDesigns(p[K_DESIGNS]).filter { it.id != id })
            p[K_BIND] = encodeBindings(decodeBindings(p[K_BIND]).filterValues { it != id })
        }
    }

    suspend fun bind(widgetId: Int, designId: String) {
        ds.edit { p -> p[K_BIND] = encodeBindings(decodeBindings(p[K_BIND]) + (widgetId to designId)) }
    }

    suspend fun unbind(ids: List<Int>) {
        ds.edit { p -> p[K_BIND] = encodeBindings(decodeBindings(p[K_BIND]).filterKeys { it !in ids }) }
    }

    suspend fun toggleFavorite(templateId: String) {
        ds.edit { p ->
            val cur = p[K_FAVS] ?: emptySet()
            p[K_FAVS] = if (templateId in cur) cur - templateId else cur + templateId
        }
    }

    suspend fun setTheme(mode: Int, accent: Int) {
        ds.edit { p -> p[K_MODE] = mode; p[K_ACCENT] = accent }
    }

    /** Used by "Add to home screen": the next widget the launcher creates adopts this design. */
    suspend fun setPending(designId: String, ttlMs: Long = 120_000L) {
        ds.edit { p ->
            val now = System.currentTimeMillis()
            p[K_PENDING] = "$designId|$now|$ttlMs"
            p[K_LASTPIN] = "$designId|$now"
        }
    }

    suspend fun takePending(): String? {
        var result: String? = null
        ds.edit { p ->
            val v = p[K_PENDING]
            if (v != null) {
                val parts = v.split("|")
                val ttl = parts.getOrNull(2)?.toLongOrNull() ?: 120_000L
                val age = System.currentTimeMillis() - (parts.getOrNull(1)?.toLongOrNull() ?: 0L)
                if (age in 0..ttl) result = parts[0]
                p.remove(K_PENDING)
            }
        }
        return result
    }

    /** Design requested through "Add to home screen" in the last 10 minutes (not consumed). */
    suspend fun recentPin(): String? {
        val v = ds.data.first()[K_LASTPIN] ?: return null
        val parts = v.split("|")
        val age = System.currentTimeMillis() - (parts.getOrNull(1)?.toLongOrNull() ?: 0L)
        return if (age in 0..600_000L) parts[0] else null
    }

    private fun decodeBindings(s: String?): Map<Int, String> = runCatching {
        val o = JSONObject(s ?: "{}")
        o.keys().asSequence().associate { it.toInt() to o.getString(it) }
    }.getOrDefault(emptyMap())

    private fun encodeBindings(m: Map<Int, String>): String =
        JSONObject().also { o -> m.forEach { (k, v) -> o.put(k.toString(), v) } }.toString()
}
