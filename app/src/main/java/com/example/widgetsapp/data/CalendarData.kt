package com.example.widgetsapp.data

import android.content.Context
import com.example.widgetsapp.model.Birthday
import com.example.widgetsapp.model.CalendarContent
import com.example.widgetsapp.model.ChecklistContent
import com.example.widgetsapp.model.CountdownContent
import com.example.widgetsapp.model.GoalsContent
import com.example.widgetsapp.model.NoteContent
import com.example.widgetsapp.model.WaterContent
import com.example.widgetsapp.ui.Tk
import com.example.widgetsapp.widget.Widgets
import com.example.widgetsapp.widget.today
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit

/** Tipos de lembrete do calendário; a cor é a do ponto na grade. */
enum class EventKind(val label: String, val color: Long) {
    CONTAGEM("contagem", Tk.DOT_CONTAGEM),
    NOTA("nota", Tk.DOT_NOTA),
    ROTINA("rotina", Tk.DOT_ROTINA),
    ANIVERSARIO("aniversário", Tk.DOT_ANIVERSARIO),
    FERIADO("feriado", Tk.DOT_FERIADO),
}

data class CalEvent(
    val date: LocalDate,
    val title: String,
    val kind: EventKind,
    val atMillis: Long? = null,
    val detail: String? = null,
    val challengeEnd: Boolean = false,
)

/** Desafio ativo: uma contagem regressiva com "progresso desde…". A faixa vai do início até hoje. */
data class Challenge(val start: LocalDate, val end: LocalDate, val name: String, val title: String)

/**
 * Tudo o que o calendário mostra, montado a partir do que o app já guarda: contagens, notas com data,
 * rotinas (checklist, metas, água), aniversários, feriados nacionais e (opcional) o calendário do aparelho.
 */
class CalendarData(
    val events: Map<LocalDate, List<CalEvent>>,
    val challenge: Challenge?,
    val today: LocalDate,
    val now: Long,
) {
    fun on(d: LocalDate): List<CalEvent> = events[d].orEmpty()

    fun kindsOn(d: LocalDate): List<EventKind> = on(d).map { it.kind }.distinct().sortedBy { it.ordinal }.take(3)

    fun isHoliday(d: LocalDate) = on(d).any { it.kind == EventKind.FERIADO }

    /** Dia dentro da faixa do desafio (do início até hoje). */
    fun inBand(d: LocalDate) = challenge != null && !d.isBefore(challenge.start) && !d.isAfter(today) && !today.isBefore(challenge.start)

    fun challengeDay(): Int? = challenge?.takeIf { !today.isBefore(it.start) }?.let { (ChronoUnit.DAYS.between(it.start, today) + 1).toInt() }
    fun challengeTotal(): Int? = challenge?.let { ChronoUnit.DAYS.between(it.start, it.end).toInt().coerceAtLeast(1) }
    fun daysLeft(): Int? = challenge?.let { ChronoUnit.DAYS.between(today, it.end).toInt().coerceAtLeast(0) }

    /** Próximos lembretes (sem rotinas, que são diárias), do mais perto para o mais longe. */
    fun upcoming(n: Int): List<CalEvent> = events.values.flatten()
        .filter { it.kind != EventKind.ROTINA && (it.date.isAfter(today) || (it.date == today && (it.atMillis == null || it.atMillis >= now))) }
        .sortedWith(compareBy({ it.date }, { it.atMillis ?: 0L }))
        .take(n)

    /** "em 5d 22h", "em 20 dias", "amanhã", "hoje". */
    fun inText(e: CalEvent): String {
        val n = ChronoUnit.DAYS.between(today, e.date)
        return when {
            n <= 0 -> "hoje"
            n == 1L -> "amanhã"
            n < 7 && e.atMillis != null -> {
                val ms = (e.atMillis - now).coerceAtLeast(0)
                "em ${ms / DAY_MS}d ${(ms % DAY_MS) / HOUR_MS}h"
            }
            else -> "em $n dias"
        }
    }

    fun kindLabel(e: CalEvent) = if (e.challengeEnd) "fim do desafio" else e.kind.label

    companion object {
        private const val DAY_MS = 86_400_000L
        private const val HOUR_MS = 3_600_000L

        suspend fun load(context: Context, now: Long = System.currentTimeMillis()): CalendarData = withContext(Dispatchers.IO) {
            val zone = ZoneId.systemDefault()
            val today = Instant.ofEpochMilli(now).atZone(zone).toLocalDate()
            val repo = Repository.get(context)
            val settings = repo.settingsNow()
            val installed = Widgets.installedIds(context)
            val configs = repo.all().filter { it.id in installed && !it.deleted }
            val out = mutableListOf<CalEvent>()

            // Contagens regressivas (+ desafio)
            var challenge: Challenge? = null
            configs.forEach { cfg ->
                val c = cfg.content as? CountdownContent ?: return@forEach
                val date = Instant.ofEpochMilli(c.targetMillis).atZone(zone).toLocalDate()
                val start = c.startMillis?.let { Instant.ofEpochMilli(it).atZone(zone).toLocalDate() }
                val isChallenge = start != null && !date.isBefore(today) && !start.isAfter(date)
                out += CalEvent(date, c.title, EventKind.CONTAGEM, c.targetMillis, challengeEnd = isChallenge)
                if (isChallenge && (challenge == null || date.isBefore(challenge!!.end))) {
                    challenge = Challenge(start!!, date, c.challengeName.ifBlank { "desafio" }, c.title)
                }
            }

            // Notas com data
            configs.forEach { cfg ->
                val n = cfg.content as? NoteContent ?: return@forEach
                val date = runCatching { LocalDate.parse(n.date) }.getOrNull() ?: return@forEach
                out += CalEvent(date, n.title.ifBlank { n.body.lineSequence().firstOrNull().orEmpty().ifBlank { "Nota" } }, EventKind.NOTA)
            }

            // Rotinas: valem para hoje
            configs.forEach { cfg ->
                when (val c = cfg.content) {
                    is WaterContent -> {
                        val count = if (c.date == today().toString() || c.date == today.toString()) c.count else 0
                        out += CalEvent(today, "Beber ${com.example.widgetsapp.model.mlLabel(c.goal)} de água", EventKind.ROTINA, detail = "${com.example.widgetsapp.model.mlLabel(count)} de ${com.example.widgetsapp.model.mlLabel(c.goal)}")
                    }
                    is GoalsContent -> c.goals.forEach { g ->
                        val n = if (c.date == today.toString()) g.count else 0
                        out += CalEvent(today, g.name, EventKind.ROTINA, detail = "$n/${g.target}")
                    }
                    is ChecklistContent -> c.items.forEach { i ->
                        out += CalEvent(today, i.text, EventKind.ROTINA, detail = if (i.done) "feito" else null)
                    }
                    else -> {}
                }
            }

            // Aniversários (repetem todo ano) e feriados nacionais, de um ano atrás até dois à frente
            for (y in (today.year - 1)..(today.year + 2)) {
                settings.birthdays.forEach { out += birthdayEvent(it, y) ?: return@forEach }
                out += holidays(y)
            }

            // Calendário do aparelho (opcional)
            if (settings.phoneCalendar || configs.any { (it.content as? CalendarContent)?.showEvents == true }) {
                CalendarEvents.eventsBetween(context, today.minusDays(60), today.plusDays(400)).forEach { (d, t) ->
                    out += CalEvent(d, t, EventKind.NOTA, detail = "agenda do celular")
                }
            }
            CalendarData(out.groupBy { it.date }, challenge, today, now)
        }

        private fun birthdayEvent(b: Birthday, year: Int): CalEvent? {
            val date = runCatching { LocalDate.of(year, b.month, b.day) }.getOrNull()
                ?: runCatching { LocalDate.of(year, 2, 28) }.getOrNull() ?: return null // 29/fev em ano não bissexto
            val age = b.year?.let { year - it }?.takeIf { it > 0 }
            return CalEvent(date, "Aniversário de ${b.name}", EventKind.ANIVERSARIO, detail = age?.let { "$it anos" })
        }

        /** Feriados nacionais do Brasil (os móveis saem da Páscoa) + as vésperas de Natal e Ano-Novo. */
        fun holidays(y: Int): List<CalEvent> {
            val easter = easter(y)
            fun h(d: LocalDate, t: String) = CalEvent(d, t, EventKind.FERIADO)
            return listOf(
                h(LocalDate.of(y, 1, 1), "Confraternização Universal"),
                h(easter.minusDays(2), "Sexta-feira Santa"),
                h(LocalDate.of(y, 4, 21), "Tiradentes"),
                h(LocalDate.of(y, 5, 1), "Dia do Trabalho"),
                h(LocalDate.of(y, 9, 7), "Independência do Brasil"),
                h(LocalDate.of(y, 10, 12), "Nossa Sra. Aparecida"),
                h(LocalDate.of(y, 11, 2), "Finados"),
                h(LocalDate.of(y, 11, 15), "Proclamação da República"),
                h(LocalDate.of(y, 11, 20), "Consciência Negra"),
                h(LocalDate.of(y, 12, 24), "Véspera de Natal"),
                h(LocalDate.of(y, 12, 25), "Natal"),
                h(LocalDate.of(y, 12, 31), "Véspera de Ano-Novo"),
            )
        }

        /** Domingo de Páscoa (algoritmo de Meeus/Jones/Butcher). */
        fun easter(y: Int): LocalDate {
            val a = y % 19; val b = y / 100; val c = y % 100
            val d = b / 4; val e = b % 4; val f = (b + 8) / 25; val g = (b - f + 1) / 3
            val h = (19 * a + b - d - g + 15) % 30
            val i = c / 4; val k = c % 4
            val l = (32 + 2 * e + 2 * i - h - k) % 7
            val m = (a + 11 * h + 22 * l) / 451
            val month = (h + l - 7 * m + 114) / 31
            val day = (h + l - 7 * m + 114) % 31 + 1
            return LocalDate.of(y, month, day)
        }
    }
}
