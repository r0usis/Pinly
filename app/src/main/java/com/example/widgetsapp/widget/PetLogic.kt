package com.example.widgetsapp.widget

import com.example.widgetsapp.model.PetContent
import com.example.widgetsapp.model.PetKind
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.min

/** Estado do bichinho, em ordem de prioridade (o primeiro que bater vale). */
enum class PetStatus(val alert: Boolean) {
    WEAK(true),     // barriga == 0: "fraquinho", vai sumindo
    HUNGRY(true),   // barriga <= 2
    BORED(false),   // alegria <= 2
    DIRTY(false),   // limpeza <= 2
    HAPPY(false),   // tudo >= 6
    OK(false),      // o resto
    GONE(false),    // desapareceu
}

/** Expressão do desenho (e qual sequência de quadros o widget usa). */
enum class PetMood(val key: String) { HAPPY("feliz"), NORMAL("normal"), SAD("triste") }

/** Resultado de uma ação: o conteúdo novo e se o bichinho aceitou (ex.: cheio não come). */
data class PetAction(val content: PetContent, val accepted: Boolean)

/**
 * Regras do bichinho virtual. Tudo puro (sem Android), para dar pra testar.
 * O decaimento é calculado sob demanda a partir de [PetContent.updatedAt]: nada de contador rodando.
 */
object PetLogic {
    const val MAX = 8f
    const val HOUR = 3_600_000L
    const val DAY = 24 * HOUR
    /** Barriga zerada por esse tempo = desaparece. */
    const val GONE_AFTER = 24 * HOUR
    /** Aviso de "últimas horas" quando faltam 6h. */
    const val LAST_HOURS = 6 * HOUR
    const val NAME_MAX = 14

    /** Horas para perder 1 copinho de cada medidor. */
    data class Rates(val hunger: Float, val joy: Float, val clean: Float)

    fun rates(k: PetKind) = when (k) {
        PetKind.FISH -> Rates(4f, 6f, 5f)
        PetKind.CAT -> Rates(3f, 4f, 8f)
        PetKind.DOG -> Rates(3f, 2.5f, 6f)
    }

    /** Instante que vale para as contas: parado em [PetContent.pausedAt] enquanto está fora da tela. */
    private fun clock(c: PetContent, now: Long) = c.pausedAt?.let { min(now, it) } ?: now

    /** Aplica o tempo passado desde [PetContent.updatedAt]: medidores caem, marca barriga vazia e desaparecimento. */
    fun evolve(c: PetContent, now: Long): PetContent {
        if (!c.adopted || c.goneAt != null) return c
        val t = clock(c, now)
        if (t <= c.updatedAt) return c
        val r = rates(c.kind)
        val h = (t - c.updatedAt).toDouble() / HOUR
        val hunger = (c.hunger - h / r.hunger).toFloat().coerceIn(0f, MAX)
        val joy = (c.joy - h / r.joy).toFloat().coerceIn(0f, MAX)
        val clean = (c.clean - h / r.clean).toFloat().coerceIn(0f, MAX)
        val emptySince = when {
            c.emptySince != null -> c.emptySince
            hunger <= 0f -> c.updatedAt + (c.hunger * r.hunger * HOUR).toLong()   // o instante exato em que zerou
            else -> null
        }
        val goneAt = emptySince?.let { if (t - it >= GONE_AFTER) it + GONE_AFTER else null }
        return c.copy(hunger = hunger, joy = joy, clean = clean, updatedAt = t, emptySince = emptySince, goneAt = goneAt)
    }

    /** Estado de um conteúdo já evoluído. */
    fun status(c: PetContent): PetStatus = when {
        c.goneAt != null -> PetStatus.GONE
        c.hunger <= 0f -> PetStatus.WEAK
        c.hunger <= 2f -> PetStatus.HUNGRY
        c.joy <= 2f -> PetStatus.BORED
        c.clean <= 2f -> PetStatus.DIRTY
        c.hunger >= 6f && c.joy >= 6f && c.clean >= 6f -> PetStatus.HAPPY
        else -> PetStatus.OK
    }

    fun mood(s: PetStatus) = when (s) {
        PetStatus.HAPPY -> PetMood.HAPPY
        PetStatus.OK, PetStatus.GONE -> PetMood.NORMAL
        else -> PetMood.SAD
    }

    /** Horas com a barriga vazia (0 se não está vazia). */
    fun hoursEmpty(c: PetContent, now: Long): Float =
        c.emptySince?.let { ((clock(c, now) - it).toFloat() / HOUR).coerceIn(0f, 24f) } ?: 0f

    /** Horas que faltam pra desaparecer, arredondado pra cima (mínimo 1). */
    fun hoursLeft(c: PetContent, now: Long): Int = max(1, ceil(24f - hoursEmpty(c, now)).toInt())

    /** Opacidade contínua (app): 1,0 → 0,4 ao longo das 24h fraquinho. */
    fun fade(c: PetContent, now: Long): Float = if (c.goneAt == null && c.emptySince != null) 1f - hoursEmpty(c, now) / 24f * 0.6f else 1f

    /** Opacidade em degraus (widget, que não anima alfa): 0,8 / 0,6 / 0,4. */
    fun fadeLevel(c: PetContent, now: Long): Float {
        if (c.goneAt != null || c.emptySince == null) return 1f
        val h = hoursEmpty(c, now)
        return when { h < 8f -> 0.8f; h < 16f -> 0.6f; else -> 0.4f }
    }

    fun daysTogether(c: PetContent, now: Long): Int = (((c.goneAt ?: now) - c.adoptedAt).coerceAtLeast(0) / DAY).toInt() + 1

    // ───────────── ações (só no app) ─────────────

    fun adopt(kind: PetKind, name: String, now: Long) = PetContent(
        kind = kind, name = cleanName(name, kind), adoptedAt = now,
        hunger = 6f, joy = 6f, clean = 8f, updatedAt = now, lastFedAt = now,
    )

    fun cleanName(name: String, kind: PetKind) = name.trim().take(NAME_MAX).ifEmpty { kind.defaultName }

    /** Alimentar: barriga +3. Se já está com 7,5 ou mais, não come. */
    fun feed(c: PetContent, now: Long): PetAction {
        val e = evolve(c, now)
        if (e.goneAt != null || e.hunger >= 7.5f) return PetAction(e, false)
        return PetAction(e.copy(hunger = min(MAX, e.hunger + 3f), lastFedAt = now, emptySince = null, updatedAt = now), true)
    }

    /** Brincar: alegria +3, mas dá fome (barriga −0,5). */
    fun play(c: PetContent, now: Long): PetAction {
        val e = evolve(c, now)
        if (e.goneAt != null) return PetAction(e, false)
        val hunger = max(0f, e.hunger - 0.5f)
        val emptySince = if (hunger <= 0f) e.emptySince ?: now else null
        return PetAction(e.copy(joy = min(MAX, e.joy + 3f), hunger = hunger, emptySince = emptySince, updatedAt = now), true)
    }

    /** Limpar (aquário, caixinha, banho): limpeza cheia. */
    fun cleanUp(c: PetContent, now: Long): PetAction {
        val e = evolve(c, now)
        if (e.goneAt != null) return PetAction(e, false)
        return PetAction(e.copy(clean = MAX, updatedAt = now), true)
    }

    /** Carinho: alegria +1, no máximo +3 por hora (o carinho sempre é aceito, só para de somar). */
    fun pet(c: PetContent, now: Long): PetAction {
        val e = evolve(c, now)
        if (e.goneAt != null) return PetAction(e, false)
        val fresh = now - e.petWindowStart >= HOUR
        val start = if (fresh) now else e.petWindowStart
        val used = if (fresh) 0f else e.petGain
        val gain = min(1f, 3f - used).coerceAtLeast(0f)
        return PetAction(e.copy(joy = min(MAX, e.joy + gain), petWindowStart = start, petGain = used + gain, updatedAt = now), true)
    }

    /** Saiu da tela inicial: congela o tempo (evolui até agora e marca a pausa). */
    fun pause(c: PetContent, now: Long): PetContent {
        if (!c.adopted || c.goneAt != null || c.pausedAt != null) return c
        return evolve(c, now).let { if (it.goneAt != null) it else it.copy(pausedAt = now) }
    }

    /** Voltou pra tela inicial: o tempo parado não conta. */
    fun resume(c: PetContent, now: Long): PetContent {
        val p = c.pausedAt ?: return c
        val d = (now - p).coerceAtLeast(0)
        return c.copy(updatedAt = c.updatedAt + d, emptySince = c.emptySince?.plus(d), pausedAt = null)
    }

    // ───────────── quando avisar ─────────────

    data class Events(val hungryAt: Long?, val emptyAt: Long?, val lastHoursAt: Long?, val goneAt: Long?)

    /** Próximos instantes importantes, a partir de um conteúdo evoluído e ativo. */
    fun events(c: PetContent): Events {
        if (!c.adopted || c.goneAt != null || c.pausedAt != null) return Events(null, null, null, null)
        val r = rates(c.kind)
        val hungryAt = if (c.hunger > 2f) c.updatedAt + ((c.hunger - 2f) * r.hunger * HOUR).toLong() else null
        val emptyAt = c.emptySince ?: (c.updatedAt + (c.hunger * r.hunger * HOUR).toLong())
        return Events(hungryAt, if (c.emptySince == null) emptyAt else null, emptyAt + GONE_AFTER - LAST_HOURS, emptyAt + GONE_AFTER)
    }

    // ───────────── textos ─────────────

    fun personality(k: PetKind) = when (k) {
        PetKind.FISH -> "Tranquilo. Come pouco, mas não abre mão de aquário limpo."
        PetKind.CAT -> "Independente. Quer carinho, mas no tempo dele."
        PetKind.DOG -> "Energia infinita. Precisa brincar todo santo dia."
    }

    fun dirtyLabel(k: PetKind) = when (k) { PetKind.FISH -> "aquário sujo"; PetKind.CAT -> "caixinha suja"; PetKind.DOG -> "precisa de banho" }
    fun dirtySpeech(k: PetKind) = when (k) { PetKind.FISH -> "Esse aquário tá turvo…"; PetKind.CAT -> "Essa caixinha… sério?"; PetKind.DOG -> "Tô cheirando a cachorro." }
    fun playLabel(k: PetKind) = when (k) { PetKind.FISH -> "Bolhas"; PetKind.CAT -> "Novelo"; PetKind.DOG -> "Bolinha" }
    fun cleanLabel(k: PetKind) = when (k) { PetKind.FISH -> "Limpar"; PetKind.CAT -> "Caixinha"; PetKind.DOG -> "Banho" }

    /** Rótulo do widget M (e pílula no app). */
    fun label(c: PetContent, s: PetStatus, now: Long) = when (s) {
        PetStatus.WEAK -> "fraquinho · some em ${hoursLeft(c, now)}h"
        PetStatus.HUNGRY -> "com fome! me alimenta"
        PetStatus.BORED -> "entediado, brinca comigo?"
        PetStatus.DIRTY -> dirtyLabel(c.kind)
        PetStatus.HAPPY -> "feliz da vida"
        PetStatus.OK -> "de boa"
        PetStatus.GONE -> "desapareceu"
    }

    /** Rótulo curto (widget P e pílula do palco). */
    fun shortLabel(k: PetKind, s: PetStatus) = when (s) {
        PetStatus.WEAK -> "tô sumindo…"
        PetStatus.HUNGRY -> "com fome!"
        PetStatus.BORED -> "entediado"
        PetStatus.DIRTY -> dirtyLabel(k)
        PetStatus.HAPPY -> "feliz da vida"
        PetStatus.OK -> "de boa"
        PetStatus.GONE -> "desapareceu"
    }

    /** Pílula de estado no palco do app. */
    fun pillLabel(s: PetStatus) = when (s) {
        PetStatus.WEAK -> "fraquinho"
        PetStatus.HUNGRY -> "com fome"
        PetStatus.BORED -> "entediado"
        PetStatus.DIRTY -> "sujinho"
        PetStatus.HAPPY -> "feliz da vida"
        PetStatus.OK -> "de boa"
        PetStatus.GONE -> "desapareceu"
    }

    /** Fala do bichinho na apresentação (tutorial). */
    fun hello(k: PetKind) = when (k) {
        PetKind.FISH -> "Blub! Eu nado no seu widget."
        PetKind.CAT -> "Oi. Eu moro no seu widget. Traz sachê?"
        PetKind.DOG -> "Oi oi oi! Bora brincar?!"
    }

    fun speech(k: PetKind, s: PetStatus) = when (s) {
        PetStatus.WEAK -> "Tô ficando transparente…"
        PetStatus.HUNGRY -> "Tô com fome…"
        PetStatus.BORED -> "Brinca comigo?"
        PetStatus.DIRTY -> dirtySpeech(k)
        PetStatus.HAPPY -> "Melhor dia da vida!"
        PetStatus.OK -> "Tô de boa."
        PetStatus.GONE -> ""
    }

    fun fedLine(k: PetKind, n: String) = when (k) {
        PetKind.FISH -> "$n abocanhou os flocos. Blub!"
        PetKind.CAT -> "$n comeu o sachê inteiro e fingiu que não."
        PetKind.DOG -> "$n comeu em 3 segundos. Recorde!"
    }
    fun playLine(k: PetKind, n: String) = when (k) {
        PetKind.FISH -> "Vocês brincaram de seguir o dedo no vidro."
        PetKind.CAT -> "Novelo destruído. $n venceu."
        PetKind.DOG -> "Bolinha buscada 47 vezes."
    }
    fun cleanLine(k: PetKind, n: String) = when (k) {
        PetKind.FISH -> "Aquário brilhando. $n agradece."
        PetKind.CAT -> "Caixinha limpa. $n aprova (em silêncio)."
        PetKind.DOG -> "Banho tomado. Agora ele quer rolar na grama."
    }
    fun petLine(k: PetKind, n: String) = when (k) {
        PetKind.FISH -> "$n fez uma bolhinha pra você."
        PetKind.CAT -> "Ronrom nível máximo."
        PetKind.DOG -> "Rabinho a mil por hora."
    }
    fun fullLine(k: PetKind) = when (k) {
        PetKind.FISH -> "Tô cheio, blub. Depois eu como mais."
        PetKind.CAT -> "Já comi. Não insista."
        PetKind.DOG -> "Cheio! (mentira, mas melhor não.)"
    }

    // notificações
    fun notifHungry(n: String) = "$n tá com fome"
    fun notifWeak(n: String) = "$n tá fraquinho. Alimente nas próximas 24h"
    fun notifLastHours(n: String) = "Últimas horas pra salvar o $n"
    fun notifGone(n: String) = "$n desapareceu. Que tal adotar outro?"
}
