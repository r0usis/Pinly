package com.example.widgetsapp.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ChevronLeft
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.SentimentDissatisfied
import androidx.compose.material.icons.outlined.SentimentNeutral
import androidx.compose.material.icons.outlined.SentimentSatisfied
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.widgetsapp.data.Repository
import com.example.widgetsapp.model.AppSettings
import com.example.widgetsapp.model.MoodContent
import com.example.widgetsapp.model.WaterContent
import com.example.widgetsapp.model.WaterDay
import com.example.widgetsapp.model.mlLabel
import com.example.widgetsapp.model.mlParts
import com.example.widgetsapp.model.WeekStart
import com.example.widgetsapp.model.WidgetConfig
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.TextStyle
import java.util.Locale

private val PT = Locale("pt", "BR")
private fun cap(s: String) = s.replaceFirstChar { it.uppercase() }
private fun dayTitle(d: LocalDate): String {
    val today = LocalDate.now()
    val base = "${d.dayOfMonth} de ${d.month.getDisplayName(TextStyle.FULL, PT)}"
    return when (d) {
        today -> "Hoje · $base"
        today.minusDays(1) -> "Ontem · $base"
        else -> cap(d.dayOfWeek.getDisplayName(TextStyle.FULL, PT)) + ", $base"
    }
}

/** Dia → (ml, meta em ml). Vários widgets de água: vale o maior valor do dia (evita contar a mesma água duas vezes). */
private fun waterByDay(all: List<WidgetConfig>): Map<LocalDate, Pair<Int, Int>> {
    val m = mutableMapOf<LocalDate, Pair<Int, Int>>()
    all.mapNotNull { it.content as? WaterContent }.forEach { w ->
        val extra = if (w.date.isNotBlank() && w.count > 0 && w.log.none { it.date == w.date }) listOf(WaterDay(w.date, w.count, w.goal)) else emptyList()
        (w.log + extra).forEach { e ->
            val d = runCatching { LocalDate.parse(e.date) }.getOrNull() ?: return@forEach
            val o = m[d]
            m[d] = maxOf(o?.first ?: 0, e.count) to maxOf(o?.second ?: 0, e.goal)
        }
    }
    return m
}

private fun moodByDay(all: List<WidgetConfig>): Map<LocalDate, Int> {
    val m = mutableMapOf<LocalDate, Int>()
    all.mapNotNull { it.content as? MoodContent }.forEach { mc ->
        mc.log.forEach { e -> runCatching { LocalDate.parse(e.date) }.getOrNull()?.let { m[it] = e.value } }
    }
    return m
}

private fun moodColor(v: Int) = Tk.c(when (v) { 1 -> Tk.MOOD_BAD; 2 -> Tk.MOOD_OK; else -> Tk.MOOD_GOOD })
private fun moodIcon(v: Int): ImageVector = when (v) { 1 -> Icons.Outlined.SentimentDissatisfied; 2 -> Icons.Outlined.SentimentNeutral; else -> Icons.Outlined.SentimentSatisfied }
private fun moodName(v: Int) = when (v) { 1 -> "Ruim"; 2 -> "Mais ou menos"; else -> "Bem" }

/** Acompanhamento: histórico de água e de humor, no estilo do calendário (abas, resumo, gráfico, mês e dia). */
@Composable
fun TrackerScreen(settings: AppSettings, initialTab: Int, onBack: () -> Unit) {
    val ctx = LocalContext.current
    val c = MaterialTheme.colorScheme
    val repo = remember { Repository.get(ctx) }
    val all0 by repo.widgets.collectAsState(initial = emptyList())
    val all = all0.filter { !it.deleted }
    var tab by remember { mutableStateOf(initialTab) }
    var month by remember { mutableStateOf(YearMonth.now()) }
    var selected by remember { mutableStateOf(LocalDate.now()) }

    Column(Modifier.fillMaxWidth().statusBarsPadding()) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(44.dp).clip(CircleShape).clickable(onClick = onBack).semantics { contentDescription = "Voltar"; role = Role.Button },
                contentAlignment = Alignment.Center,
            ) { Icon(Icons.Outlined.ChevronLeft, null, Modifier.size(26.dp), tint = c.onSurface) }
            Text("Acompanhamento", fontSize = 20.sp, fontWeight = FontWeight.ExtraBold, modifier = Modifier.weight(1f).padding(start = 4.dp))
            Box(
                Modifier.height(36.dp).clip(CircleShape).background(c.surface).border(1.dp, c.outline, CircleShape)
                    .clickable { month = YearMonth.now(); selected = LocalDate.now() }.padding(horizontal = 14.dp),
                contentAlignment = Alignment.Center,
            ) { Text("Hoje", fontSize = 13.sp, fontWeight = FontWeight.Bold) }
            Box(Modifier.width(8.dp))
        }
        Row(Modifier.padding(horizontal = Tk.MARGIN.dp, vertical = 4.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            QChip("Água", tab == 0, { tab = 0 })
            QChip("Humor", tab == 1, { tab = 1 })
        }
        Column(
            Modifier.verticalScroll(rememberScrollState()).padding(horizontal = Tk.MARGIN.dp, vertical = 10.dp).navigationBarsPadding().padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(Tk.GAP.dp),
        ) {
            if (tab == 0) WaterTab(waterByDay(all), month, selected, settings.weekStart, { month = it }, { selected = it })
            else MoodTab(moodByDay(all), month, selected, settings.weekStart, { month = it }, { selected = it })
        }
    }
}

// ───────────────────────────── Água ─────────────────────────────

@Composable
private fun WaterTab(
    data: Map<LocalDate, Pair<Int, Int>>, month: YearMonth, selected: LocalDate, ws: WeekStart,
    onMonth: (YearMonth) -> Unit, onSelect: (LocalDate) -> Unit,
) {
    val c = MaterialTheme.colorScheme
    val today = LocalDate.now()
    val water = Tk.c(Tk.WATER)
    fun count(d: LocalDate) = data[d]?.first ?: 0
    fun goal(d: LocalDate) = data[d]?.second?.takeIf { it > 0 } ?: data.values.lastOrNull()?.second ?: 2000
    val todayGoal = data[today]?.second ?: data.entries.maxByOrNull { it.key }?.value?.second ?: 2000
    val last7 = (6 downTo 0).map { today.minusDays(it.toLong()) }
    val avg = last7.sumOf { count(it) } / 7f
    // sequência: dias seguidos com a meta batida, terminando hoje (ou ontem, se hoje ainda não bateu)
    var streak = 0
    var d = if (data[today]?.let { it.first >= it.second && it.second > 0 } == true) today else today.minusDays(1)
    while (data[d]?.let { it.first >= it.second && it.second > 0 } == true) { streak++; d = d.minusDays(1) }
    val monthTotal = (1..month.lengthOfMonth()).sumOf { count(month.atDay(it)) }

    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        MiniCard(Modifier.weight(1f), water, Color.White, Tk.c(Tk.WATER_BG), null) {
            mlParts(count(today)).let { (n, u) -> Value(n, " $u", Tk.c(Tk.WATER_BG)) }; Caption("hoje · meta ${mlLabel(todayGoal)}", Tk.c(Tk.WATER_BG))
        }
        MiniCard(Modifier.weight(1f), Tk.c(Tk.WATER_BG), Tk.c(Tk.WATER_INK), c.onSurfaceVariant, null) {
            mlParts(Math.round(avg / 10f) * 10).let { (n, u) -> Value(n, " $u", c.onSurfaceVariant) }; Caption("média por dia (7 dias)", c.onSurfaceVariant)
        }
        MiniCard(Modifier.weight(1f), c.surface, c.onSurface, c.onSurfaceVariant, c.outlineVariant) {
            Value("$streak", if (streak == 1) " dia" else " dias", c.onSurfaceVariant); Caption("seguidos na meta", c.onSurfaceVariant)
        }
    }

    // últimos 7 dias
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(Tk.RADIUS_CARD.dp)).background(c.surface)
            .border(1.dp, c.outline, RoundedCornerShape(Tk.RADIUS_CARD.dp)).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text("ÚLTIMOS 7 DIAS", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = c.onSurfaceVariant, letterSpacing = 1.1.sp)
        val top = maxOf(todayGoal, last7.maxOf { count(it) }, 1)
        Row(Modifier.fillMaxWidth().height(130.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.Bottom) {
            last7.forEach { day ->
                val n = count(day)
                val met = n >= goal(day) && n > 0
                Column(Modifier.weight(1f).semantics { contentDescription = "${dayTitle(day)}: ${mlLabel(n)}" }, horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(if (n >= 1000) mlParts(n).first + "L" else "$n", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = if (n > 0) water else c.onSurfaceVariant, maxLines = 1)
                    Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.BottomCenter) {
                        Box(
                            Modifier.fillMaxWidth().height((92f * n / top).coerceAtLeast(4f).dp).clip(RoundedCornerShape(8.dp))
                                .background(if (met) water else Tk.c(Tk.WATER_EMPTY)),
                        )
                    }
                    Text(
                        day.dayOfWeek.getDisplayName(TextStyle.NARROW, PT).uppercase(), fontSize = 11.sp, fontWeight = FontWeight.Bold,
                        color = if (day == today) Tk.accent else c.onSurfaceVariant, modifier = Modifier.padding(top = 4.dp),
                    )
                }
            }
        }
        Text("Barra azul-escura = meta do dia batida. Valores em ml.", fontSize = 12.sp, color = c.onSurfaceVariant)
    }

    MonthGrid(
        month, selected, ws, onMonth, onSelect,
        subtitle = "${mlLabel(monthTotal)} no mês",
        a11y = { day -> "${dayTitle(day)}, ${mlLabel(count(day))}" },
    ) { day, isSel ->
        val n = count(day); val g = goal(day)
        val met = n >= g && n > 0
        val bg = when { met -> water; n > 0 -> Tk.c(Tk.WATER_EMPTY); else -> Color.Transparent }
        val fg = when { met -> Color.White; n > 0 -> Tk.c(Tk.WATER_INK); else -> c.onSurface }
        DayCircle(day, day == today, isSel, bg, fg)
    }

    DayPanelCard(dayTitle(selected)) {
        val n = count(selected); val g = goal(selected)
        Text(if (data[selected] == null) "Sem registro neste dia." else "${mlLabel(n)} de ${mlLabel(g)}", fontSize = 16.sp, fontWeight = FontWeight.Bold)
        if (data[selected] != null) {
            Box(Modifier.fillMaxWidth().height(8.dp).clip(CircleShape).background(Tk.c(Tk.WATER_EMPTY))) {
                Box(Modifier.fillMaxWidth((n.toFloat() / g).coerceIn(0f, 1f)).height(8.dp).clip(CircleShape).background(water))
            }
            if (n >= g) Text("Meta do dia batida 💧", fontSize = 13.sp, color = c.onSurfaceVariant)
        }
    }
}

// ───────────────────────────── Humor ─────────────────────────────

@Composable
private fun MoodTab(
    data: Map<LocalDate, Int>, month: YearMonth, selected: LocalDate, ws: WeekStart,
    onMonth: (YearMonth) -> Unit, onSelect: (LocalDate) -> Unit,
) {
    val c = MaterialTheme.colorScheme
    val today = LocalDate.now()
    val last7 = (6 downTo 0).map { today.minusDays(it.toLong()) }
    val vals7 = last7.mapNotNull { data[it] }
    val avg = if (vals7.isEmpty()) null else vals7.average()
    val monthDays = (1..month.lengthOfMonth()).count { data.containsKey(month.atDay(it)) }

    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        val tv = data[today]
        MiniCard(Modifier.weight(1f), tv?.let { moodColor(it) } ?: Tk.primary, Color.White, Color.White, null) {
            if (tv != null) Icon(moodIcon(tv), null, Modifier.size(26.dp), tint = Color.White) else Value("—", "", Color.White)
            Caption(tv?.let { "hoje: ${moodName(it)}" } ?: "hoje sem registro", Color.White)
        }
        MiniCard(Modifier.weight(1f), c.surfaceVariant, c.onSurface, c.onSurfaceVariant, null) {
            Value(avg?.let { moodName(Math.round(it).toInt().coerceIn(1, 3)) } ?: "—", "", c.onSurfaceVariant)
            Caption("média dos últimos 7 dias", c.onSurfaceVariant)
        }
        MiniCard(Modifier.weight(1f), c.surface, c.onSurface, c.onSurfaceVariant, c.outlineVariant) {
            Value("$monthDays", "/${month.lengthOfMonth()}", c.onSurfaceVariant); Caption("dias registrados no mês", c.onSurfaceVariant)
        }
    }

    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(Tk.RADIUS_CARD.dp)).background(c.surface)
            .border(1.dp, c.outline, RoundedCornerShape(Tk.RADIUS_CARD.dp)).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text("ÚLTIMOS 7 DIAS", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = c.onSurfaceVariant, letterSpacing = 1.1.sp)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            last7.forEach { day ->
                val v = data[day]
                Column(
                    Modifier.weight(1f).semantics { contentDescription = "${dayTitle(day)}: ${v?.let { moodName(it) } ?: "sem registro"}" },
                    horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Box(
                        Modifier.size(38.dp).clip(CircleShape).background(v?.let { moodColor(it) } ?: c.surfaceVariant),
                        contentAlignment = Alignment.Center,
                    ) { if (v != null) Icon(moodIcon(v), null, Modifier.size(24.dp), tint = Color.White) }
                    Text(
                        day.dayOfWeek.getDisplayName(TextStyle.NARROW, PT).uppercase(), fontSize = 11.sp, fontWeight = FontWeight.Bold,
                        color = if (day == today) Tk.accent else c.onSurfaceVariant,
                    )
                }
            }
        }
    }

    MonthGrid(
        month, selected, ws, onMonth, onSelect,
        subtitle = "$monthDays dias registrados",
        a11y = { day -> "${dayTitle(day)}, ${data[day]?.let { moodName(it) } ?: "sem registro"}" },
        legend = {
            Row(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
                (3 downTo 1).forEach { v ->
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        Box(Modifier.size(10.dp).clip(CircleShape).background(moodColor(v)))
                        Text(moodName(v), fontSize = 12.sp, color = c.onSurfaceVariant)
                    }
                }
            }
        },
    ) { day, isSel ->
        val v = data[day]
        DayCircle(day, day == today, isSel, v?.let { moodColor(it) } ?: Color.Transparent, if (v != null) Color.White else c.onSurface)
    }

    DayPanelCard(dayTitle(selected)) {
        val v = data[selected]
        if (v == null) Text("Sem registro neste dia.", fontSize = 16.sp, fontWeight = FontWeight.Bold)
        else Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Box(Modifier.size(40.dp).clip(CircleShape).background(moodColor(v)), contentAlignment = Alignment.Center) {
                Icon(moodIcon(v), null, Modifier.size(26.dp), tint = Color.White)
            }
            Text(moodName(v), fontSize = 16.sp, fontWeight = FontWeight.Bold)
        }
    }
}

// ───────────────────────────── Peças ─────────────────────────────

@Composable
private fun DayPanelCard(title: String, content: @Composable () -> Unit) {
    val c = MaterialTheme.colorScheme
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(Tk.RADIUS_MINI.dp)).background(c.surface)
            .border(1.dp, c.outline, RoundedCornerShape(Tk.RADIUS_MINI.dp)).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(title, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = c.onSurfaceVariant)
        content()
    }
}

@Composable
private fun DayCircle(day: LocalDate, isToday: Boolean, isSelected: Boolean, bg: Color, fg: Color) {
    val c = MaterialTheme.colorScheme
    Box(
        Modifier.size(40.dp).clip(CircleShape).background(bg)
            .then(
                when {
                    isSelected -> Modifier.border(2.dp, c.onSurface, CircleShape)
                    isToday -> Modifier.border(2.dp, Tk.accent, CircleShape)
                    else -> Modifier
                },
            ),
        contentAlignment = Alignment.Center,
    ) { Text("${day.dayOfMonth}", fontSize = 14.sp, fontWeight = if (isToday) FontWeight.ExtraBold else FontWeight.SemiBold, color = fg) }
}

/** Card do mês com setas ‹ ›, cabeçalho D S T Q Q S S e grade; cada célula é desenhada por [cell]. */
@Composable
private fun MonthGrid(
    month: YearMonth, selected: LocalDate, ws: WeekStart, onMonth: (YearMonth) -> Unit, onSelect: (LocalDate) -> Unit,
    subtitle: String, a11y: (LocalDate) -> String, legend: (@Composable () -> Unit)? = null,
    cell: @Composable (LocalDate, Boolean) -> Unit,
) {
    val c = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(Tk.RADIUS_CARD.dp)
    Column(Modifier.fillMaxWidth().clip(shape).background(c.surface).border(1.dp, c.outline, shape).padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(44.dp).clip(CircleShape).clickable { onMonth(month.minusMonths(1)) }.semantics { contentDescription = "Mês anterior"; role = Role.Button },
                contentAlignment = Alignment.Center,
            ) { Icon(Icons.Outlined.ChevronLeft, null) }
            Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(cap(month.month.getDisplayName(TextStyle.FULL, PT)) + " " + month.year, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold)
                Text(subtitle, fontSize = 12.sp, color = c.onSurfaceVariant)
            }
            Box(
                Modifier.size(44.dp).clip(CircleShape).clickable { onMonth(month.plusMonths(1)) }.semantics { contentDescription = "Próximo mês"; role = Role.Button },
                contentAlignment = Alignment.Center,
            ) { Icon(Icons.Outlined.ChevronRight, null) }
        }
        val first = month.atDay(1)
        val lead = if (ws == WeekStart.SUNDAY) first.dayOfWeek.value % 7 else first.dayOfWeek.value - 1
        val letters = if (ws == WeekStart.SUNDAY) listOf("D", "S", "T", "Q", "Q", "S", "S") else listOf("S", "T", "Q", "Q", "S", "S", "D")
        Row(Modifier.fillMaxWidth()) {
            letters.forEach {
                Text(it, Modifier.weight(1f), textAlign = TextAlign.Center, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = c.onSurfaceVariant)
            }
        }
        val cells = List(lead) { null } + (1..month.lengthOfMonth()).map { month.atDay(it) }
        cells.chunked(7).forEach { week ->
            Row(Modifier.fillMaxWidth()) {
                (0 until 7).forEach { i ->
                    val day = week.getOrNull(i)
                    Box(
                        Modifier.weight(1f).height(46.dp).then(
                            if (day != null) Modifier.clickable { onSelect(day) }.semantics { contentDescription = a11y(day); role = Role.Button } else Modifier,
                        ),
                        contentAlignment = Alignment.Center,
                    ) { if (day != null) cell(day, day == selected) }
                }
            }
        }
        legend?.invoke()
    }
}
