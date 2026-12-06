package com.example.widgetsapp.widget

import com.example.widgetsapp.model.PetContent
import com.example.widgetsapp.model.PetKind
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PetLogicTest {
    private val H = PetLogic.HOUR
    private val t0 = 1_700_000_000_000L
    private fun cat() = PetLogic.adopt(PetKind.CAT, "Mingau", t0)

    @Test fun adoptStartsHappyWithDefaults() {
        val c = cat()
        assertEquals(6f, c.hunger); assertEquals(6f, c.joy); assertEquals(8f, c.clean)
        assertEquals(PetStatus.HAPPY, PetLogic.status(c))
        assertEquals("Paçoca", PetLogic.adopt(PetKind.DOG, "  ", t0).name)
        assertEquals(14, PetLogic.adopt(PetKind.FISH, "Um nome bem comprido demais", t0).name.length)
    }

    @Test fun evolveDecaysByRatesPerSpecies() {
        // gato: barriga 1/3h, alegria 1/4h, limpeza 1/8h
        val c = PetLogic.evolve(cat(), t0 + 12 * H)
        assertEquals(2f, c.hunger, 0.001f); assertEquals(3f, c.joy, 0.001f); assertEquals(6.5f, c.clean, 0.001f)
        // cachorro: alegria cai 1 a cada 2,5h
        val d = PetLogic.evolve(PetLogic.adopt(PetKind.DOG, "", t0), t0 + 5 * H)
        assertEquals(4f, d.joy, 0.001f)
        // peixe: barriga 1/4h
        val f = PetLogic.evolve(PetLogic.adopt(PetKind.FISH, "", t0), t0 + 8 * H)
        assertEquals(4f, f.hunger, 0.001f)
    }

    @Test fun evolveIsIncrementalAndOrderIndependent() {
        val once = PetLogic.evolve(cat(), t0 + 10 * H)
        val steps = (1..10).fold(cat()) { acc, i -> PetLogic.evolve(acc, t0 + i * H) }
        assertEquals(once.hunger, steps.hunger, 0.001f)
        assertEquals(once.joy, steps.joy, 0.001f)
        assertEquals(once.clean, steps.clean, 0.001f)
    }

    @Test fun clampsAtZeroAndMarksEmptySinceExactly() {
        val c = PetLogic.evolve(cat(), t0 + 20 * H)    // barriga 6 → 0 em 18h
        assertEquals(0f, c.hunger)
        assertEquals(t0 + 18 * H, c.emptySince)
        assertEquals(PetStatus.WEAK, PetLogic.status(c))
        assertEquals(22, PetLogic.hoursLeft(c, t0 + 20 * H))
        assertNull(c.goneAt)
    }

    @Test fun statusPriority() {
        val base = cat()
        assertEquals(PetStatus.HUNGRY, PetLogic.status(base.copy(hunger = 2f, joy = 0f)))
        assertEquals(PetStatus.BORED, PetLogic.status(base.copy(joy = 2f, clean = 0f)))
        assertEquals(PetStatus.DIRTY, PetLogic.status(base.copy(clean = 1f)))
        assertEquals(PetStatus.OK, PetLogic.status(base.copy(joy = 5f)))
        assertEquals(PetMood.SAD, PetLogic.mood(PetStatus.DIRTY))
        assertEquals(PetMood.HAPPY, PetLogic.mood(PetStatus.HAPPY))
    }

    @Test fun fadeGoesDownWhileWeak() {
        val c = PetLogic.evolve(cat(), t0 + 18 * H)
        assertEquals(0.8f, PetLogic.fadeLevel(c, t0 + 19 * H))
        assertEquals(0.6f, PetLogic.fadeLevel(c, t0 + 30 * H))
        assertEquals(0.4f, PetLogic.fadeLevel(c, t0 + 40 * H))
        assertEquals(0.4f, PetLogic.fade(c, t0 + 42 * H), 0.001f)
        assertEquals(1f, PetLogic.fade(cat(), t0))
    }

    @Test fun disappearsAfter24hEmptyEvenIfWorkerIsLate() {
        val c = PetLogic.evolve(cat(), t0 + 100 * H)   // ninguém abriu nada por 100h
        assertEquals(t0 + 42 * H, c.goneAt)          // 18h pra zerar + 24h
        assertEquals(PetStatus.GONE, PetLogic.status(c))
        // depois de desaparecer nada muda e as ações são bloqueadas
        assertEquals(c, PetLogic.evolve(c, t0 + 200 * H))
        assertFalse(PetLogic.feed(c, t0 + 200 * H).accepted)
        assertFalse(PetLogic.play(c, t0 + 200 * H).accepted)
        assertEquals(2, PetLogic.daysTogether(c, t0 + 500 * H))
    }

    @Test fun feedingRules() {
        val full = PetLogic.feed(cat().copy(hunger = 7.5f), t0)
        assertFalse(full.accepted)
        val weak = PetLogic.evolve(cat(), t0 + 20 * H)
        val fed = PetLogic.feed(weak, t0 + 20 * H)
        assertTrue(fed.accepted)
        assertEquals(3f, fed.content.hunger)
        assertNull(fed.content.emptySince)
        assertEquals(t0 + 20 * H, fed.content.lastFedAt)
        assertEquals(t0 + 20 * H, fed.content.updatedAt)
        assertEquals(8f, PetLogic.feed(cat().copy(hunger = 6.5f), t0).content.hunger)
    }

    @Test fun playCleanAndPet() {
        val p = PetLogic.play(cat().copy(joy = 1f), t0).content
        assertEquals(4f, p.joy); assertEquals(5.5f, p.hunger)
        val starving = PetLogic.play(cat().copy(hunger = 0.4f), t0).content
        assertEquals(0f, starving.hunger); assertEquals(t0, starving.emptySince)
        assertEquals(8f, PetLogic.cleanUp(cat().copy(clean = 1f), t0).content.clean)
        // carinho: +1 por toque, no máximo +3 por hora
        var c = cat().copy(joy = 0f)
        repeat(5) { c = PetLogic.pet(c, t0 + it * 1000L).content }
        assertEquals(3f, c.joy, 0.001f)
        c = PetLogic.pet(c, t0 + H + 5000L).content
        assertEquals(4f - (H + 5000L).toFloat() / H / 4f, c.joy, 0.01f)
    }

    @Test fun pauseFreezesTimeAndResumeShifts() {
        val paused = PetLogic.pause(cat(), t0 + 3 * H)
        assertEquals(t0 + 3 * H, paused.pausedAt)
        val later = PetLogic.evolve(paused, t0 + 300 * H)        // em Desativados: não muda
        assertEquals(5f, later.hunger, 0.001f)
        assertNull(later.goneAt)
        val back = PetLogic.resume(later, t0 + 300 * H)
        assertNull(back.pausedAt)
        assertEquals(t0 + 300 * H, back.updatedAt)
        assertEquals(4f, PetLogic.evolve(back, t0 + 303 * H).hunger, 0.001f)
    }

    @Test fun eventsForNotifications() {
        val e = PetLogic.events(cat())
        assertEquals(t0 + 12 * H, e.hungryAt)       // 6 → 2 em 12h
        assertEquals(t0 + 18 * H, e.emptyAt)
        assertEquals(t0 + 36 * H, e.lastHoursAt)    // faltando 6h
        assertEquals(t0 + 42 * H, e.goneAt)
        assertNull(PetLogic.events(PetLogic.pause(cat(), t0)).goneAt)
    }

    @Test fun textsNeverSayDie() {
        val all = buildList {
            PetKind.entries.forEach { k ->
                add(PetLogic.personality(k)); add(PetLogic.fedLine(k, "X")); add(PetLogic.playLine(k, "X"))
                add(PetLogic.cleanLine(k, "X")); add(PetLogic.petLine(k, "X")); add(PetLogic.fullLine(k))
                PetStatus.entries.forEach { s -> add(PetLogic.speech(k, s)); add(PetLogic.shortLabel(k, s)); add(PetLogic.label(PetContent(kind = k), s, 0L)) }
            }
            add(PetLogic.notifHungry("X")); add(PetLogic.notifWeak("X")); add(PetLogic.notifLastHours("X")); add(PetLogic.notifGone("X"))
        }
        all.forEach { assertFalse(it, Regex("morr|mort", RegexOption.IGNORE_CASE).containsMatchIn(it)) }
        assertNotNull(all.firstOrNull { it.contains("desapareceu") })
    }
}
