package com.example.widgetsapp.widget

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.glance.GlanceId
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.provideContent
import com.example.widgetsapp.data.Repository
import com.example.widgetsapp.model.Defaults
import com.example.widgetsapp.model.WSize
import com.example.widgetsapp.model.WidgetConfig
import com.example.widgetsapp.model.WidgetType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Um único widget Glance para todos os tipos: o layout vem da configuração salva para o appWidgetId. */
class QuadroWidget(private val type: WidgetType, private val size: WSize) : GlanceAppWidget() {
    override val sizeMode = SizeMode.Exact

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val appWidgetId = GlanceAppWidgetManager(context).getAppWidgetId(id)
        val repo = Repository.get(context)
        // o launcher chama onUpdate logo ao fixar: se há um rascunho do editor para este tipo, ele vira a config
        val cfg = repo.get(appWidgetId)
            ?: (repo.takePending()?.takeIf { it.type == type && it.size == size }?.copy(id = appWidgetId)
                ?: Defaults.newConfig(type, size, repo.settingsNow(), appWidgetId)).also { repo.save(it) }
        val initialEnv = RenderEnv.load(context, cfg)
        provideContent {
            // O Glance mantém a sessão viva e update() só recompõe: por isso o conteúdo observa o DataStore
            // (config + tick) em vez de usar o valor lido acima, que ficaria velho depois de um toque no widget.
            val state by produceState(cfg to initialEnv) {
                repo.observe(appWidgetId).collect { (latest, _) ->
                    val c = latest ?: cfg
                    value = c to withContext(Dispatchers.IO) { RenderEnv.load(context, c) }
                }
            }
            WidgetRoot(state.first, state.second)
        }
    }
}

object Widgets {
    /** Redesenha o widget [cfg.id] (ou todos os do tipo, se ele ainda não existir na tela). */
    suspend fun refresh(context: Context, cfg: WidgetConfig) {
        Repository.get(context).bumpTick()
        val manager = GlanceAppWidgetManager(context)
        val glanceId = runCatching { manager.getGlanceIdBy(cfg.id) }.getOrNull()
        glanceId?.let { QuadroWidget(cfg.type, cfg.size).update(context, it) }
        // o calendário mostra contagens, notas e rotinas dos outros widgets: acompanha qualquer mudança
        if (cfg.content !is com.example.widgetsapp.model.CalendarContent) {
            Repository.get(context).all().filter { it.content is com.example.widgetsapp.model.CalendarContent }.forEach { cal ->
                runCatching { manager.getGlanceIdBy(cal.id) }.getOrNull()?.let { QuadroWidget(cal.type, cal.size).update(context, it) }
            }
        }
    }

    suspend fun refreshAll(context: Context) {
        Repository.get(context).bumpTick()
        val manager = GlanceAppWidgetManager(context)
        Repository.get(context).all().forEach { cfg ->
            val glanceId = runCatching { manager.getGlanceIdBy(cfg.id) }.getOrNull() ?: return@forEach
            QuadroWidget(cfg.type, cfg.size).update(context, glanceId)
        }
    }

    /** Tipo e tamanho de um appWidgetId, deduzidos do provedor (receiver) que o launcher usou. */
    fun providerOf(context: Context, appWidgetId: Int): Pair<WidgetType, WSize>? {
        val cls = android.appwidget.AppWidgetManager.getInstance(context).getAppWidgetInfo(appWidgetId)?.provider?.className ?: return null
        return ALL_RECEIVERS.entries.firstOrNull { it.value.name == cls }?.key
    }

    /** IDs de appWidget que realmente existem hoje na tela inicial. */
    fun installedIds(context: Context): Set<Int> {
        val awm = android.appwidget.AppWidgetManager.getInstance(context)
        return awm.getInstalledProvidersForPackage(context.packageName, null)
            .flatMap { awm.getAppWidgetIds(it.provider).toList() }
            .toSet()
    }
}
