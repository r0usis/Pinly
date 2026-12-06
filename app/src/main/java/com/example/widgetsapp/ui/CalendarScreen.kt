@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)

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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.outlined.ChevronLeft
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.example.widgetsapp.data.CalEvent
import com.example.widgetsapp.data.CalendarData
import com.example.widgetsapp.data.EventKind
import com.example.widgetsapp.model.AppSettings
import com.example.widgetsapp.model.WeekStart
import com.example.widgetsapp.widget.CalendarPainter
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.TextStyle
import java.util.Locale

private val PT = Locale("pt", "BR")
private fun cap(s: String) = s.replaceFirstChar { it.uppercase() }
private fun monthLabel(m: YearMonth) = cap(m.month.getDisplayName(TextStyle.FULL, PT)) + " " + m.year

/** Tela cheia do calendário (abre ao tocar no widget): navega entre meses, seleciona dias e mostra o que há em cada um. */
@Composable
fun CalendarScreen(settings: AppSettings, onBack: () -> Unit, onAddReminder: (LocalDate) -> Unit) {
    val ctx = LocalContext.current
    val c = MaterialTheme.colorScheme
    var data by remember { mutableStateOf<CalendarData?>(null) }
    var month by remember { mutableStateOf(YearMonth.now()) }
    var selected by remember { mutableStateOf(LocalDate.now()) }

    var refresh by remember { mutableStateOf(0) }
    LaunchedEffect(refresh) { data = CalendarData.load(ctx) }
    val owner = LocalLifecycleOwner.current
    DisposableEffect(owner) {
        val obs = LifecycleEventObserver { _, e -> if (e == Lifecycle.Event.ON_RESUME) refresh++ }
        owner.lifecycle.addObserver(obs)
        onDispose { owner.lifecycle.removeObserver(obs) }
    }
    val d = data

    Column(Modifier.fillMaxWidth().statusBarsPadding()) {
        // barra superior
        Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(44.dp).clip(CircleShape).clickable(onClick = onBack).semantics { contentDescription = "Voltar"; role = Role.Button },
                contentAlignment = Alignment.Center,
            ) { Icon(Icons.Outlined.ChevronLeft, null, Modifier.size(26.dp), tint = c.onSurface) }
            Text("Calendário", fontSize = 20.sp, fontWeight = FontWeight.ExtraBold, modifier = Modifier.weight(1f).padding(start = 4.dp))
            Box(
                Modifier.height(36.dp).clip(CircleShape).background(c.surface).border(1.dp, c.outline, CircleShape)
                    .clickable { month = YearMonth.now(); selected = LocalDate.now() }.padding(horizontal = 14.dp),
                contentAlignment = Alignment.Center,
            ) { Text("Hoje", fontSize = 13.sp, fontWeight = FontWeight.Bold) }
            Box(Modifier.width(8.dp))
        }

        if (d == null) return@Column

        Column(
            Modifier.verticalScroll(rememberScrollState()).padding(horizontal = Tk.MARGIN.dp).navigationBarsPadding().padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(Tk.GAP.dp),
        ) {
            Summary(d)
            MonthCard(d, month, selected, settings.weekStart, { month = it }, { selected = it })
            DayPanel(d, selected, onAddReminder)
        }
    }
}

@Composable
private fun Summary(d: CalendarData) {
    val c = MaterialTheme.colorScheme
    val next = d.upcoming(40).firstOrNull { it.kind == EventKind.CONTAGEM }
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        val day = d.challengeDay(); val total = d.challengeTotal()
        MiniCard(Modifier.weight(1f), Tk.primary, Color.White, Tk.c(Tk.ON_PRIMARY_SOFT), null) {
            Value(if (day != null && total != null) "$day" else "—", if (total != null) "/$total" else "", Tk.c(Tk.ON_PRIMARY_SOFT))
            Caption(if (d.challenge != null) "dias · ${d.challenge.name}" else "sem desafio ativo", Tk.c(Tk.ON_PRIMARY_SOFT))
        }
        MiniCard(Modifier.weight(1f), c.surfaceVariant, c.onSurface, c.onSurfaceVariant, null) {
            Value(next?.let { d.inText(it).removePrefix("em ") } ?: "—", "", c.onSurfaceVariant)
            Caption(next?.let { "até ${it.title}" } ?: "sem contagem", c.onSurfaceVariant)
        }
        MiniCard(Modifier.weight(1f), c.surface, c.onSurface, c.onSurfaceVariant, c.outlineVariant) {
            Value(d.daysLeft()?.let { "${it}d" } ?: "—", "", c.onSurfaceVariant)
            Caption("fim do desafio", c.onSurfaceVariant)
        }
    }
}

@Composable
internal fun MiniCard(modifier: Modifier, bg: Color, fg: Color, @Suppress("UNUSED_PARAMETER") sub: Color, border: Color?, content: @Composable () -> Unit) {
    val shape = RoundedCornerShape(18.dp)
    androidx.compose.runtime.CompositionLocalProvider(androidx.compose.material3.LocalContentColor provides fg) {
        Column(
            modifier.clip(shape).background(bg).then(if (border != null) Modifier.border(1.dp, border, shape) else Modifier).padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) { content() }
    }
}

@Composable
internal fun Value(main: String, suffix: String, suffixColor: Color) {
    Row(verticalAlignment = Alignment.Bottom) {
        Text(main, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1)
        if (suffix.isNotEmpty()) Text(suffix, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = suffixColor, modifier = Modifier.padding(bottom = 2.dp))
    }
}

@Composable
internal fun Caption(text: String, color: Color) = Text(text, fontSize = 11.sp, color = color, lineHeight = 14.sp, maxLines = 2)

@Composable
private fun MonthCard(d: CalendarData, month: YearMonth, selected: LocalDate, ws: WeekStart, onMonth: (YearMonth) -> Unit, onSelect: (LocalDate) -> Unit) {
    val c = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(Tk.RADIUS_CARD.dp)
    Column(
        Modifier.fillMaxWidth().clip(shape).background(c.surface).border(1.dp, c.outlineVariant, shape).padding(start = 14.dp, end = 14.dp, top = 16.dp, bottom = 14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            NavButton(Icons.Outlined.ChevronLeft, "Mês anterior") { onMonth(month.minusMonths(1)) }
            Text(monthLabel(month), fontSize = 18.sp, fontWeight = FontWeight.ExtraBold, textAlign = TextAlign.Center, modifier = Modifier.weight(1f))
            NavButton(Icons.Outlined.ChevronRight, "Próximo mês") { onMonth(month.plusMonths(1)) }
        }
        Row(Modifier.fillMaxWidth()) {
            CalendarPainter.weekLetters(ws).forEach {
                Text(it, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = c.onSurfaceVariant, textAlign = TextAlign.Center, modifier = Modifier.weight(1f))
            }
        }
        val first = month.atDay(1)
        val rows = CalendarPainter.rowsOf(month, ws)
        val lead = CalendarPainter.col(first, ws)
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            repeat(rows) { r ->
                Row(Modifier.fillMaxWidth()) {
                    repeat(7) { col ->
                        val day = first.plusDays((r * 7 + col - lead).toLong()).takeIf { it.month == month.month }
                        if (day == null) Box(Modifier.weight(1f).height(46.dp))
                        else DayCell(d, day, day == selected, ws, Modifier.weight(1f)) { onSelect(day) }
                    }
                }
            }
        }
        Legend(d, month)
    }
}

@Composable
private fun NavButton(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, onClick: () -> Unit) {
    val c = MaterialTheme.colorScheme
    Box(
        Modifier.size(44.dp).clip(CircleShape).background(c.background).clickable(onClick = onClick).semantics { contentDescription = label; role = Role.Button },
        contentAlignment = Alignment.Center,
    ) { Icon(icon, null, Modifier.size(20.dp), tint = c.onSurface) }
}

@Composable
private fun DayCell(d: CalendarData, day: LocalDate, selected: Boolean, ws: WeekStart, modifier: Modifier, onClick: () -> Unit) {
    val c = MaterialTheme.colorScheme
    val col = CalendarPainter.col(day, ws)
    val lastOfMonth = day == day.withDayOfMonth(day.lengthOfMonth())
    val inBand = d.inBand(day)
    val l = if (inBand && (col == 0 || day.dayOfMonth == 1 || day == d.challenge?.start)) 18.dp else 0.dp
    val r = if (inBand && (col == 6 || lastOfMonth || day == d.today)) 18.dp else 0.dp
    val isToday = day == d.today
    val holiday = d.isHoliday(day)
    val events = d.on(day)
    val numColor = when {
        isToday -> Color.White
        holiday -> Tk.c(Tk.HOLIDAY_TEXT)
        col == (if (ws == WeekStart.SUNDAY) 0 else 6) -> c.onSurfaceVariant
        else -> c.onSurface
    }
    val aria = "${day.dayOfMonth} de ${day.month.getDisplayName(TextStyle.FULL, PT)}" +
        if (events.isNotEmpty()) ", ${events.size} lembrete(s)" else ""
    Column(
        modifier.height(46.dp).clickable(onClick = onClick).semantics(mergeDescendants = true) { contentDescription = aria; role = Role.Button },
        verticalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        Box(
            Modifier.fillMaxWidth().height(36.dp)
                .then(if (inBand) Modifier.background(c.surfaceVariant, RoundedCornerShape(topStart = l, bottomStart = l, topEnd = r, bottomEnd = r)) else Modifier),
            contentAlignment = Alignment.Center,
        ) {
            Box(
                Modifier.size(34.dp)
                    .drawBehind {
                        if (selected && !isToday) {
                            // anel duplo: 2dp de fundo + 2dp de tinta
                            drawCircle(c.surface, radius = size.minDimension / 2f + 1.dp.toPx(), style = Stroke(2.dp.toPx()))
                            drawCircle(c.onSurface, radius = size.minDimension / 2f + 3.dp.toPx(), style = Stroke(2.dp.toPx()))
                        }
                    }
                    .clip(CircleShape).background(if (isToday) c.secondary else Color.Transparent),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    day.dayOfMonth.toString(), fontSize = 14.sp, color = numColor,
                    fontWeight = if (isToday || holiday) FontWeight.ExtraBold else FontWeight.SemiBold,
                )
            }
        }
        Row(Modifier.fillMaxWidth().height(5.dp), horizontalArrangement = Arrangement.spacedBy(3.dp, Alignment.CenterHorizontally)) {
            d.kindsOn(day).forEach { Box(Modifier.size(5.dp).background(Tk.c(it.color), CircleShape)) }
        }
    }
}

@Composable
private fun Legend(d: CalendarData, month: YearMonth) {
    val c = MaterialTheme.colorScheme
    val kinds = (1..month.lengthOfMonth()).flatMap { d.kindsOn(month.atDay(it)) }.distinct().sortedBy { it.ordinal }
    androidx.compose.foundation.layout.FlowRow(
        Modifier.fillMaxWidth().padding(start = 4.dp, top = 2.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        d.challenge?.let { LegendItem(c.surfaceVariant, it.name, band = true) }
        kinds.forEach { LegendItem(Tk.c(it.color), it.label) }
    }
}

@Composable
private fun LegendItem(color: Color, label: String, band: Boolean = false) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Box(Modifier.then(if (band) Modifier.size(14.dp, 10.dp) else Modifier.size(7.dp)).background(color, CircleShape))
        Text(label, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.85f))
    }
}

@Composable
private fun DayPanel(d: CalendarData, sel: LocalDate, onAdd: (LocalDate) -> Unit) {
    val c = MaterialTheme.colorScheme
    val items = d.on(sel).sortedBy { it.kind.ordinal }
    val done = d.inBand(sel) && sel != d.today
    val total = items.size + if (done) 1 else 0
    val title = if (sel == d.today) "Hoje · ${sel.dayOfMonth} de ${sel.month.getDisplayName(TextStyle.FULL, PT)}"
    else cap(sel.dayOfWeek.getDisplayName(TextStyle.FULL, PT)) + ", ${sel.dayOfMonth} de ${sel.month.getDisplayName(TextStyle.FULL, PT)}"

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp), verticalAlignment = Alignment.Bottom) {
            Text(title, fontSize = 17.sp, fontWeight = FontWeight.ExtraBold, modifier = Modifier.weight(1f))
            if (total > 0) Text(if (total > 1) "$total itens" else "1 item", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = c.onSurfaceVariant)
        }
        if (done) EventCard(c.surfaceVariant, "Dia cumprido: ${d.challenge?.name}", "Desafio")
        items.forEach { EventCard(Tk.c(it.kind.color), it.title, listOfNotNull(d.kindLabel(it), it.detail).joinToString(" · ")) }
        if (total == 0) {
            Box(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).dashedBorder(c.outline, 18.dp).padding(14.dp),
                contentAlignment = Alignment.Center,
            ) { Text("Nada marcado para este dia.", fontSize = 13.sp, color = c.onSurfaceVariant) }
        }
        Row(
            Modifier.fillMaxWidth().height(48.dp).clip(CircleShape).background(c.primary).clickable { onAdd(sel) },
            horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(Icons.Filled.Add, null, Modifier.size(16.dp), tint = c.onPrimary)
            Box(Modifier.width(8.dp))
            Text("Lembrete neste dia", color = c.onPrimary, fontSize = 14.sp, fontWeight = FontWeight.Bold)
        }
        Text(
            "O lembrete vira uma nota com data aqui no Pinly. Ele não vai para a agenda do celular.",
            fontSize = 12.sp, color = c.onSurfaceVariant, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp),
        )
    }
}

@Composable
private fun EventCard(bar: Color, title: String, sub: String) {
    val c = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(18.dp)
    Row(
        Modifier.fillMaxWidth().clip(shape).background(c.surface).border(1.dp, c.outlineVariant, shape).padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(Modifier.size(10.dp, 36.dp).background(bar, RoundedCornerShape(5.dp)))
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(title, fontSize = 14.sp, fontWeight = FontWeight.Bold)
            if (sub.isNotBlank()) Text(sub, fontSize = 12.sp, color = c.onSurfaceVariant)
        }
    }
}
