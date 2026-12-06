@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)

package com.example.widgetsapp.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.widgetsapp.data.CalendarEvents
import com.example.widgetsapp.data.PhotoStore
import com.example.widgetsapp.model.AppSettings
import com.example.widgetsapp.model.CalendarContent
import com.example.widgetsapp.model.CheckItem
import com.example.widgetsapp.model.ChecklistContent
import com.example.widgetsapp.model.GoalItem
import com.example.widgetsapp.model.GoalsContent
import com.example.widgetsapp.model.MoodContent
import com.example.widgetsapp.model.PhotoContent
import com.example.widgetsapp.model.PomodoroContent
import com.example.widgetsapp.model.QuoteContent
import com.example.widgetsapp.model.WaterContent
import com.example.widgetsapp.model.WidgetConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun MorePanels(cfg: WidgetConfig, settings: AppSettings, onChange: (WidgetConfig) -> Unit) {
    when (val c = cfg.content) {
        is ChecklistContent -> ChecklistPanel(c) { onChange(cfg.copy(content = it)) }
        is GoalsContent -> GoalsPanel(c) { onChange(cfg.copy(content = it)) }
        is PomodoroContent -> PomodoroPanel(c) { onChange(cfg.copy(content = it)) }
        is QuoteContent -> QuotePanel(c) { onChange(cfg.copy(content = it)) }
        is CalendarContent -> CalendarPanel(c) { onChange(cfg.copy(content = it)) }
        is com.example.widgetsapp.model.WeatherContent -> WeatherPanel(c) { onChange(cfg.copy(content = it)) }
        is WaterContent -> WaterPanel(c) { onChange(cfg.copy(content = it)) }
        is MoodContent -> MoodPanel(c) { onChange(cfg.copy(content = it)) }
        is PhotoContent -> PhotoPanel(c) { onChange(cfg.copy(content = it)) }
        else -> {}
    }
}

@Composable
private fun Stepper(label: String, value: Int, range: IntRange, suffix: String = "", onChange: (Int) -> Unit) {
    val c = MaterialTheme.colorScheme
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(label, fontSize = 15.sp, modifier = Modifier.weight(1f))
        StepButton("−", value > range.first) { onChange(value - 1) }
        Text("$value$suffix", fontSize = 16.sp, modifier = Modifier.padding(horizontal = 14.dp), color = c.onSurface)
        StepButton("+", value < range.last) { onChange(value + 1) }
    }
}

@Composable
private fun StepButton(glyph: String, enabled: Boolean, onClick: () -> Unit) {
    val c = MaterialTheme.colorScheme
    Box(
        Modifier.size(36.dp).clip(CircleShape).border(1.5.dp, c.outline, CircleShape).clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { Text(glyph, fontSize = 18.sp, color = if (enabled) c.onSurface else c.outline) }
}

@Composable
private fun ChecklistPanel(c: ChecklistContent, onChange: (ChecklistContent) -> Unit) {
    var draft by remember { mutableStateOf("") }
    val cc = MaterialTheme.colorScheme
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        SectionLabel("Título")
        QTextField(c.title, { onChange(c.copy(title = it)) }, hint = "hoje")
        SectionLabel("Itens")
        c.items.forEachIndexed { i, item ->
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(if (item.done) "☑" else "☐", fontSize = 20.sp, modifier = Modifier.clickable {
                    onChange(c.copy(items = c.items.mapIndexed { j, it -> if (i == j) it.copy(done = !it.done) else it }))
                })
                Box(Modifier.weight(1f)) {
                    QTextField(item.text, { t -> onChange(c.copy(items = c.items.mapIndexed { j, it -> if (i == j) it.copy(text = t) else it })) })
                }
                Text("✕", fontSize = 16.sp, color = cc.onSurfaceVariant, modifier = Modifier.clickable {
                    onChange(c.copy(items = c.items.filterIndexed { j, _ -> j != i }))
                }.padding(6.dp))
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(Modifier.weight(1f)) { QTextField(draft, { draft = it }, hint = "novo item") }
            QChip("adicionar", draft.isNotBlank(), {
                if (draft.isNotBlank()) { onChange(c.copy(items = c.items + CheckItem(draft.trim()))); draft = "" }
            })
        }
    }
}

@Composable
private fun GoalsPanel(c: GoalsContent, onChange: (GoalsContent) -> Unit) {
    var draft by remember { mutableStateOf("") }
    val cc = MaterialTheme.colorScheme
    fun edit(i: Int, f: (GoalItem) -> GoalItem) = onChange(c.copy(goals = c.goals.mapIndexed { j, g -> if (i == j) f(g) else g }))
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        SectionLabel("Título")
        QTextField(c.title, { onChange(c.copy(title = it)) }, hint = "metas de hoje")
        SectionLabel("Metas · quantas vezes por dia")
        c.goals.forEachIndexed { i, g ->
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(Modifier.weight(1f)) { QTextField(g.name, { t -> edit(i) { it.copy(name = t) } }) }
                    Text("✕", fontSize = 16.sp, color = cc.onSurfaceVariant, modifier = Modifier.clickable {
                        onChange(c.copy(goals = c.goals.filterIndexed { j, _ -> j != i }))
                    }.padding(6.dp))
                }
                Stepper("vezes por dia", g.target, 1..10) { t -> edit(i) { it.copy(target = t, count = it.count.coerceAtMost(t)) } }
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(Modifier.weight(1f)) { QTextField(draft, { draft = it }, hint = "nova meta (ex.: Lavar o rosto)") }
            QChip("adicionar", draft.isNotBlank(), {
                if (draft.isNotBlank()) { onChange(c.copy(goals = c.goals + GoalItem(draft.trim()))); draft = "" }
            })
        }
        QButton("Zerar hoje", { onChange(c.copy(goals = c.goals.map { it.copy(count = 0) })) }, Modifier.fillMaxWidth(), primary = false)
        Text("Toque numa meta no widget para somar 1. Ao passar do alvo, o próximo toque volta a zero. Tudo zera sozinho à meia-noite. M mostra 2 metas e G mostra 6.", fontSize = 13.sp, color = cc.onSurfaceVariant)
    }
}

@Composable
private fun PomodoroPanel(c: PomodoroContent, onChange: (PomodoroContent) -> Unit) {
    // mexer nos tempos reinicia o ciclo (o timer em andamento perderia o sentido)
    fun reset(next: PomodoroContent) = onChange(next.copy(running = false, phase = com.example.widgetsapp.model.PomodoroPhase.FOCUS, cycle = 1, remainingMs = next.focusMin * 60_000L))
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Stepper("Foco", c.focusMin, 5..90, " min") { reset(c.copy(focusMin = it)) }
        Stepper("Pausa", c.breakMin, 1..30, " min") { reset(c.copy(breakMin = it)) }
        Stepper("Ciclos", c.cycles, 1..8) { reset(c.copy(cycles = it)) }
        Text("Toque em ▶ no widget para iniciar. Ao terminar cada fase você recebe um aviso.", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun QuotePanel(c: QuoteContent, onChange: (QuoteContent) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        QSwitchRow("Usar minha própria citação", c.custom, { onChange(c.copy(custom = it)) }, hint = "Desligado: uma citação nova por dia")
        if (c.custom) {
            SectionLabel("Citação")
            QTextField(c.text, { onChange(c.copy(text = it)) }, hint = "Escreva a frase", singleLine = false, minHeight = 80.dp)
            SectionLabel("Autor")
            QTextField(c.author, { onChange(c.copy(author = it)) }, hint = "Quem disse?")
        }
    }
}

@Composable
private fun CalendarPanel(c: CalendarContent, onChange: (CalendarContent) -> Unit) {
    val ctx = LocalContext.current
    val ask = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok -> if (ok) onChange(c.copy(showEvents = true)) }
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        QSwitchRow(
            "Destacar dias com eventos", c.showEvents,
            { on ->
                if (!on) onChange(c.copy(showEvents = false))
                else if (CalendarEvents.hasPermission(ctx)) onChange(c.copy(showEvents = true))
                else ask.launch(android.Manifest.permission.READ_CALENDAR)
            },
            hint = "Lê o calendário do aparelho só para marcar os dias; nada sai do app.",
        )
        Text(
            "Os pontos e o “Próximos” vêm das suas contagens, notas com data, rotinas, aniversários (em Ajustes) e feriados nacionais. A faixa rosa liga os dias de uma contagem com “progresso desde…”. O início da semana fica em Ajustes. Toque no widget para abrir o calendário.",
            fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun WaterPanel(c: WaterContent, onChange: (WaterContent) -> Unit) {
    val q1 = c.quick.getOrElse(0) { 250 }
    val q2 = c.quick.getOrElse(1) { 500 }
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        SectionLabel("Meta diária")
        androidx.compose.foundation.layout.FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(1500, 2000, 2500, 3000, 3500).forEach { g ->
                QChip(com.example.widgetsapp.model.mlLabel(g), c.goal == g, { onChange(c.copy(goal = g)) })
            }
        }
        Stepper("Ajuste fino", c.goal / 100, 5..60, "00 ml") { onChange(c.copy(goal = it * 100)) }

        SectionLabel("Botão 1 do widget")
        androidx.compose.foundation.layout.FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(100, 150, 200, 250, 300).forEach { v -> QChip("$v ml", q1 == v, { onChange(c.copy(quick = listOf(v, q2))) }) }
        }
        SectionLabel("Botão 2 do widget")
        androidx.compose.foundation.layout.FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(350, 400, 500, 600, 750, 1000).forEach { v -> QChip("$v ml", q2 == v, { onChange(c.copy(quick = listOf(q1, v))) }) }
        }

        QButton("Zerar hoje", { onChange(c.copy(count = 0, last = 0)) }, Modifier.fillMaxWidth(), primary = false)
        Text(
            "Toque nos botões do widget para somar. O botão ↶ desfaz a última adição. O total zera sozinho à meia-noite e o histórico fica em Acompanhamento.",
            fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun MoodPanel(c: MoodContent, onChange: (MoodContent) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Toque num rosto no widget para registrar o humor de hoje. O tamanho M mostra os últimos 7 dias.", fontSize = 14.sp)
        Text("${c.log.size} dias registrados", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        QButton("Limpar histórico", { onChange(c.copy(log = emptyList())) }, Modifier.fillMaxWidth(), primary = false, enabled = c.log.isNotEmpty())
    }
}

@Composable
private fun PhotoPanel(c: PhotoContent, onChange: (PhotoContent) -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickMultipleVisualMedia(12)) { uris ->
        if (uris.isNotEmpty()) scope.launch {
            val paths = withContext(Dispatchers.IO) { uris.mapNotNull { PhotoStore.importUri(ctx, it) } }
            onChange(c.copy(photos = c.photos + paths, lastChangeMillis = System.currentTimeMillis()))
        }
    }
    val intervals = listOf(15 to "15 min", 30 to "30 min", 60 to "1 h", 360 to "6 h", 1440 to "1 dia")
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        SectionLabel("Fotos · ${c.photos.size}")
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            c.photos.forEachIndexed { i, path ->
                val bmp = remember(path) { PhotoStore.load(path) }
                Box {
                    if (bmp != null) Image(bmp.asImageBitmap(), null, Modifier.size(64.dp).clip(RoundedCornerShape(12.dp)), contentScale = ContentScale.Crop)
                    Text("✕", fontSize = 12.sp, color = androidx.compose.ui.graphics.Color.White,
                        modifier = Modifier.align(Alignment.TopEnd).padding(2.dp).clip(CircleShape).background(androidx.compose.ui.graphics.Color(0x99000000))
                            .clickable {
                                PhotoStore.delete(path)
                                val left = c.photos.filterIndexed { j, _ -> j != i }
                                onChange(c.copy(photos = left, index = 0))
                            }.padding(horizontal = 5.dp, vertical = 1.dp))
                }
            }
            Box(
                Modifier.size(64.dp).clip(RoundedCornerShape(12.dp)).dashedBorder(MaterialTheme.colorScheme.outline, 12.dp)
                    .clickable { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                contentAlignment = Alignment.Center,
            ) { Text("+", fontSize = 24.sp, color = MaterialTheme.colorScheme.onSurfaceVariant) }
        }
        SectionLabel("Álbum")
        QTextField(c.album, { onChange(c.copy(album = it)) }, hint = "Nome do álbum")
        SectionLabel("Legenda")
        QTextField(c.caption, { onChange(c.copy(caption = it)) }, hint = "Uma frase curta")
        SectionLabel("Trocar de foto a cada")
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            intervals.forEach { (m, label) -> QChip(label, c.intervalMin == m, { onChange(c.copy(intervalMin = m)) }) }
        }
    }
}

@Composable
private fun WeatherPanel(c: com.example.widgetsapp.model.WeatherContent, onChange: (com.example.widgetsapp.model.WeatherContent) -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val cc = MaterialTheme.colorScheme
    var query by remember { mutableStateOf(c.city) }
    var results by remember { mutableStateOf<List<com.example.widgetsapp.data.Weather.Place>>(emptyList()) }
    var busy by remember { mutableStateOf(false) }
    var msg by remember { mutableStateOf<String?>(null) }

    fun apply(next: com.example.widgetsapp.model.WeatherContent) = scope.launch {
        busy = true
        val fresh = com.example.widgetsapp.data.Weather.refreshContent(ctx, next)
        onChange(fresh ?: next)
        msg = if (fresh == null) "Não foi possível buscar o tempo agora (sem internet?). Tente de novo." else null
        busy = false
    }
    val askLocation = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok ->
        if (ok) apply(c.copy(useLocation = true, city = "Minha localização"))
        else msg = "Sem permissão de localização. Escolha uma cidade."
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        SectionLabel("Cidade")
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(Modifier.weight(1f)) { QTextField(query, { query = it }, hint = "ex.: Fortaleza") }
            QChip(if (busy) "…" else "buscar", query.isNotBlank(), {
                if (query.isNotBlank() && !busy) scope.launch {
                    busy = true
                    results = com.example.widgetsapp.data.Weather.search(query)
                    msg = if (results.isEmpty()) "Nenhuma cidade encontrada (ou sem internet)." else null
                    busy = false
                }
            })
        }
        results.forEach { p ->
            Text(
                p.name, fontSize = 15.sp, modifier = Modifier.fillMaxWidth().clickable {
                    results = emptyList(); query = p.name.substringBefore(" ·")
                    apply(c.copy(city = p.name.substringBefore(" ·"), lat = p.lat, lon = p.lon, useLocation = false))
                }.padding(vertical = 12.dp),
            )
        }
        QButton("Usar minha localização", {
            if (com.example.widgetsapp.data.Weather.hasLocationPermission(ctx)) apply(c.copy(useLocation = true, city = "Minha localização"))
            else askLocation.launch(android.Manifest.permission.ACCESS_COARSE_LOCATION)
        }, Modifier.fillMaxWidth(), primary = false)
        QButton("Atualizar agora", { apply(c) }, Modifier.fillMaxWidth(), primary = false, enabled = !busy && (c.lat != null || c.useLocation))
        msg?.let { Text(it, fontSize = 13.sp, color = cc.secondary) }
        Text(
            if (c.updatedMillis > 0) "Atualizado às " + java.time.Instant.ofEpochMilli(c.updatedMillis).atZone(java.time.ZoneId.systemDefault()).format(java.time.format.DateTimeFormatter.ofPattern("HH:mm")) + (c.temp?.let { " · $it°" } ?: "")
            else "Escolha uma cidade para ver o tempo.",
            fontSize = 13.sp, color = cc.onSurfaceVariant,
        )
        Text(
            "O tempo vem da Open-Meteo. Só a cidade escolhida (ou a localização aproximada, se você permitir) é enviada para buscar a previsão. Toque no widget para atualizar; ele também atualiza sozinho a cada ~30 min.",
            fontSize = 12.sp, color = cc.onSurfaceVariant,
        )
    }
}
