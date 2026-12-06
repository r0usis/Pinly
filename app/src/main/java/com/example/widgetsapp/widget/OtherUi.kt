package com.example.widgetsapp.widget

import android.os.SystemClock
import android.util.TypedValue
import android.widget.RemoteViews
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.compose.runtime.remember
import androidx.glance.LocalContext
import androidx.glance.LocalSize
import androidx.glance.action.actionParametersOf
import androidx.glance.action.clickable
import androidx.glance.appwidget.AndroidRemoteViews
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.cornerRadius
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.TextAlign
import com.example.widgetsapp.R
import com.example.widgetsapp.model.CalendarContent
import com.example.widgetsapp.model.ChecklistContent
import com.example.widgetsapp.model.GoalsContent
import com.example.widgetsapp.model.MoodContent
import com.example.widgetsapp.model.PhotoContent
import com.example.widgetsapp.model.PomodoroContent
import com.example.widgetsapp.model.PomodoroPhase
import com.example.widgetsapp.model.QuoteContent
import com.example.widgetsapp.model.WSize
import com.example.widgetsapp.model.WaterContent
import com.example.widgetsapp.model.mlLabel
import com.example.widgetsapp.model.mlParts
import com.example.widgetsapp.model.WeekStart
import com.example.widgetsapp.model.WidgetConfig
import com.example.widgetsapp.ui.QuadroActivity
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.TextStyle
import java.util.Locale

private val PT = Locale("pt", "BR")
private val InkColor = Color(0xFF1A1A1A)

/** Texto legível sobre o destaque (círculo do "hoje", botões…). */
private fun onAccent(accent: Color) = if (accent.luminance() > 0.5f) InkColor else Color.White

@Composable
private fun SmallButton(glyph: String, pal: WPalette, font: com.example.widgetsapp.model.FontChoice, action: androidx.glance.action.Action, size: Dp = 36.dp, filled: Boolean = false) {
    Box(
        GlanceModifier.size(size).cornerRadius(size / 2)
            .background(if (filled) pal.accent else pal.divider)
            .clickable(action),
        contentAlignment = Alignment.Center,
    ) { QText(glyph, 14f, if (filled) onAccent(pal.accent) else pal.text, font) }
}

// ───────────────────────────── Checklist / Metas (responsivos) ─────────────────────────────

/** Caixinha de marcar grande (≥ 24dp), preenchida com o destaque quando concluída. */
@Composable
private fun CheckBox(ok: Boolean, pal: WPalette, boxSize: Dp, font: com.example.widgetsapp.model.FontChoice) {
    val radius = boxSize / 3.2f
    val bg = pal.cardBg
    if (ok) {
        Box(GlanceModifier.size(boxSize).cornerRadius(radius).background(pal.check), contentAlignment = Alignment.Center) {
            GIcon(R.drawable.ic_w_check, onAccent(pal.check), boxSize * 0.7f)
        }
    } else if (bg != null) {
        // caixinha vazia com contorno visível (anel de 2dp na cor de destaque)
        Box(GlanceModifier.size(boxSize).cornerRadius(radius).background(pal.check.copy(alpha = 0.7f)), contentAlignment = Alignment.Center) {
            Box(GlanceModifier.size(boxSize - 4.dp).cornerRadius(radius - 1.dp).background(bg)) {}
        }
    } else {
        Box(GlanceModifier.size(boxSize).cornerRadius(radius).background(pal.check.copy(alpha = 0.3f))) {}
    }
}

/** Quantas linhas cabem e qual a altura de cada uma, a partir da altura real do widget. */
private fun rowsFor(heightDp: Float, padDp: Float, headerDp: Float, count: Int): Pair<Int, Float> {
    val avail = heightDp - 2 * padDp - headerDp - 6f
    val fit = (avail / 40f).toInt().coerceIn(1, 7)
    val shown = count.coerceAtMost(fit)
    val rowH = (avail / shown.coerceAtLeast(1)).coerceIn(40f, 60f)
    return shown to rowH
}

@Composable
fun ChecklistUi(cfg: WidgetConfig, c: ChecklistContent, pal: WPalette) {
    val ctx = LocalContext.current
    val font = cfg.style.font
    val big = LocalSize.current.height >= 220.dp
    val pad = 16f
    val (shown, rowH) = rowsFor(LocalSize.current.height.value, pad, if (big) 30f else 24f, c.items.size)
    val rows = if (c.items.size > shown) (shown - 1).coerceAtLeast(1) else shown
    val done = c.items.count { it.done }
    Column(GlanceModifier.fillMaxSize()) {
        Row(
            GlanceModifier.fillMaxWidth().clickable(actionStartActivity(QuadroActivity.editIntent(ctx, cfg.id))),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            QText(c.title, if (big) 20f else 18f, pal.text, font, GlanceModifier.defaultWeight(), FontWeight.Bold, maxLines = 1)
            QCaps("${cfg.caption()} · $done/${c.items.size}", pal.sub, 10f)
        }
        Spacer(GlanceModifier.height(6.dp))
        c.items.take(rows).forEachIndexed { i, item ->
            Row(
                GlanceModifier.fillMaxWidth().height(rowH.dp)
                    .clickable(actionRunCallback<ToggleItemAction>(actionParametersOf(Keys.ID to cfg.id, Keys.INDEX to i))),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                CheckBox(item.done, pal, if (big) 28.dp else 24.dp, font)
                Spacer(GlanceModifier.width(12.dp))
                QText(item.text, if (big) 17f else 15f, if (item.done) pal.sub else pal.body, font, GlanceModifier.defaultWeight(), maxLines = 1, strike = item.done)
            }
        }
        if (c.items.size > rows) QLabel("+${c.items.size - rows} itens", pal.sub, 12f, GlanceModifier.padding(top = 2.dp))
        if (c.items.isEmpty()) QText("Nenhum item. Toque no título para editar.", 13f, pal.sub, font)
    }
}

// ───────────────────────────── Metas ─────────────────────────────

@Composable
fun GoalsUi(cfg: WidgetConfig, c: GoalsContent, pal: WPalette) {
    val ctx = LocalContext.current
    val font = cfg.style.font
    val big = LocalSize.current.height >= 220.dp
    val pad = 16f
    val (shown, rowH) = rowsFor(LocalSize.current.height.value, pad, if (big) 30f else 24f, c.goals.size)
    val rows = if (c.goals.size > shown) (shown - 1).coerceAtLeast(1) else shown
    val fresh = c.date == today()
    fun countOf(i: Int) = if (fresh) c.goals[i].count else 0
    val done = c.goals.indices.count { countOf(it) >= c.goals[it].target }
    Column(GlanceModifier.fillMaxSize()) {
        Row(
            GlanceModifier.fillMaxWidth().clickable(actionStartActivity(QuadroActivity.editIntent(ctx, cfg.id))),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            QText(c.title, if (big) 20f else 18f, pal.text, font, GlanceModifier.defaultWeight(), FontWeight.Bold, maxLines = 1)
            QCaps("${cfg.caption()} · $done/${c.goals.size}", pal.sub, 10f)
        }
        Spacer(GlanceModifier.height(6.dp))
        c.goals.take(rows).forEachIndexed { i, g ->
            val n = countOf(i)
            val ok = n >= g.target
            Row(
                GlanceModifier.fillMaxWidth().height(rowH.dp)
                    .clickable(actionRunCallback<GoalAction>(actionParametersOf(Keys.ID to cfg.id, Keys.INDEX to i))),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                CheckBox(ok, pal, if (big) 28.dp else 24.dp, font)
                Spacer(GlanceModifier.width(12.dp))
                QText(g.name, if (big) 17f else 15f, if (ok) pal.sub else pal.body, font, GlanceModifier.defaultWeight(), maxLines = 1, strike = ok)
                if (g.target > 1) QText("$n/${g.target}", if (big) 16f else 14f, if (ok) pal.check else pal.sub, font, weight = FontWeight.Bold)
            }
        }
        if (c.goals.size > rows) QLabel("+${c.goals.size - rows} metas", pal.sub, 12f, GlanceModifier.padding(top = 2.dp))
        if (c.goals.isEmpty()) QText("Nenhuma meta. Toque no título para criar.", 13f, pal.sub, font)
    }
}

// ───────────────────────────── Pomodoro ─────────────────────────────

private fun mmss(ms: Long): String {
    val total = (ms / 1000).coerceAtLeast(0)
    return "%02d:%02d".format(total / 60, total % 60)
}

@Composable
private fun RoundIconButton(res: Int, bg: Color, tint: Color, box: Dp, icon: Dp, action: androidx.glance.action.Action) =
    Box(GlanceModifier.size(box).cornerRadius(box / 2).background(bg).clickable(action), contentAlignment = Alignment.Center) { GIcon(res, tint, icon) }

@Composable
fun PomodoroUi(cfg: WidgetConfig, c: PomodoroContent, pal: WPalette) {
    val ctx = LocalContext.current
    val font = cfg.style.font
    val focus = c.phase == PomodoroPhase.FOCUS
    val label = (if (focus) "FOCO" else "PAUSA") + " · POMODORO"
    val small = cfg.size == WSize.P
    val timerSize = if (small) 30f else 38f
    val toggle = actionRunCallback<PomodoroToggleAction>(actionParametersOf(Keys.ID to cfg.id))
    val reset = actionRunCallback<PomodoroResetAction>(actionParametersOf(Keys.ID to cfg.id))
    val now = System.currentTimeMillis()
    val remaining = if (c.running) (c.endAtMillis - now).coerceAtLeast(0) else c.remainingMs
    val phaseMs = (if (focus) c.focusMin else c.breakMin) * 60_000L
    val progress = if (phaseMs > 0) 1f - remaining.toFloat() / phaseMs else 0f

    val timer: @Composable () -> Unit = {
        if (c.running) {
            // Chronometer em contagem regressiva: o sistema atualiza o texto sozinho, sem precisar redesenhar o widget
            val rv = RemoteViews(ctx.packageName, R.layout.pomodoro_chronometer).apply {
                setChronometerCountDown(R.id.pomo_chrono, true)
                setChronometer(R.id.pomo_chrono, SystemClock.elapsedRealtime() + (c.endAtMillis - System.currentTimeMillis()), null, true)
                setTextColor(R.id.pomo_chrono, pal.text.toArgb())
                setTextViewTextSize(R.id.pomo_chrono, TypedValue.COMPLEX_UNIT_SP, timerSize)
            }
            AndroidRemoteViews(rv)
        } else {
            QText(mmss(c.remainingMs), timerSize, pal.text, font, weight = FontWeight.Bold)
        }
    }
    val playRes = if (c.running) R.drawable.ic_w_pause else R.drawable.ic_w_play

    if (small) {
        Column(GlanceModifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically, horizontalAlignment = Alignment.CenterHorizontally) {
            QCaps(label, pal.sub, 9f)
            timer()
            Spacer(GlanceModifier.height(6.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                RoundIconButton(playRes, pal.accent, onAccent(pal.accent), 44.dp, 18.dp, toggle)
                Spacer(GlanceModifier.width(8.dp))
                RoundIconButton(R.drawable.ic_w_reset, badgeBg(pal), pal.sub, 40.dp, 16.dp, reset)
            }
        }
    } else {
        Row(GlanceModifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
            val ring = remember((progress * 100).toInt(), c.cycle, c.cycles, pal) {
                Painters.ring(ctx, 84f, progress, badgeBg(pal), pal.accent, "${c.cycle}/${c.cycles}", pal.sub)
            }
            Image(ImageProvider(ring), contentDescription = null, modifier = GlanceModifier.size(84.dp))
            Spacer(GlanceModifier.width(14.dp))
            Column(GlanceModifier.defaultWeight()) {
                QCaps(label, pal.sub, 10f)
                timer()
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                RoundIconButton(playRes, pal.accent, onAccent(pal.accent), 48.dp, 20.dp, toggle)
                Spacer(GlanceModifier.height(8.dp))
                RoundIconButton(R.drawable.ic_w_reset, badgeBg(pal), pal.sub, 44.dp, 18.dp, reset)
            }
        }
    }
}

// ───────────────────────────── Citação ─────────────────────────────

@Composable
fun QuoteUi(cfg: WidgetConfig, c: QuoteContent, env: RenderEnv, pal: WPalette) {
    val font = cfg.style.font
    val (text, author) = if (c.custom && c.text.isNotBlank()) c.text to c.author else QuoteBank.today(env.nowMillis)
    val h = LocalSize.current.height.value
    val base = if (h >= 150f) 21f else 17f
    val size = when { text.length > 110 -> base - 5f; text.length > 80 -> base - 3f; text.length > 55 -> base - 1f; else -> base }
    Column(GlanceModifier.fillMaxSize()) {
        GIcon(R.drawable.ic_w_quote, pal.accent, 26.dp)
        Spacer(GlanceModifier.height(8.dp))
        QText(text, size, pal.text, font, GlanceModifier.fillMaxWidth(), FontWeight.Bold, maxLines = if (h >= 150f) 5 else 3)
        Spacer(GlanceModifier.defaultWeight())
        Row(GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            QText(if (author.isBlank()) "" else "— $author", 13f, pal.sub, font, GlanceModifier.defaultWeight(), maxLines = 1)
        }
    }
}

// ───────────────────────────── Água ─────────────────────────────

@Composable
fun WaterUi(cfg: WidgetConfig, c: WaterContent, env: RenderEnv, pal: WPalette) {
    val font = cfg.style.font
    val count = if (c.date == today()) c.count else 0
    val canUndo = c.date == today() && c.last > 0 && count > 0
    val water = pal.check
    // altura útil (descontado o padding de 14dp de cada lado): o widget P pode ser bem mais baixo que 170dp
    val avail = LocalSize.current.height.value - 28f
    val wide = LocalSize.current.width.value >= 210f
    val full = avail >= 170f
    val withBars = avail >= 116f   // o título fica sempre; no widget baixo saem as barrinhas
    val numSize = if (full) 40f else if (avail >= 116f) 28f else 26f
    val barH = if (full) 14.dp else 10.dp
    val btnH = if (full) 42.dp else if (avail >= 116f) 36.dp else 34.dp
    val (num, unit) = mlParts(count)
    val segments = 8
    val filled = if (c.goal <= 0) 0 else (count * segments / c.goal).coerceIn(0, segments)
    Column(GlanceModifier.fillMaxSize()) {
        Row(GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            QCaps(cfg.caption(), water, 10f, GlanceModifier.defaultWeight())
            GIcon(R.drawable.ic_w_drop, water, if (withBars) 18.dp else 15.dp)
        }
        Spacer(GlanceModifier.defaultWeight())
        Row(verticalAlignment = Alignment.Bottom) {
            QText(num, numSize, pal.hero, font, weight = FontWeight.Bold)
            Spacer(GlanceModifier.width(5.dp))
            Column {
                QText("$unit · de ${mlLabel(c.goal)}", if (full) 14f else 12f, water, font, weight = FontWeight.Bold, maxLines = 1)
                Spacer(GlanceModifier.height(if (full) 6.dp else 4.dp))
            }
        }
        Spacer(GlanceModifier.height(if (full) 10.dp else if (withBars) 8.dp else 6.dp))
        if (withBars) {
            Row(GlanceModifier.fillMaxWidth()) {
                for (i in 0 until segments) {
                    Box(GlanceModifier.defaultWeight().padding(end = if (i < segments - 1) 4.dp else 0.dp)) {
                        Box(GlanceModifier.fillMaxWidth().height(barH).cornerRadius(5.dp).background(if (i < filled) water else pal.divider)) {}
                    }
                }
            }
            Spacer(GlanceModifier.height(if (full) 16.dp else 12.dp))
        }
        // botões rápidos (+250 / +500) e desfazer
        Row(GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            c.quick.take(2).forEachIndexed { i, q ->
                if (i > 0) Spacer(GlanceModifier.width(6.dp))
                Box(
                    GlanceModifier.defaultWeight().height(btnH).cornerRadius(btnH / 2).background(water)
                        .clickable(actionRunCallback<AddGlassAction>(actionParametersOf(Keys.ID to cfg.id, Keys.AMOUNT to q))),
                    contentAlignment = Alignment.Center,
                ) { QText(if (wide && !canUndo) "+$q ml" else "+$q", 14f, Color.White, font, weight = FontWeight.Bold, maxLines = 1) }
            }
            if (canUndo) {
                Spacer(GlanceModifier.width(6.dp))
                Box(
                    GlanceModifier.size(btnH).cornerRadius(btnH / 2).background(pal.divider)
                        .clickable(actionRunCallback<UndoWaterAction>(actionParametersOf(Keys.ID to cfg.id))),
                    contentAlignment = Alignment.Center,
                ) { GIcon(R.drawable.ic_w_reset, water, 18.dp) }
            }
        }
    }
}

// ───────────────────────────── Humor ─────────────────────────────

private val MoodFaces = listOf(R.drawable.ic_w_frown, R.drawable.ic_w_meh, R.drawable.ic_w_smile)

@Composable
fun MoodUi(cfg: WidgetConfig, c: MoodContent, env: RenderEnv, pal: WPalette) {
    val font = cfg.style.font
    val todayValue = c.log.firstOrNull { it.date == today() }?.value
    val zone = ZoneId.systemDefault()
    val now = Instant.ofEpochMilli(env.nowMillis).atZone(zone).toLocalDate()

    val btn = if (cfg.size == WSize.P) 34.dp else 44.dp
    @Composable
    fun Buttons() {
        Row {
            MoodFaces.forEachIndexed { i, face ->
                if (i > 0) Spacer(GlanceModifier.width(if (cfg.size == WSize.P) 3.dp else 8.dp))
                Box(
                    GlanceModifier.size(btn).cornerRadius(btn / 2)
                        .background(if (todayValue == i + 1) pal.accent else badgeBg(pal))
                        .clickable(actionRunCallback<MoodAction>(actionParametersOf(Keys.ID to cfg.id, Keys.INDEX to i + 1))),
                    contentAlignment = Alignment.Center,
                ) { GIcon(face, if (todayValue == i + 1) onAccent(pal.accent) else pal.text, if (cfg.size == WSize.P) 18.dp else 22.dp) }
            }
        }
    }

    if (cfg.size == WSize.P) {
        Column(GlanceModifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically, horizontalAlignment = Alignment.CenterHorizontally) {
            QCaps("humor", pal.sub, 10f)
            Spacer(GlanceModifier.height(4.dp))
            QText("como foi hoje?", 13f, pal.text, font, weight = FontWeight.Bold)
            Spacer(GlanceModifier.height(8.dp))
            Buttons()
        }
    } else {
        Row(GlanceModifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
            Column(GlanceModifier.defaultWeight()) {
                QText("como foi hoje?", 15f, pal.text, font, weight = FontWeight.Bold)
                Spacer(GlanceModifier.height(8.dp))
                Buttons()
            }
            Column(horizontalAlignment = Alignment.End) {
                QLabel("7 dias", pal.sub, 10f)
                Spacer(GlanceModifier.height(4.dp))
                Row(verticalAlignment = Alignment.Bottom) {
                    for (back in 6 downTo 0) {
                        val v = c.log.firstOrNull { it.date == now.minusDays(back.toLong()).toString() }?.value ?: 0
                        Box(GlanceModifier.padding(start = if (back < 6) 4.dp else 0.dp)) {
                            Box(
                                GlanceModifier.width(8.dp).height((if (v == 0) 4 else 6 + v * 8).dp).cornerRadius(2.dp)
                                    .background(if (v == 0) pal.divider else if (back == 0) pal.accent else pal.sub),
                            ) {}
                        }
                    }
                }
            }
        }
    }
}

// ───────────────────────────── Foto ─────────────────────────────

@Composable
fun PhotoUi(cfg: WidgetConfig, c: PhotoContent, pal: WPalette) {
    val font = cfg.style.font
    if (c.photos.isEmpty()) {
        Column(GlanceModifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically, horizontalAlignment = Alignment.CenterHorizontally) {
            QText("Adicione fotos", 14f, pal.text, font, weight = FontWeight.Bold)
            QText("toque para editar", 12f, pal.sub, font)
        }
        return
    }
    val index = c.index.coerceIn(0, c.photos.size - 1)
    Column(GlanceModifier.fillMaxSize()) {
        Spacer(GlanceModifier.defaultWeight())
        if (c.album.isNotBlank()) QCaps(c.album, pal.sub, 10f)
        Row(GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            QText(c.caption, if (cfg.size == WSize.G) 20f else 15f, pal.text, font, GlanceModifier.defaultWeight(), FontWeight.Bold, maxLines = 2)
            if (c.photos.size > 1) {
                Row {
                    for (i in 0 until minOf(c.photos.size, 6)) {
                        QText(if (i == index % 6) "●" else "○", 8f, pal.text, font)
                    }
                }
            }
        }
    }
}
