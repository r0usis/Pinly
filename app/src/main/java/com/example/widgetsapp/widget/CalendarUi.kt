package com.example.widgetsapp.widget

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalContext
import androidx.glance.LocalSize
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
import com.example.widgetsapp.data.CalendarData
import com.example.widgetsapp.data.CalEvent
import com.example.widgetsapp.data.EventKind
import com.example.widgetsapp.model.WSize
import com.example.widgetsapp.model.WeekStart
import com.example.widgetsapp.model.WidgetConfig
import com.example.widgetsapp.ui.Tk
import java.time.LocalDate
import java.time.Month
import java.time.YearMonth
import java.time.format.TextStyle
import java.util.Locale

private val PT = Locale("pt", "BR")

private fun monthName(m: Month) = m.getDisplayName(TextStyle.FULL, PT).replaceFirstChar { it.uppercase() }
private fun shortDate(d: LocalDate) =
    "${d.dayOfWeek.getDisplayName(TextStyle.SHORT, PT)}, ${d.dayOfMonth} ${d.month.getDisplayName(TextStyle.SHORT, PT).trimEnd('.')}"

@Composable
fun CalendarUi(cfg: WidgetConfig, env: RenderEnv, pal: WPalette) {
    val data = env.cal ?: return
    when (cfg.size) {
        WSize.P -> CalendarSmall(cfg, data, env.weekStart, pal)
        WSize.M -> CalendarMedium(cfg, data, env.weekStart, pal)
        WSize.G -> CalendarLarge(cfg, data, env.weekStart, pal)
    }
}

/** P: hoje em destaque + 7 barrinhas da semana. */
@Composable
private fun CalendarSmall(cfg: WidgetConfig, data: CalendarData, ws: WeekStart, pal: WPalette) {
    val font = cfg.style.font
    val today = data.today
    val weekStart = today.minusDays(CalendarPainter.col(today, ws).toLong())
    val week = List(7) { weekStart.plusDays(it.toLong()) }
    // com desafio: dia cumprido = dentro da faixa; sem desafio: dia com algum lembrete
    val done = week.map { if (data.challenge != null) data.inBand(it) else data.on(it).isNotEmpty() }
    val n = done.count { it }
    Column(GlanceModifier.fillMaxSize()) {
        Row(GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            QCaps("${CalendarPainter.dayName(today)} · ${today.month.getDisplayName(TextStyle.SHORT, PT).trimEnd('.').uppercase()}", pal.text, 11f, GlanceModifier.defaultWeight())
            if (data.challenge != null) GIcon(R.drawable.ic_w_flame, pal.text, 16.dp)
        }
        Spacer(GlanceModifier.defaultWeight())
        QText(today.dayOfMonth.toString(), 64f, pal.hero, font, weight = FontWeight.Bold)
        Spacer(GlanceModifier.defaultWeight())
        Row(GlanceModifier.fillMaxWidth()) {
            week.forEachIndexed { i, _ ->
                Box(GlanceModifier.defaultWeight().padding(end = if (i < 6) 3.dp else 0.dp)) {
                    Box(GlanceModifier.fillMaxWidth().height(6.dp).cornerRadius(3.dp).background(if (done[i]) pal.text else pal.text.copy(alpha = 0.3f))) {}
                }
            }
        }
        Spacer(GlanceModifier.height(6.dp))
        QText(if (data.challenge != null) "$n de 7 dias na semana" else "$n dias com lembretes", 11f, pal.text, font, weight = FontWeight.Bold, maxLines = 1)
    }
}

/** M: mês + tira da semana + próximo lembrete. */
@Composable
private fun CalendarMedium(cfg: WidgetConfig, data: CalendarData, ws: WeekStart, pal: WPalette) {
    val ctx = LocalContext.current
    val font = cfg.style.font
    val width = LocalSize.current.width.value - 32f
    val strip = remember(data, ws, pal, width) { CalendarPainter.week(ctx, width, data.today, data, ws, pal) }
    val next = data.upcoming(1).firstOrNull()
    Column(GlanceModifier.fillMaxSize()) {
        Row(GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            QText(monthName(data.today.month), 16f, pal.text, font, GlanceModifier.defaultWeight(), FontWeight.Bold, maxLines = 1)
            data.challengeDay()?.let { QText("dia $it do desafio", 12f, pal.sub, font, maxLines = 1) }
        }
        Spacer(GlanceModifier.height(8.dp))
        Image(ImageProvider(strip), contentDescription = null, modifier = GlanceModifier.width(width.dp).height((CalendarPainter.LETTERS_H + CalendarPainter.ROW_H).dp))
        Spacer(GlanceModifier.defaultWeight())
        if (next != null) {
            Row(GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Box(GlanceModifier.size(7.dp).cornerRadius(4.dp).background(Color(next.kind.color))) {}
                Spacer(GlanceModifier.width(8.dp))
                QText(next.title, 12f, pal.body, font, weight = FontWeight.Bold, maxLines = 1)
                QText(" · ${shortDate(next.date)} · ${data.inText(next)}", 12f, pal.body, font, GlanceModifier.defaultWeight(), maxLines = 1)
            }
        } else {
            QText("Nada marcado pelos próximos dias.", 12f, pal.sub, font, maxLines = 1)
        }
    }
}

/**
 * G: cabeçalho de data, grade do mês e "Próximos" (feriados, aniversários, contagens, notas).
 * Altura ≥ 480dp = desenho completo (com legenda, 3 próximos de duas linhas). Menos que isso = modo compacto:
 * cabeçalho e linhas menores, e os próximos viram linhas únicas, para que feriados e lembretes continuem aparecendo.
 */
@Composable
private fun CalendarLarge(cfg: WidgetConfig, data: CalendarData, ws: WeekStart, pal: WPalette) {
    val ctx = LocalContext.current
    val font = cfg.style.font
    val size = LocalSize.current
    val width = size.width.value - 32f
    val month = YearMonth.from(data.today)
    val rows = CalendarPainter.rowsOf(month, ws)

    val full = size.height.value >= 480f
    val headerH = if (full) 76f else 58f
    val rowH = if (full) CalendarPainter.ROW_H else 35f
    val natural = CalendarPainter.LETTERS_H + rows * rowH
    val legendH = if (full) 28f else 0f
    val nextHeader = if (full) 39f else 24f            // divisor + rótulo "PRÓXIMOS"
    val nextRowH = if (full) 44f else 24f
    val avail = size.height.value - 32f - headerH
    val gridH = natural.coerceAtMost(avail).coerceAtLeast(120f)
    val showLegend = full && avail >= gridH + legendH
    val remain = avail - gridH - (if (showLegend) legendH else 0f) - nextHeader
    val nextCount = (remain / nextRowH).toInt().coerceIn(0, if (full) 3 else 4)
    val grid = remember(data, ws, pal, width, gridH) { CalendarPainter.month(ctx, width, month, data, ws, pal, gridH) }
    val upcoming = data.upcoming(nextCount)

    Column(GlanceModifier.fillMaxSize()) {
        Column(GlanceModifier.fillMaxWidth()) {
            Row(GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(
                    GlanceModifier.width(if (full) 60.dp else 48.dp).height(if (full) 64.dp else 50.dp).cornerRadius(if (full) 18.dp else 14.dp).background(Tk.accent),
                    verticalAlignment = Alignment.CenterVertically, horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    QCaps(CalendarPainter.dayName(data.today), Color.White, if (full) 11f else 9f)
                    QText(data.today.dayOfMonth.toString(), if (full) 30f else 23f, Color.White, font, weight = FontWeight.Bold, align = TextAlign.Center)
                }
                Spacer(GlanceModifier.width(if (full) 14.dp else 12.dp))
                Column(GlanceModifier.defaultWeight()) {
                    QText("${monthName(data.today.month)} ${data.today.year}", if (full) 20f else 18f, pal.text, font, weight = FontWeight.Bold, maxLines = 1)
                    Spacer(GlanceModifier.height(2.dp))
                    val day = data.challengeDay()
                    if (day != null) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            GIcon(R.drawable.ic_w_flame, Tk.accent, 14.dp)
                            Spacer(GlanceModifier.width(6.dp))
                            QText("dia $day do desafio · faltam ${data.daysLeft()}", 12f, pal.sub, font, maxLines = 1)
                        }
                    } else {
                        QText("${data.on(data.today).size} itens hoje", 12f, pal.sub, font, maxLines = 1)
                    }
                }
            }
            Spacer(GlanceModifier.height(if (full) 12.dp else 8.dp))
            Image(ImageProvider(grid), contentDescription = null, modifier = GlanceModifier.width(width.dp).height(gridH.dp))
            if (showLegend) {
                Spacer(GlanceModifier.height(10.dp))
                Legend(data, month, pal, font)
            }
        }
        if (upcoming.isNotEmpty()) {
            Column(GlanceModifier.fillMaxWidth()) {
                Spacer(GlanceModifier.height(if (full) 8.dp else 6.dp))
                Box(GlanceModifier.fillMaxWidth().height(1.dp).background(pal.border)) {}
                Spacer(GlanceModifier.height(if (full) 8.dp else 4.dp))
                if (full) QCaps("próximos", pal.sub, 10f)
                upcoming.forEach { if (full) NextRow(it, data, pal, font) else NextRowCompact(it, data, pal, font) }
            }
        }
    }
}

/** Linha única: "25 dez  Natal · em 20 dias". */
@Composable
private fun NextRowCompact(e: CalEvent, data: CalendarData, pal: WPalette, font: com.example.widgetsapp.model.FontChoice) {
    val color = if (e.kind == EventKind.FERIADO) Tk.c(Tk.HOLIDAY_TEXT) else Color(e.kind.color)
    Row(GlanceModifier.fillMaxWidth().height(24.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(GlanceModifier.size(7.dp).cornerRadius(4.dp).background(color)) {}
        Spacer(GlanceModifier.width(7.dp))
        QText("${e.date.dayOfMonth} ${e.date.month.getDisplayName(TextStyle.SHORT, PT).trimEnd('.')}", 12f, color, font, weight = FontWeight.Bold, maxLines = 1)
        Spacer(GlanceModifier.width(8.dp))
        QText(e.title, 13f, pal.text, font, GlanceModifier.defaultWeight(), FontWeight.Bold, maxLines = 1)
        QText(data.inText(e), 12f, pal.sub, font, maxLines = 1)
    }
}

@Composable
private fun Legend(data: CalendarData, month: YearMonth, pal: WPalette, font: com.example.widgetsapp.model.FontChoice) {
    val kinds = (1..month.lengthOfMonth()).flatMap { data.kindsOn(month.atDay(it)) }.distinct().sortedBy { it.ordinal }.take(4)
    Row(GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        data.challenge?.let { ch ->
            Row(GlanceModifier.padding(end = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(GlanceModifier.width(14.dp).height(10.dp).cornerRadius(5.dp).background(badgeBg(pal))) {}
                Spacer(GlanceModifier.width(6.dp))
                QText(ch.name, 12f, pal.body, font, maxLines = 1)
            }
        }
        kinds.forEach { k ->
            Row(GlanceModifier.padding(end = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(GlanceModifier.size(7.dp).cornerRadius(4.dp).background(Color(k.color))) {}
                Spacer(GlanceModifier.width(6.dp))
                QText(k.label, 12f, pal.body, font, maxLines = 1)
            }
        }
    }
}

@Composable
private fun NextRow(e: CalEvent, data: CalendarData, pal: WPalette, font: com.example.widgetsapp.model.FontChoice) {
    val color = if (e.kind == EventKind.FERIADO) Tk.c(Tk.HOLIDAY_TEXT) else Color(e.kind.color)
    Row(GlanceModifier.fillMaxWidth().height(44.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(GlanceModifier.width(44.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            QText(e.date.dayOfMonth.toString(), 15f, color, font, weight = FontWeight.Bold)
            QCaps(e.date.month.getDisplayName(TextStyle.SHORT, PT).trimEnd('.'), color, 9f)
        }
        Spacer(GlanceModifier.width(10.dp))
        Column(GlanceModifier.defaultWeight()) {
            QText(e.title, 14f, pal.text, font, weight = FontWeight.Bold, maxLines = 1)
            QText("${data.kindLabel(e)} · ${data.inText(e)}", 12f, pal.sub, font, maxLines = 1)
        }
    }
}
