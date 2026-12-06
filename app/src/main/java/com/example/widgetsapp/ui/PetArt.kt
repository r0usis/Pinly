package com.example.widgetsapp.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.VectorPainter
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.unit.Dp
import androidx.compose.runtime.withFrameMillis
import com.example.widgetsapp.model.PetKind
import com.example.widgetsapp.widget.PetMood
import kotlin.math.PI
import kotlin.math.cos

/** Reação animada a uma ação no app: pulinho + partículas. */
enum class PetReaction { FOOD, PLAY, CLEAN, PET }

/**
 * O bichinho desenhado em Compose, com as mesmas formas e tempos do PetFigure (base 120x120).
 * [mood] null = desapareceu (cinza, 20% e parado). No widget, o desenho equivalente são os frames gerados
 * por tools/gen_pet_frames.py.
 */
@Composable
fun PetArt(
    kind: PetKind,
    mood: PetMood?,
    size: Dp,
    modifier: Modifier = Modifier,
    fade: Float = 1f,
    reaction: PetReaction? = null,
    reactKey: Int = 0,
) {
    val gone = mood == null
    val time by produceState(0L, gone) {
        if (gone) return@produceState
        val start = withFrameMillis { it }
        while (true) withFrameMillis { value = it - start }
    }
    var reactAt by remember { mutableLongStateOf(-10_000L) }
    LaunchedEffect(reactKey) { if (reactKey > 0) reactAt = time }
    val heart = rememberVectorPainter(Icons.Rounded.Favorite)
    val spark = rememberVectorPainter(Icons.Rounded.AutoAwesome)
    Canvas(modifier.size(size).graphicsLayer { alpha = if (gone) 0.2f else fade }) {
        val k = this.size.width / 120f
        scale(k, k, pivot = Offset.Zero) {
            Art(this, kind, mood ?: PetMood.NORMAL, gone, if (gone) 0L else time).draw(
                if (reaction != null && !gone) (time - reactAt).coerceAtLeast(0L) else Long.MAX_VALUE,
            )
            if (reaction != null && !gone) particles(kind, reaction, time - reactAt, heart, spark)
        }
    }
}

// ───────────── tempo ─────────────

/** Fase 0..1 num ciclo de [period] ms. */
private fun phase(t: Long, period: Long) = (t % period).toFloat() / period
/** Keyframes "0%/100% = a, 50% = b" com ease-in-out: 0 → 1 → 0. */
private fun wave(u: Float) = ((1 - cos(2 * PI * u)) / 2).toFloat()
private fun easeIO(u: Float) = ((1 - cos(PI * u.coerceIn(0f, 1f))) / 2).toFloat()
private fun lerp(a: Float, b: Float, k: Float) = a + (b - a) * k

private fun gray(c: Color): Color {
    val v = 0.2126f * c.red + 0.7152f * c.green + 0.0722f * c.blue
    return Color(v, v, v, c.alpha)
}

// ───────────── desenho ─────────────

private class Art(val ds: DrawScope, val kind: PetKind, val mood: PetMood, val gone: Boolean, val t: Long) {
    val ink = Tk.ink
    val sad = mood == PetMood.SAD
    val happy = mood == PetMood.HAPPY

    fun col(v: Long, a: Float = 1f) = (if (gone) gray(Tk.c(v)) else Tk.c(v)).copy(alpha = a)
    fun col(c: Color) = if (gone) gray(c) else c

    /** border-radius do CSS ("50% 50% 44% 44% / 56% 56% 44% 44%", px ou %) em 4 cantos (x, y). */
    fun radii(spec: String, w: Float, h: Float): List<CornerRadius> {
        fun one(tok: String, l: Float) = if (tok.endsWith("%")) tok.dropLast(1).toFloat() / 100f * l else tok.removeSuffix("px").toFloat()
        fun four(s: String): List<String> {
            val p = s.trim().split(Regex("\\s+"))
            return when (p.size) { 1 -> List(4) { p[0] }; 2 -> listOf(p[0], p[1], p[0], p[1]); 3 -> listOf(p[0], p[1], p[2], p[1]); else -> p }
        }
        val parts = spec.split("/")
        val hs = four(parts[0]); val vs = if (parts.size > 1) four(parts[1]) else hs
        return List(4) { CornerRadius(one(hs[it], w), one(vs[it], h)) }
    }

    fun box(x: Float, y: Float, w: Float, h: Float, r: String, c: Color) {
        val rr = radii(r, w, h)
        val p = Path().apply { addRoundRect(RoundRect(x, y, x + w, y + h, rr[0], rr[1], rr[2], rr[3])) }
        ds.drawPath(p, c)
    }
    fun box(x: Float, y: Float, w: Float, h: Float, r: Float, c: Color) = box(x, y, w, h, "${r}px", c)
    fun oval(x: Float, y: Float, w: Float, h: Float, c: Color) = ds.drawOval(c, Offset(x, y), Size(w, h))
    fun arc(cx: Float, cy: Float, r: Float, a0: Float, a1: Float, sw: Float) =
        ds.drawArc(col(ink), a0, a1 - a0, false, Offset(cx - r, cy - r), Size(2 * r, 2 * r), style = Stroke(sw, cap = StrokeCap.Round))
    fun poly(x: Float, y: Float, w: Float, h: Float, pts: List<Pair<Float, Float>>, c: Color) {
        val p = Path()
        pts.forEachIndexed { i, (px, py) -> if (i == 0) p.moveTo(x + px * w, y + py * h) else p.lineTo(x + px * w, y + py * h) }
        p.close(); ds.drawPath(p, c)
    }
    inline fun rot(deg: Float, px: Float, py: Float, block: () -> Unit) = ds.rotate(deg, Offset(px, py)) { block() }

    fun blinkY(period: Long): Float {
        if (gone) return 1f
        val u = phase(t, period)
        return when {
            u < 0.93f -> 1f
            u < 0.96f -> lerp(1f, 0.12f, (u - 0.93f) / 0.03f)
            else -> lerp(0.12f, 1f, (u - 0.96f) / 0.04f)
        }
    }

    fun eyes(y: Float, xs: List<Float>) {
        val by = blinkY(4200)
        xs.forEachIndexed { i, x ->
            if (happy) { arc(x, y + 2, 4.5f, -140f, -40f, 3f); return@forEachIndexed }
            ds.scale(1f, by, Offset(x, y)) {
                oval(x - 4.5f, y - 5f, 9f, 10f, col(ink))
                oval(x - 2.5f, y - 3f, 3f, 3f, col(Color.White))
            }
            if (sad) rot(if (i == 0) -18f else 18f, x, y - 9.75f) { box(x - 6, y - 11, 12f, 2.5f, 2f, col(ink)) }
        }
    }

    fun mouth(x: Float, y: Float) {
        if (sad) { arc(x, y + 7, 3.75f, -150f, -30f, 2.5f); return }
        val w = if (happy) 12f else 8f
        val r = w / 2
        arc(x, y + (w / 2 + 1) - r, r - 1.25f, 30f, 150f, 2.5f)
    }

    fun cheeks(y: Float, a: Float, b: Float) {
        oval(a, y, 11f, 6f, col(Tk.PET_CHEEK, 0.4f)); oval(b, y, 11f, 6f, col(Tk.PET_CHEEK, 0.4f))
    }

    fun cat() {
        val tail = if (gone) 0f else lerp(-14f, 16f, wave(phase(t, 2800)))
        rot(tail, 80f, 83.5f) { box(80f, 78f, 34f, 11f, 6f, col(Tk.PET_CAT_DARK)) }
        rot(45f, 40f, 38f) { box(27f, 25f, 26f, 26f, 5f, col(Tk.PET_CAT_BODY)) }
        rot(45f, 80f, 38f) { box(67f, 25f, 26f, 26f, 5f, col(Tk.PET_CAT_BODY)) }
        rot(45f, 40f, 38f) { box(34f, 32f, 12f, 12f, 3f, col(Tk.PET_CAT_INNER)) }
        rot(45f, 80f, 38f) { box(74f, 32f, 12f, 12f, 3f, col(Tk.PET_CAT_INNER)) }
        box(18f, 34f, 84f, 76f, "50% 50% 44% 44% / 56% 56% 44% 44%", col(Tk.PET_CAT_BODY))
        box(53.5f, 37f, 4f, 11f, 2f, col(Tk.PET_CAT_DARK))
        box(62.5f, 37f, 4f, 11f, 2f, col(Tk.PET_CAT_DARK))
        oval(38f, 76f, 44f, 30f, col(Tk.PET_CAT_LIGHT))
        eyes(60f, listOf(44f, 76f))
        cheeks(68f, 29f, 80f)
        box(57f, 66f, 6f, 4.5f, "50% 50% 60% 60%", col(Tk.ACCENT))
        mouth(60f, 70.5f)
        oval(33f, 103f, 17f, 9f, col(Tk.PET_CAT_LIGHT))
        oval(70f, 103f, 17f, 9f, col(Tk.PET_CAT_LIGHT))
    }

    fun dog() {
        val ear = "50% 50% 50% 50% / 40% 40% 60% 60%"
        val tail = when {
            gone -> 0f
            sad -> lerp(-14f, 16f, wave(phase(t, 3400)))
            else -> lerp(-24f, 18f, wave(phase(t, 450)))
        }
        val e = if (gone) 0f else wave(phase(t, 3200))
        rot(tail, 86f, 77f) { box(86f, 72f, 24f, 10f, 6f, col(Tk.PET_DOG_BODY)) }
        box(18f, 34f, 84f, 76f, "48% 48% 44% 44% / 52% 52% 48% 48%", col(Tk.PET_DOG_BODY))
        oval(64f, 38f, 24f, 19f, col(Tk.PET_DOG_SPOT))
        rot(lerp(16f, 7f, e), 21f, 42f) { box(10f, 38f, 22f, 40f, ear, col(Tk.PET_DOG_DARK)) }
        rot(lerp(-16f, -7f, e), 99f, 42f) { box(88f, 38f, 22f, 40f, ear, col(Tk.PET_DOG_DARK)) }
        oval(39f, 64f, 42f, 30f, col(Tk.PET_DOG_LIGHT))
        eyes(56f, listOf(42f, 78f))
        cheeks(70f, 26f, 83f)
        box(53f, 64f, 14f, 9f, "50% 50% 45% 45%", col(ink))
        mouth(60f, 75f)
        if (happy) box(56.5f, 80f, 7f, 8f, "0 0 4px 4px", col(Tk.PET_TONGUE))
        oval(33f, 103f, 17f, 9f, col(Tk.PET_DOG_LIGHT))
        oval(70f, 103f, 17f, 9f, col(Tk.PET_DOG_LIGHT))
    }

    fun fish() {
        val fin = if (gone) 0f else lerp(-10f, 10f, wave(phase(t, 1100)))
        val fin2 = if (gone) 0f else lerp(-10f, 10f, wave(phase(t, 1400)))
        rot(fin, 82f, 62f) { poly(82f, 42f, 30f, 40f, listOf(0f to .5f, 1f to 0f, .82f to .5f, 1f to 1f), col(Tk.PET_FISH_DARK)) }
        poly(44f, 29f, 30f, 18f, listOf(0f to 1f, .35f to 0f, 1f to 1f), col(Tk.PET_FISH_DARK))
        box(20f, 38f, 68f, 48f, "52% 46% 46% 52% / 50% 50% 50% 50%", col(Tk.PET_FISH_BODY))
        box(62f, 43f, 4f, 38f, 2f, col(Tk.PET_FISH_LIGHT, 0.85f))
        box(71f, 46f, 4f, 32f, 2f, col(Tk.PET_FISH_LIGHT, 0.85f))
        rot(fin2, 52f, 71f) { oval(52f, 66f, 16f, 10f, col(Tk.PET_FISH_DARK, 0.75f)) }
        if (happy) arc(36.5f, 58.5f, 5f, -140f, -40f, 3f)
        else {
            oval(28f, 48f, 15f, 15f, col(Color.White))
            val dx = if (sad) 4f else 3f; val dy = if (sad) 6f else 4f
            ds.scale(1f, blinkY(4600), Offset(28 + dx + 4, 48 + dy + 4)) { oval(28 + dx, 48 + dy, 8f, 8f, col(ink)) }
        }
        if (sad) rot(-18f, 35.5f, 43.25f) { box(29f, 42f, 13f, 2.5f, 2f, col(ink)) }
        oval(31f, 67f, 10f, 6f, col(Tk.PET_FISH_CHEEK, 0.35f))
        if (sad) ds.drawCircle(col(ink), 2.5f, Offset(22.5f, 65.5f), style = Stroke(2f))
        else arc(23.5f, 63.5f, 2.25f, 30f, 150f, 2.5f)
    }

    /** [sinceReact] = ms desde a última reação (pulinho de 0,7s). */
    fun draw(sinceReact: Long) {
        val hop = if (sinceReact < 700) {
            val u = sinceReact / 700f
            when {
                u < 0.30f -> lerp(0f, -12f, easeIO(u / 0.30f))
                u < 0.55f -> lerp(-12f, 0f, easeIO((u - 0.30f) / 0.25f))
                u < 0.75f -> lerp(0f, -5f, easeIO((u - 0.55f) / 0.20f))
                else -> lerp(-5f, 0f, easeIO((u - 0.75f) / 0.25f))
            }
        } else 0f
        if (kind == PetKind.FISH) {
            if (!gone) bubbles()
            ds.translate(0f, hop) {
                if (gone) { fish(); return@translate }
                val period = if (sad) 12_000L else 8_000L
                val u = phase(t, period)
                val (x, sx) = when {
                    u < 0.44f -> lerp(14f, -14f, easeIO(u / 0.44f)) to 1f
                    u < 0.50f -> -14f to lerp(1f, -1f, (u - 0.44f) / 0.06f)
                    u < 0.94f -> lerp(-14f, 14f, easeIO((u - 0.50f) / 0.44f)) to -1f
                    else -> 14f to lerp(-1f, 1f, (u - 0.94f) / 0.06f)
                }
                val b = wave(phase(t, if (sad) 3400L else 2400L))
                ds.translate(x, 0f) {
                    ds.scale(sx, 1f, Offset(60f, 60f)) {
                        ds.translate(0f, -4f * b) { rot(-3f * b, 60f, 60f) { fish() } }
                    }
                }
            }
            return
        }
        ds.translate(0f, hop) {
            if (gone) { if (kind == PetKind.CAT) cat() else dog(); return@translate }
            val sway = lerp(-1.6f, 1.6f, wave(phase(t, if (sad) 9000L else 6000L)))
            val br = wave(phase(t, when { sad -> 4200L; happy -> 2400L; else -> 3200L }))
            rot(sway, 60f, 120f) {
                ds.scale(lerp(1f, 1.025f, br), lerp(1f, 1.055f, br), Offset(60f, 120f)) {
                    if (kind == PetKind.CAT) cat() else dog()
                }
            }
        }
    }

    fun bubbles() {
        listOf(Triple(12f, 6f, 0L), Triple(20f, 4f, 1100L), Triple(8f, 5f, 2200L)).forEach { (x, s, d) ->
            if (t < d) return@forEach
            val p = phase(t - d, 3300)
            val op = if (p < 0.15f) p / 0.15f * 0.9f else 0.9f * (1 - (p - 0.15f) / 0.85f)
            val sc = lerp(0.6f, 1f, p)
            val c = Offset(x + s / 2, 46f + s / 2 - 46f * p)
            ds.drawCircle(Color.White.copy(alpha = 0.7f * op), s / 2 * sc, c)
            ds.drawCircle(Tk.c(Tk.WATER).copy(alpha = 0.45f * op), s / 2 * sc, c, style = Stroke(1.5f))
        }
    }
}

/** Partículas da reação (1,3s cada, com atraso): corações, migalhas, brilhos ou bolhas. */
private fun DrawScope.particles(kind: PetKind, r: PetReaction, since: Long, heart: VectorPainter, spark: VectorPainter) {
    fun local(d: Float): Float? {
        val u = (since - d * 1000f) / 1300f
        return if (u in 0f..1f) u else null
    }
    fun float(u: Float): Triple<Float, Float, Float> = when {   // (dy, escala, opacidade)
        u < 0.2f -> Triple(lerp(0f, -8f, u / 0.2f), lerp(0.5f, 1f, u / 0.2f), u / 0.2f)
        else -> Triple(lerp(-8f, -46f, (u - 0.2f) / 0.8f), 1f, 1f - (u - 0.2f) / 0.8f)
    }
    fun icon(p: VectorPainter, color: Long, x: Float, y: Float, d: Float, s: Float = 18f) {
        val u = local(d) ?: return
        val (dy, sc, op) = float(u)
        translate(x, y + dy) {
            scale(sc, sc, Offset(s / 2, s / 2)) {
                with(p) { draw(Size(s, s), alpha = op, colorFilter = ColorFilter.tint(Tk.c(color))) }
            }
        }
    }
    fun drop(color: Long, x: Float, y: Float, d: Float, s: Float, square: Boolean) {
        val u = local(d) ?: return
        val dy = if (u < 0.8f) lerp(-50f, 0f, easeIO(u / 0.8f)) else 0f
        val op = when { u < 0.25f -> u / 0.25f; u < 0.8f -> 1f; else -> 1f - (u - 0.8f) / 0.2f }
        val c = Tk.c(color).copy(alpha = op)
        if (square) drawRoundRect(c, Offset(x, y + dy), Size(s, s), CornerRadius(2f))
        else drawOval(c, Offset(x, y + dy), Size(s, s))
    }
    fun bubble(x: Float, y: Float, d: Float, s: Float) {
        val u = local(d) ?: return
        val (dy, sc, op) = float(u)
        drawOval(Color.White.copy(alpha = 0.95f * op), Offset(x, y + dy), Size(s * sc, s * sc))
    }
    when (r) {
        PetReaction.PET, PetReaction.PLAY -> {
            icon(heart, Tk.PET_HEART, 26f, 26f, 0f); icon(heart, Tk.PET_FISH_BODY, 56f, 12f, .18f, 14f); icon(heart, Tk.PET_HEART, 86f, 24f, .34f)
        }
        PetReaction.FOOD -> if (kind == PetKind.FISH) {
            drop(Tk.PET_CRUMB_LIGHT, 36f, 30f, 0f, 6f, true); drop(Tk.PET_CRUMB, 52f, 24f, .12f, 5f, true)
            drop(Tk.PET_CRUMB_LIGHT, 66f, 32f, .24f, 6f, true); drop(Tk.PET_CRUMB, 44f, 20f, .36f, 5f, true)
        } else {
            drop(Tk.PET_CRUMB, 40f, 96f, 0f, 8f, false); drop(Tk.PET_CRUMB_LIGHT, 54f, 98f, .1f, 9f, false); drop(Tk.PET_CRUMB, 68f, 96f, .2f, 8f, false)
        }
        PetReaction.CLEAN -> if (kind == PetKind.FISH) {
            bubble(24f, 70f, 0f, 9f); bubble(60f, 80f, .15f, 7f); bubble(90f, 72f, .3f, 10f)
        } else {
            icon(spark, Tk.PET_BALL, 22f, 30f, 0f); icon(spark, Tk.PET_BALL, 84f, 20f, .15f, 16f); icon(spark, Tk.PET_BALL, 58f, 8f, .3f, 14f)
        }
    }
}
