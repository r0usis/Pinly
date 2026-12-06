package com.example.widgetsapp.work

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.example.widgetsapp.data.PhotoStore
import com.example.widgetsapp.data.Repository
import com.example.widgetsapp.model.AppSettings
import com.example.widgetsapp.model.CountdownContent
import com.example.widgetsapp.model.PetContent
import com.example.widgetsapp.model.PhotoContent
import com.example.widgetsapp.model.PomodoroContent
import com.example.widgetsapp.model.WidgetConfig
import com.example.widgetsapp.widget.Logic
import com.example.widgetsapp.widget.PetLogic
import com.example.widgetsapp.widget.Widgets
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.util.concurrent.TimeUnit

/**
 * Relógio dos widgets:
 *  • WorkManager (15 min): redesenha contagens/calendário/citação e troca as fotos no intervalo;
 *  • AlarmManager: meia-noite (virada de dia), fim da contagem, fim do pomodoro e lembretes.
 */
object Scheduler {
    private const val TICK = "quadro_tick"
    private const val RESYNC = "quadro_resync"

    fun ensureScheduled(context: Context) {
        val wm = WorkManager.getInstance(context)
        wm.enqueueUniquePeriodicWork(TICK, ExistingPeriodicWorkPolicy.KEEP, PeriodicWorkRequestBuilder<TickWorker>(15, TimeUnit.MINUTES).build())
        resync(context)
    }

    fun resync(context: Context) {
        WorkManager.getInstance(context).enqueueUniqueWork(RESYNC, ExistingWorkPolicy.REPLACE, OneTimeWorkRequestBuilder<ResyncWorker>().build())
    }

    fun applySettings(context: Context, settings: AppSettings) = resync(context)

    fun onWidgetSaved(context: Context, cfg: WidgetConfig) = resync(context)

    /** Widget saiu da tela inicial (mas continua na galeria): só para os alarmes dele; fotos e conteúdo ficam. */
    fun onWidgetDeactivated(context: Context, cfg: WidgetConfig) {
        Alarms.cancel(context, Alarms.COUNTDOWN_ZERO, cfg.id)
        Alarms.cancel(context, Alarms.POMODORO_END, cfg.id)
        Alarms.PET_ALL.forEach { Alarms.cancel(context, it, cfg.id) }
    }

    /** Widget excluído de vez (pela galeria): apaga também as fotos. */
    fun onWidgetRemoved(context: Context, cfg: WidgetConfig) {
        Alarms.cancel(context, Alarms.COUNTDOWN_ZERO, cfg.id)
        Alarms.cancel(context, Alarms.POMODORO_END, cfg.id)
        Alarms.PET_ALL.forEach { Alarms.cancel(context, it, cfg.id) }
        (cfg.content as? PhotoContent)?.photos?.forEach { PhotoStore.delete(it) }
    }

    fun nextMidnight(): Long =
        LocalDate.now().plusDays(1).atTime(0, 1).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()

    /** Próxima ocorrência de [hour]:00 (hoje, se ainda não passou; senão amanhã). */
    fun nextAt(hour: Int): Long {
        val zone = ZoneId.systemDefault()
        var t = LocalDate.now().atTime(LocalTime.of(hour, 0)).atZone(zone)
        if (t.toInstant().toEpochMilli() <= System.currentTimeMillis()) t = t.plusDays(1)
        return t.toInstant().toEpochMilli()
    }

    /** Próximo lembrete de água: daqui a [hours]h, mas sem acordar ninguém de madrugada (só entre 8h e 22h). */
    fun nextWater(hours: Int): Long {
        val zone = ZoneId.systemDefault()
        val t = java.time.ZonedDateTime.now(zone).plusHours(hours.toLong())
        return if (t.hour in 8..21) t.toInstant().toEpochMilli() else nextAt(8)
    }

    /** Recria todos os alarmes a partir do estado salvo (após boot, mudança de ajustes ou widget novo). */
    suspend fun applyAll(context: Context) {
        val repo = Repository.get(context)
        val settings = repo.settingsNow()
        val now = System.currentTimeMillis()
        val installed = Widgets.installedIds(context)

        repo.all().filter { it.id in installed && !it.deleted }.forEach { cfg ->
            when (val c = cfg.content) {
                is CountdownContent ->
                    if (settings.notifyCountdown && c.targetMillis > now) Alarms.schedule(context, Alarms.COUNTDOWN_ZERO, cfg.id, c.targetMillis)
                    else Alarms.cancel(context, Alarms.COUNTDOWN_ZERO, cfg.id)
                is PomodoroContent -> if (c.running) {
                    if (c.endAtMillis > now) Alarms.schedule(context, Alarms.POMODORO_END, cfg.id, c.endAtMillis, exact = true)
                    else Logic.pomodoroPhaseEnd(context, cfg.id)
                }
                is PetContent -> schedulePet(context, cfg.id, PetLogic.evolve(c, now), now)
                else -> {}
            }
        }

        if (settings.waterReminder) Alarms.schedule(context, Alarms.WATER_REMIND, 0, nextWater(settings.waterEveryHours))
        else Alarms.cancel(context, Alarms.WATER_REMIND, 0)
        if (settings.moodQuestion) Alarms.schedule(context, Alarms.MOOD_ASK, 0, nextAt(settings.moodHour))
        else Alarms.cancel(context, Alarms.MOOD_ASK, 0)
        Alarms.schedule(context, Alarms.DAY_TICK, 0, nextMidnight())
    }

    /**
     * Alarmes do bichinho: fome, barriga vazia (fraquinho), últimas horas e desaparecimento. Só os que ainda vão
     * acontecer: assim um aviso nunca se repete. Eles também redesenham o widget, mesmo com os lembretes desligados.
     */
    private fun schedulePet(context: Context, id: Int, c: PetContent, now: Long) {
        val ev = PetLogic.events(c)
        listOf(
            Alarms.PET_HUNGRY to ev.hungryAt, Alarms.PET_WEAK to ev.emptyAt,
            Alarms.PET_LAST_HOURS to ev.lastHoursAt, Alarms.PET_GONE to ev.goneAt,
        ).forEach { (action, at) ->
            if (at != null && at > now) Alarms.schedule(context, action, id, at) else Alarms.cancel(context, action, id)
        }
    }

    /** Disparo de um alarme do bichinho: atualiza o estado, redesenha e avisa (se ainda vale e se está ligado). */
    suspend fun onPetAlarm(context: Context, action: String, id: Int) {
        val repo = Repository.get(context)
        val cfg = repo.get(id) ?: return
        val c0 = cfg.content as? PetContent ?: return
        if (cfg.deleted || id !in Widgets.installedIds(context)) return
        val now = System.currentTimeMillis()
        val c = PetLogic.evolve(c0, now)
        val saved = if (c != c0) repo.update(id) { it.copy(content = c) } ?: cfg else cfg
        Widgets.refresh(context, saved)
        if (!repo.settingsNow().petReminders) return
        val name = c.name.ifEmpty { c.kind.defaultName }
        val alive = c.goneAt == null
        val msg = when (action) {
            Alarms.PET_HUNGRY -> if (alive && c.hunger <= 2f && c.emptySince == null) PetLogic.notifHungry(name) to "Toque pra alimentar."
            else null
            Alarms.PET_WEAK -> if (alive && c.emptySince != null) PetLogic.notifWeak(name) to "Toque pra alimentar."
            else null
            Alarms.PET_LAST_HOURS -> if (alive && c.emptySince != null) PetLogic.notifLastHours(name) to "Sem comida, ele desaparece em ${PetLogic.hoursLeft(c, now)}h."
            else null
            Alarms.PET_GONE -> if (!alive) PetLogic.notifGone(name) to "Toque pra adotar outro bichinho."
            else null
            else -> null
        } ?: return
        Notifier.show(
            context, 5_000_000 + id, Notifier.CH_PET, msg.first, msg.second,
            target = com.example.widgetsapp.ui.QuadroActivity.editIntent(context, id),
        )
    }

    /** Passo periódico: troca de foto no intervalo configurado e redesenho geral. */
    suspend fun tick(context: Context) {
        val repo = Repository.get(context)
        val now = System.currentTimeMillis()
        // bichinho: grava o estado evoluído (o widget já calcula na hora, mas a galeria e os alarmes leem o salvo)
        val installed = Widgets.installedIds(context)
        repo.all().filter { it.id in installed && !it.deleted }.forEach { cfg ->
            val c = cfg.content as? PetContent ?: return@forEach
            val e = PetLogic.evolve(c, now)
            if (e != c) repo.update(cfg.id) { w -> (w.content as? PetContent)?.let { w.copy(content = PetLogic.evolve(it, now)) } ?: w }
        }
        repo.all().forEach { cfg ->
            val c = cfg.content as? PhotoContent ?: return@forEach
            if (c.photos.size > 1 && now - c.lastChangeMillis >= c.intervalMin * 60_000L) {
                repo.update(cfg.id) { it.copy(content = c.copy(index = (c.index + 1) % c.photos.size, lastChangeMillis = now)) }
            }
        }
        com.example.widgetsapp.data.Weather.refreshAll(context)
        Widgets.refreshAll(context)
    }
}

class TickWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        Scheduler.tick(applicationContext)
        return Result.success()
    }
}

class ResyncWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        Scheduler.applyAll(applicationContext)
        com.example.widgetsapp.data.Weather.refreshAll(applicationContext)
        Widgets.refreshAll(applicationContext)
        return Result.success()
    }
}
