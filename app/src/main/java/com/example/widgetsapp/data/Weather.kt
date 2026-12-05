package com.example.widgetsapp.data

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.LocationManager
import androidx.core.content.ContextCompat
import com.example.widgetsapp.model.DayForecast
import com.example.widgetsapp.model.WeatherContent
import com.example.widgetsapp.widget.Widgets
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import kotlin.math.roundToInt

/**
 * Clima via Open-Meteo (gratuito, sem chave). Só a cidade ou as coordenadas escolhidas pelo usuário saem do aparelho.
 */
object Weather {
    data class Place(val name: String, val lat: Double, val lon: Double)

    const val STALE_MS = 30 * 60_000L

    private fun get(url: String): String? = runCatching {
        (URL(url).openConnection() as HttpURLConnection).run {
            connectTimeout = 8_000; readTimeout = 8_000; requestMethod = "GET"
            setRequestProperty("User-Agent", "WidgetsApp")
            try { inputStream.bufferedReader().use { it.readText() } } finally { disconnect() }
        }
    }.getOrNull()

    suspend fun search(name: String): List<Place> = withContext(Dispatchers.IO) {
        val body = get("https://geocoding-api.open-meteo.com/v1/search?name=${URLEncoder.encode(name.trim(), "UTF-8")}&count=5&language=pt&format=json")
            ?: return@withContext emptyList()
        runCatching {
            val arr = JSONObject(body).optJSONArray("results") ?: return@runCatching emptyList()
            (0 until arr.length()).map {
                val o = arr.getJSONObject(it)
                val label = listOf(o.optString("name"), o.optString("admin1")).filter { s -> s.isNotBlank() }.joinToString(" · ")
                Place(label, o.getDouble("latitude"), o.getDouble("longitude"))
            }
        }.getOrDefault(emptyList())
    }

    fun hasLocationPermission(context: Context) =
        ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED

    /** Última localização conhecida (aproximada); sem permissão ou sem fix, null. */
    @SuppressLint("MissingPermission")
    fun lastLocation(context: Context): Pair<Double, Double>? {
        if (!hasLocationPermission(context)) return null
        val lm = context.getSystemService(Context.LOCATION_SERVICE) as LocationManager
        val best = runCatching { lm.getProviders(true).mapNotNull { lm.getLastKnownLocation(it) }.maxByOrNull { it.time } }.getOrNull()
        return best?.let { it.latitude to it.longitude }
    }

    /** Novo conteúdo com os dados atuais, ou null se não deu para buscar (sem rede / sem local). */
    suspend fun refreshContent(context: Context, c: WeatherContent): WeatherContent? = withContext(Dispatchers.IO) {
        val (lat, lon) = (if (c.useLocation) lastLocation(context) else null) ?: (c.lat to c.lon)
        if (lat == null || lon == null) return@withContext null
        val body = get(
            "https://api.open-meteo.com/v1/forecast?latitude=$lat&longitude=$lon" +
                "&current=temperature_2m,weather_code,is_day" +
                "&daily=weather_code,temperature_2m_max,temperature_2m_min,precipitation_probability_max&timezone=auto&forecast_days=4",
        ) ?: return@withContext null
        runCatching {
            val j = JSONObject(body)
            val cur = j.getJSONObject("current")
            val d = j.getJSONObject("daily")
            val times = d.getJSONArray("time")
            val days = (0 until times.length()).map {
                DayForecast(times.getString(it), d.getJSONArray("weather_code").getInt(it),
                    d.getJSONArray("temperature_2m_max").getDouble(it).roundToInt(), d.getJSONArray("temperature_2m_min").getDouble(it).roundToInt())
            }
            c.copy(
                lat = lat, lon = lon,
                temp = cur.getDouble("temperature_2m").roundToInt(), code = cur.getInt("weather_code"), isDay = cur.optInt("is_day", 1) == 1,
                high = days.firstOrNull()?.max, low = days.firstOrNull()?.min,
                rain = d.optJSONArray("precipitation_probability_max")?.optInt(0),
                days = days.drop(1).take(3), updatedMillis = System.currentTimeMillis(),
            )
        }.getOrNull()
    }

    /** Atualiza os widgets de clima instalados cujo dado está velho (ou todos, com [force]). */
    suspend fun refreshAll(context: Context, force: Boolean = false) {
        val repo = Repository.get(context)
        val installed = Widgets.installedIds(context)
        val now = System.currentTimeMillis()
        repo.all().filter { it.id in installed }.forEach { cfg ->
            val c = cfg.content as? WeatherContent ?: return@forEach
            if (!force && c.updatedMillis != 0L && now - c.updatedMillis < STALE_MS) return@forEach
            val fresh = refreshContent(context, c) ?: return@forEach
            repo.update(cfg.id) { it.copy(content = fresh) }
        }
    }
}
