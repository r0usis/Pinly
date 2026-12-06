package com.example.widgetsapp.widget

import android.content.Context
import androidx.glance.GlanceId
import androidx.glance.action.ActionParameters
import androidx.glance.appwidget.action.ActionCallback
import com.example.widgetsapp.data.Repository
import com.example.widgetsapp.model.ChecklistContent
import com.example.widgetsapp.model.GoalsContent
import com.example.widgetsapp.model.MoodContent
import com.example.widgetsapp.model.MoodEntry
import com.example.widgetsapp.model.PomodoroContent
import com.example.widgetsapp.model.PomodoroPhase
import com.example.widgetsapp.model.WaterContent
import com.example.widgetsapp.model.WidgetConfig
import com.example.widgetsapp.work.Alarms
import java.time.LocalDate

object Keys {
    val ID = ActionParameters.Key<Int>("quadro_id")
    val INDEX = ActionParameters.Key<Int>("quadro_index")
    val AMOUNT = ActionParameters.Key<Int>("quadro_amount")
}

fun today(): String = LocalDate.now().toString()

/** Regras dos widgets interativos; usadas tanto pelos callbacks do Glance quanto pelas notificações/alarmes. */
object Logic {
    /** [interaction] = foi a pessoa que mexeu (conta para "mais usados" na galeria). */
    private suspend fun mutate(context: Context, id: Int, interaction: Boolean = true, transform: (WidgetConfig) -> WidgetConfig) {
        Repository.get(context).update(id) { transform(it).let { n -> if (interaction) n.copy(uses = n.uses + 1) else n } }
            ?.let { Widgets.refresh(context, it) }
    }

    suspend fun toggleItem(context: Context, id: Int, index: Int) = mutate(context, id) { cfg ->
        val c = cfg.content as? ChecklistContent ?: return@mutate cfg
        cfg.copy(content = c.copy(items = c.items.mapIndexed { i, item -> if (i == index) item.copy(done = !item.done) else item }))
    }

    /** Soma 1 à meta; ao passar do alvo, volta a zero (para corrigir um toque errado). Zera sozinho a cada dia. */
    suspend fun tapGoal(context: Context, id: Int, index: Int) = mutate(context, id) { cfg ->
        val c = cfg.content as? GoalsContent ?: return@mutate cfg
        val fresh = c.date == today()
        cfg.copy(content = c.copy(date = today(), goals = c.goals.mapIndexed { i, g ->
            val base = if (fresh) g.count else 0
            if (i == index) g.copy(count = if (base >= g.target) 0 else base + 1) else g.copy(count = base)
        }))
    }

    /** Toque no widget de clima: busca o tempo agora e redesenha. */
    suspend fun refreshWeather(context: Context, id: Int) {
        val repo = Repository.get(context)
        val cfg = repo.get(id) ?: return
        val c = cfg.content as? com.example.widgetsapp.model.WeatherContent ?: return
        val fresh = com.example.widgetsapp.data.Weather.refreshContent(context, c)
        if (fresh != null) mutate(context, id) { it.copy(content = fresh) } else Widgets.refresh(context, cfg)
    }

    /** Soma [amount] ml (botão rápido do widget ou da notificação). Passar da meta é permitido. */
    suspend fun addWater(context: Context, id: Int, amount: Int) = mutate(context, id) { cfg ->
        val c = cfg.content as? WaterContent ?: return@mutate cfg
        val base = if (c.date == today()) c.count else 0
        val next = (base + amount).coerceIn(0, 20_000)
        cfg.copy(content = c.copy(date = today(), count = next, last = amount, log = waterLog(c, next)))
    }

    /** Desfaz a última adição de hoje. */
    suspend fun undoWater(context: Context, id: Int) = mutate(context, id) { cfg ->
        val c = cfg.content as? WaterContent ?: return@mutate cfg
        if (c.date != today() || c.last <= 0) return@mutate cfg
        val next = (c.count - c.last).coerceAtLeast(0)
        cfg.copy(content = c.copy(count = next, last = 0, log = waterLog(c, next)))
    }

    private fun waterLog(c: WaterContent, count: Int) =
        (c.log.filter { it.date != today() } + com.example.widgetsapp.model.WaterDay(today(), count, c.goal)).takeLast(400)

    suspend fun recordMood(context: Context, id: Int, value: Int) = mutate(context, id) { cfg ->
        val c = cfg.content as? MoodContent ?: return@mutate cfg
        val log = (c.log.filter { it.date != today() } + MoodEntry(today(), value)).sortedBy { it.date }.takeLast(400)
        cfg.copy(content = c.copy(log = log))
    }

    /** Aplica a mesma ação a todos os widgets de um tipo (usado pelas notificações). */
    suspend fun forAll(context: Context, block: suspend (WidgetConfig) -> Unit) {
        Repository.get(context).all().filter { it.id in Widgets.installedIds(context) }.forEach { block(it) }
    }

    suspend fun pomodoroToggle(context: Context, id: Int) {
        val now = System.currentTimeMillis()
        mutate(context, id) { cfg ->
            val c = cfg.content as? PomodoroContent ?: return@mutate cfg
            if (c.running) {
                Alarms.cancel(context, Alarms.POMODORO_END, id)
                cfg.copy(content = c.copy(running = false, remainingMs = (c.endAtMillis - now).coerceAtLeast(0)))
            } else {
                val end = now + c.remainingMs
                Alarms.schedule(context, Alarms.POMODORO_END, id, end, exact = true)
                cfg.copy(content = c.copy(running = true, endAtMillis = end))
            }
        }
    }

    suspend fun pomodoroReset(context: Context, id: Int) {
        Alarms.cancel(context, Alarms.POMODORO_END, id)
        mutate(context, id) { cfg ->
            val c = cfg.content as? PomodoroContent ?: return@mutate cfg
            cfg.copy(content = c.copy(phase = PomodoroPhase.FOCUS, cycle = 1, running = false, remainingMs = c.focusMin * 60_000L))
        }
    }

    /** O tempo da fase acabou: vai para a próxima fase (parada, esperando o toque no ▶). Devolve a fase concluída. */
    suspend fun pomodoroPhaseEnd(context: Context, id: Int): PomodoroPhase? {
        var finished: PomodoroPhase? = null
        mutate(context, id, interaction = false) { cfg ->
            val c = cfg.content as? PomodoroContent ?: return@mutate cfg
            finished = c.phase
            val next = if (c.phase == PomodoroPhase.FOCUS) {
                c.copy(phase = PomodoroPhase.BREAK, running = false, remainingMs = c.breakMin * 60_000L)
            } else {
                c.copy(phase = PomodoroPhase.FOCUS, cycle = c.cycle % c.cycles + 1, running = false, remainingMs = c.focusMin * 60_000L)
            }
            cfg.copy(content = next)
        }
        return finished
    }
}

class ToggleItemAction : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        Logic.toggleItem(context, parameters[Keys.ID] ?: return, parameters[Keys.INDEX] ?: return)
    }
}

class GoalAction : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        Logic.tapGoal(context, parameters[Keys.ID] ?: return, parameters[Keys.INDEX] ?: return)
    }
}

class WeatherRefreshAction : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        Logic.refreshWeather(context, parameters[Keys.ID] ?: return)
    }
}

class UndoWaterAction : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        Logic.undoWater(context, parameters[Keys.ID] ?: return)
    }
}

class AddGlassAction : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        Logic.addWater(context, parameters[Keys.ID] ?: return, parameters[Keys.AMOUNT] ?: 250)
    }
}

class MoodAction : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        Logic.recordMood(context, parameters[Keys.ID] ?: return, parameters[Keys.INDEX] ?: return)
    }
}

class PomodoroToggleAction : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        Logic.pomodoroToggle(context, parameters[Keys.ID] ?: return)
    }
}

class PomodoroResetAction : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        Logic.pomodoroReset(context, parameters[Keys.ID] ?: return)
    }
}
