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
        runCatching { QuadroJson.decodeFromString<WidgetConfig>(raw) }.getOrNull()?.let { cfg ->
            // água antiga (copos) → ml
            (cfg.content as? com.example.widgetsapp.model.WaterContent)?.let { cfg.copy(content = it.normalized()) } ?: cfg
        }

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

    /** Id para um widget "inativo" (fora da tela inicial): sempre negativo, para nunca colidir com um appWidgetId. */
    private fun freshInactiveId(prefs: Preferences): Int {
        var n: Int
        do { n = -(1 + kotlin.random.Random.nextInt(1_000_000_000)) } while (prefs.contains(key(n)))
        return n
    }

    private fun inactiveCopy(cfg: WidgetConfig, newId: Int): WidgetConfig {
        val now = System.currentTimeMillis()
        val content = when (val c = cfg.content) {
            is com.example.widgetsapp.model.PomodoroContent -> c.copy(running = false)
            is com.example.widgetsapp.model.PetContent -> com.example.widgetsapp.widget.PetLogic.pause(c, now)   // fora da tela o tempo para
            else -> c
        }
        return cfg.copy(id = newId, content = content)
    }

    /** O widget saiu da tela inicial: guarda a configuração como inativa, para poder ser ativado de novo. */
    suspend fun deactivate(id: Int) {
        store.edit { prefs ->
            val cfg = prefs[key(id)]?.let(::decode) ?: return@edit
            val newId = freshInactiveId(prefs)
            prefs[key(newId)] = QuadroJson.encodeToString(inactiveCopy(cfg, newId))
            prefs.remove(key(id))
        }
    }

    /**
     * Liga o rascunho (widget inativo sendo ativado, ou widget novo do editor) ao [newId] que o launcher criou.
     * O registro inativo antigo é apagado: o widget passa a viver sob o id real.
     */
    suspend fun adoptPending(newId: Int, type: com.example.widgetsapp.model.WidgetType? = null, size: com.example.widgetsapp.model.WSize? = null): WidgetConfig? {
        val installed = com.example.widgetsapp.widget.Widgets.installedIds(context)
        var result: WidgetConfig? = null
        store.edit { prefs ->
            val fresh = System.currentTimeMillis() - (prefs[pendingAtKey] ?: 0L) < 2 * 60_000L
            val p = if (fresh) prefs[pendingKey]?.let(::decode) else null
            if (p != null && (type == null || p.type == type) && (size == null || p.size == size)) {
                // bichinho voltando pra tela: o tempo que ficou em Desativados não conta
                val content = (p.content as? com.example.widgetsapp.model.PetContent)?.let { com.example.widgetsapp.widget.PetLogic.resume(it, System.currentTimeMillis()) } ?: p.content
                val cfg = p.copy(id = newId, content = content)
                prefs[key(newId)] = QuadroJson.encodeToString(cfg)
                if (p.id != newId && p.id !in installed) prefs.remove(key(p.id))
                prefs.remove(pendingKey); prefs.remove(pendingAtKey)
                result = cfg
            } else if (!fresh) {
                prefs.remove(pendingKey); prefs.remove(pendingAtKey)
            }
        }
        return result
    }

    /**
     * Importa um backup. Widgets que já estão na tela inicial (mesmo id) são restaurados direto; os demais viram
     * widgets inativos na galeria, para a pessoa ativar quando quiser. Fotos que não existem mais são descartadas.
     */
    suspend fun importJson(json: String): Int {
        val backup = QuadroJson.decodeFromString<Backup>(json)
        saveSettings(backup.settings.copy(onboarded = true))   // quem restaura já conhece o app
        val installed = com.example.widgetsapp.widget.Widgets.installedIds(context)
        store.edit { prefs ->
            backup.widgets.forEach { w ->
                val c = w.content
                val clean = if (c is com.example.widgetsapp.model.PhotoContent) {
                    val ok = c.photos.filter { java.io.File(it).exists() }
                    w.copy(content = c.copy(photos = ok, index = 0))
                } else w
                if (w.id in installed) prefs[key(w.id)] = QuadroJson.encodeToString(clean)
                else {
                    val newId = freshInactiveId(prefs)
                    prefs[key(newId)] = QuadroJson.encodeToString(inactiveCopy(clean, newId))
                }
            }
        }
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
