package com.example.widgetsapp.work

import android.app.NotificationManager
import android.appwidget.AppWidgetManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.widgetsapp.data.Repository
import com.example.widgetsapp.model.CountdownContent
import com.example.widgetsapp.model.MoodContent
import com.example.widgetsapp.model.PomodoroPhase
import com.example.widgetsapp.model.WaterContent
import com.example.widgetsapp.widget.Logic
import com.example.widgetsapp.widget.Widgets
import com.example.widgetsapp.widget.today
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

private fun BroadcastReceiver.async(block: suspend () -> Unit) {
    val pending = goAsync()
    CoroutineScope(Dispatchers.IO).launch {
        try { block() } finally { pending.finish() }
    }
}

/** O launcher avisa aqui quando o usuário confirma "adicionar widget": liga o rascunho do editor ao novo appWidgetId. */
class PinResultReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val id = intent.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID)
        if (id == AppWidgetManager.INVALID_APPWIDGET_ID) return
        async {
            val repo = Repository.get(context)
            repo.adoptPending(id)?.let { cfg ->
                Widgets.refresh(context, cfg)
                Scheduler.onWidgetSaved(context, cfg)
            }
        }
    }
}

class AlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        val id = intent.getIntExtra(Alarms.EXTRA_ID, 0)
        val value = intent.getIntExtra(Alarms.EXTRA_VALUE, 0)
        async {
            val repo = Repository.get(context)
            val settings = repo.settingsNow()
            when (action) {
                Alarms.COUNTDOWN_ZERO -> repo.get(id)?.let { cfg ->
                    val c = cfg.content as? CountdownContent ?: return@let
                    if (settings.notifyCountdown) Notifier.show(context, 1000 + id, Notifier.CH_COUNTDOWN, "🎉 ${c.title}", "A contagem chegou ao fim.")
                    Widgets.refresh(context, cfg)
                }
                Alarms.POMODORO_END -> {
                    val finished = Logic.pomodoroPhaseEnd(context, id)
                    if (finished != null) {
                        val (title, text) = if (finished == PomodoroPhase.FOCUS) "Foco concluído" to "Hora da pausa. Toque ▶ no widget quando estiver pronto."
                        else "Pausa terminou" to "Vamos para o próximo foco?"
                        Notifier.show(context, 2000 + id, Notifier.CH_POMODORO, title, text)
                    }
                }
                Alarms.DAY_TICK -> {
                    Widgets.refreshAll(context)
                    Alarms.schedule(context, Alarms.DAY_TICK, 0, Scheduler.nextMidnight())
                }
                Alarms.WATER_REMIND -> if (settings.waterReminder) {
                    val installedNow = Widgets.installedIds(context)
                    val pending = repo.all().filter { it.id in installedNow && !it.deleted }.any { cfg -> (cfg.content as? WaterContent)?.let { (if (it.date == today()) it.count else 0) < it.goal } == true }
                    if (pending) Notifier.show(
                        context, 3000, Notifier.CH_WATER, "Hora de beber água 💧", "Toque em “+250 ml” para registrar.",
                        listOf(Notifier.action(context, "+250 ml", Alarms.WATER_ADD)),
                    )
                    Alarms.schedule(context, Alarms.WATER_REMIND, 0, Scheduler.nextWater(settings.waterEveryHours))
                }
                Alarms.MOOD_ASK -> if (settings.moodQuestion) {
                    Notifier.show(
                        context, 4000, Notifier.CH_MOOD, "Como foi o seu dia?", "Registre o humor de hoje.",
                        listOf(
                            Notifier.action(context, "😞", Alarms.MOOD_SET, 1),
                            Notifier.action(context, "🙂", Alarms.MOOD_SET, 2),
                            Notifier.action(context, "😄", Alarms.MOOD_SET, 3),
                        ),
                    )
                    Alarms.schedule(context, Alarms.MOOD_ASK, 0, Scheduler.nextAt(settings.moodHour))
                }
                Alarms.WATER_ADD -> {
                    Logic.forAll(context) { w -> (w.content as? WaterContent)?.let { Logic.addWater(context, w.id, it.quick.firstOrNull() ?: 250) } }
                    context.getSystemService(NotificationManager::class.java).cancel(3000)
                }
                Alarms.PET_HUNGRY, Alarms.PET_WEAK, Alarms.PET_LAST_HOURS, Alarms.PET_GONE -> Scheduler.onPetAlarm(context, action, id)
                Alarms.MOOD_SET -> {
                    Logic.forAll(context) { if (it.content is MoodContent) Logic.recordMood(context, it.id, value) }
                    context.getSystemService(NotificationManager::class.java).cancel(4000)
                }
            }
        }
    }
}

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        Scheduler.ensureScheduled(context)
    }
}
