package com.example.widgetsapp.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.widgetsapp.model.AppSettings
import com.example.widgetsapp.model.WidgetConfig
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

private val Context.quadroStore: DataStore<Preferences> by preferencesDataStore("quadro")

val QuadroJson = Json {
    ignoreUnknownKeys = true
    encodeDefaults = true
    classDiscriminator = "kind"
}

class Repository private constructor(private val context: Context) {
    private val store get() = context.quadroStore
    private val settingsKey = stringPreferencesKey("settings")
    private val pendingKey = stringPreferencesKey("pending_draft")
    private val pendingAtKey = androidx.datastore.preferences.core.longPreferencesKey("pending_draft_at")
    private val tickKey = androidx.datastore.preferences.core.longPreferencesKey("render_tick")

    private fun key(id: Int) = stringPreferencesKey("w_$id")

    private fun decode(raw: String): WidgetConfig? =
        runCatching { QuadroJson.decodeFromString<WidgetConfig>(raw) }.getOrNull()

    val widgets: Flow<List<WidgetConfig>> = store.data.map { prefs ->
        prefs.asMap().entries
            .filter { it.key.name.startsWith("w_") }
            .mapNotNull { (it.value as? String)?.let(::decode) }
            .sortedBy { it.id }
    }

    val settings: Flow<AppSettings> = store.data.map { prefs ->
        prefs[settingsKey]?.let { runCatching { QuadroJson.decodeFromString<AppSettings>(it) }.getOrNull() }
            ?: AppSettings()
    }

    /** Config do widget [id] + um "tick" que o app incrementa para forçar redesenho (virada de minuto/dia). */
    fun observe(id: Int): Flow<Pair<WidgetConfig?, Long>> =
        store.data.map { prefs -> (prefs[key(id)]?.let(::decode)) to (prefs[tickKey] ?: 0L) }
            .distinctUntilChanged()

    suspend fun bumpTick() {
        store.edit { it[tickKey] = System.currentTimeMillis() }
    }

    suspend fun settingsNow(): AppSettings = settings.first()

    suspend fun saveSettings(s: AppSettings) {
        store.edit { it[settingsKey] = QuadroJson.encodeToString(s) }
    }

    suspend fun get(id: Int): WidgetConfig? =
        store.data.first()[key(id)]?.let(::decode)

    suspend fun all(): List<WidgetConfig> = widgets.first()

    suspend fun save(cfg: WidgetConfig) {
        store.edit { it[key(cfg.id)] = QuadroJson.encodeToString(cfg) }
    }

    suspend fun delete(id: Int) {
        store.edit { it.remove(key(id)) }
    }

    /** Aplica [transform] ao widget [id] de forma atômica; devolve o novo valor (ou null se não existe). */
    suspend fun update(id: Int, transform: (WidgetConfig) -> WidgetConfig): WidgetConfig? {
        var result: WidgetConfig? = null
        store.edit { prefs ->
            val current = prefs[key(id)]?.let(::decode) ?: return@edit
            val next = transform(current)
            prefs[key(id)] = QuadroJson.encodeToString(next)
            result = next
        }
        return result
    }

    /** Rascunho guardado entre o clique em "Adicionar à tela inicial" e a confirmação do launcher. */
    suspend fun savePending(cfg: WidgetConfig) {
        store.edit {
            it[pendingKey] = QuadroJson.encodeToString(cfg)
            it[pendingAtKey] = System.currentTimeMillis()
        }
    }

    suspend fun takePending(): WidgetConfig? {
        var result: WidgetConfig? = null
        store.edit { prefs ->
            val fresh = System.currentTimeMillis() - (prefs[pendingAtKey] ?: 0L) < 2 * 60_000L
            result = if (fresh) prefs[pendingKey]?.let(::decode) else null
            prefs.remove(pendingKey)
            prefs.remove(pendingAtKey)
        }
        return result
    }

    /** Exporta tudo para JSON (backup). */
    suspend fun exportJson(): String {
        val data = store.data.first()
        val backup = Backup(
            settings = data[settingsKey]?.let { runCatching { QuadroJson.decodeFromString<AppSettings>(it) }.getOrNull() }
                ?: AppSettings(),
            widgets = all(),
        )
        return QuadroJson.encodeToString(backup)
    }

    suspend fun importJson(json: String): Int {
        val backup = QuadroJson.decodeFromString<Backup>(json)
        saveSettings(backup.settings)
        backup.widgets.forEach { save(it) }
        return backup.widgets.size
    }

    companion object {
        @Volatile private var instance: Repository? = null
        fun get(context: Context): Repository =
            instance ?: synchronized(this) { instance ?: Repository(context.applicationContext).also { instance = it } }
    }
}

@kotlinx.serialization.Serializable
data class Backup(val settings: AppSettings, val widgets: List<WidgetConfig>)
