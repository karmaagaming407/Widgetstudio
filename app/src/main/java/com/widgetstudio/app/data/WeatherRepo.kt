package com.widgetstudio.app.data

import android.content.Context
import com.widgetstudio.app.model.WidgetDesign
import org.json.JSONObject
import java.io.File
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

data class WDay(val date: String, val code: Int, val max: Double, val min: Double)
data class Weather(val fetched: Long, val temp: Double, val code: Int, val isDay: Boolean, val days: List<WDay>)

enum class WxCat { CLEAR, PARTLY, CLOUD, FOG, RAIN, SNOW, STORM }

/** Open-Meteo (free, no API key). Results are cached on disk so widgets work offline with the last known data. */
object WeatherRepo {
    data class Place(val name: String, val admin: String, val country: String, val lat: Double, val lon: Double) {
        val label: String get() = listOf(name, admin).filter { it.isNotBlank() }.joinToString(", ")
        val sub: String get() = listOf(admin, country).filter { it.isNotBlank() }.joinToString(", ")
    }

    private fun key(lat: Double, lon: Double) = String.format(Locale.US, "%.2f_%.2f", lat, lon)
    private fun file(ctx: Context, d: WidgetDesign) = File(ctx.filesDir, "weather_${key(d.lat, d.lon)}.json")

    fun cached(ctx: Context, d: WidgetDesign): Weather? {
        if (!d.hasLocation) return null
        return runCatching { parse(file(ctx, d).readText()) }.getOrNull()
    }

    /** Blocking. Call from a background thread. Returns true if data is fresh (or was refreshed). */
    fun refresh(ctx: Context, d: WidgetDesign, force: Boolean = false): Boolean {
        if (!d.hasLocation) return false
        val now = System.currentTimeMillis()
        val k = key(d.lat, d.lon)
        val meta = ctx.getSharedPreferences("weather_meta", Context.MODE_PRIVATE)
        val cur = cached(ctx, d)
        val age = if (cur == null) Long.MAX_VALUE else now - cur.fetched
        if (!force) {
            if (age < 30 * 60_000L) return true
            if (now - meta.getLong("a_$k", 0L) < 10 * 60_000L) return false // back off after a failed attempt
        }
        meta.edit().putLong("a_$k", now).apply()
        return try {
            val url = "https://api.open-meteo.com/v1/forecast?latitude=${String.format(Locale.US, "%.4f", d.lat)}" +
                "&longitude=${String.format(Locale.US, "%.4f", d.lon)}" +
                "&current=temperature_2m,weather_code,is_day" +
                "&daily=weather_code,temperature_2m_max,temperature_2m_min&timezone=auto&forecast_days=7"
            val o = JSONObject(httpGet(url)).put("fetched", now)
            file(ctx, d).writeText(o.toString())
            true
        } catch (e: Exception) {
            false
        }
    }

    fun search(query: String): List<Place> {
        if (query.isBlank()) return emptyList()
        val url = "https://geocoding-api.open-meteo.com/v1/search?name=${URLEncoder.encode(query.trim(), "UTF-8")}&count=6&language=en&format=json"
        val arr = JSONObject(httpGet(url)).optJSONArray("results") ?: return emptyList()
        return (0 until arr.length()).map {
            val o = arr.getJSONObject(it)
            Place(o.optString("name"), o.optString("admin1"), o.optString("country"), o.optDouble("latitude"), o.optDouble("longitude"))
        }
    }

    private fun httpGet(u: String): String {
        val c = URL(u).openConnection() as HttpURLConnection
        try {
            c.connectTimeout = 8000
            c.readTimeout = 8000
            c.requestMethod = "GET"
            c.setRequestProperty("User-Agent", "WidgetStudio/1.0")
            if (c.responseCode != 200) throw IOException("HTTP ${c.responseCode}")
            return c.inputStream.bufferedReader().use { it.readText() }
        } finally {
            c.disconnect()
        }
    }

    private fun parse(text: String): Weather {
        val o = JSONObject(text)
        val cur = o.getJSONObject("current")
        val daily = o.getJSONObject("daily")
        val t = daily.getJSONArray("time"); val wc = daily.getJSONArray("weather_code")
        val mx = daily.getJSONArray("temperature_2m_max"); val mn = daily.getJSONArray("temperature_2m_min")
        val days = (0 until t.length()).map { WDay(t.getString(it), wc.optInt(it), mx.optDouble(it), mn.optDouble(it)) }
        return Weather(o.optLong("fetched"), cur.getDouble("temperature_2m"), cur.getInt("weather_code"), cur.optInt("is_day", 1) == 1, days)
    }

    fun category(code: Int): WxCat = when (code) {
        0 -> WxCat.CLEAR
        1, 2 -> WxCat.PARTLY
        3 -> WxCat.CLOUD
        45, 48 -> WxCat.FOG
        in 51..67, in 80..82 -> WxCat.RAIN
        in 71..77, 85, 86 -> WxCat.SNOW
        in 95..99 -> WxCat.STORM
        else -> WxCat.CLOUD
    }

    fun describe(code: Int): String = when (code) {
        0 -> "Clear sky"; 1 -> "Mostly clear"; 2 -> "Partly cloudy"; 3 -> "Overcast"
        45, 48 -> "Fog"
        in 51..57 -> "Drizzle"
        in 61..67 -> "Rain"
        in 71..77 -> "Snow"
        in 80..82 -> "Rain showers"
        85, 86 -> "Snow showers"
        in 95..99 -> "Thunderstorm"
        else -> "Unknown"
    }

    /** Only used for the editor preview when nothing is cached yet. */
    fun sample(now: Long): Weather {
        val codes = intArrayOf(2, 0, 61, 3, 95, 71, 1)
        val f = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val cal = Calendar.getInstance().apply { timeInMillis = now }
        val days = codes.mapIndexed { i, c ->
            val s = f.format(cal.time); cal.add(Calendar.DAY_OF_YEAR, 1)
            WDay(s, c, 22.0 - i, 12.0 - i * 0.5)
        }
        return Weather(now, 21.0, 2, true, days)
    }
}
