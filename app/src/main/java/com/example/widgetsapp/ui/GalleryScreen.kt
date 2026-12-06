package com.example.widgetsapp.ui

import androidx.compose.foundation.background
import com.example.widgetsapp.R
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.draw.shadow
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.HourglassTop
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.CheckBox
import androidx.compose.material.icons.outlined.TaskAlt
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.outlined.FormatQuote
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.WaterDrop
import androidx.compose.material.icons.outlined.SentimentSatisfied
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Pets
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.material.icons.outlined.Insights
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.draw.alpha
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.TextButton
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.example.widgetsapp.data.Repository
import com.example.widgetsapp.model.AppSettings
import com.example.widgetsapp.model.WSize
import com.example.widgetsapp.model.WidgetConfig
import com.example.widgetsapp.model.widthDp
import com.example.widgetsapp.model.heightDp
import com.example.widgetsapp.model.WidgetGroup
import com.example.widgetsapp.model.WidgetType
import com.example.widgetsapp.widget.Widgets

/** Junta os widgets pequenos (P) de dois em dois, para nenhum ficar sozinho com um buraco ao lado. */
private fun List<WidgetConfig>.pairSmall(): List<WidgetConfig> {
    val rest = toMutableList()
    val out = ArrayList<WidgetConfig>(size)
    while (rest.isNotEmpty()) {
        val w = rest.removeAt(0)
        out += w
        if (w.size == WSize.P) rest.indexOfFirst { it.size == WSize.P }.takeIf { it >= 0 }?.let { out += rest.removeAt(it) }
    }
    return out
}

fun WidgetType.icon(): ImageVector = when (this) {
    WidgetType.COUNTDOWN -> Icons.Outlined.HourglassTop
    WidgetType.NOTE -> Icons.Outlined.EditNote
    WidgetType.CHECKLIST -> Icons.Outlined.CheckBox
    WidgetType.POMODORO -> Icons.Outlined.Timer
    WidgetType.QUOTE -> Icons.Outlined.FormatQuote
    WidgetType.CALENDAR -> Icons.Outlined.CalendarMonth
    WidgetType.GOALS -> Icons.Outlined.TaskAlt
    WidgetType.WEATHER -> Icons.Outlined.WbSunny
    WidgetType.WATER -> Icons.Outlined.WaterDrop
    WidgetType.MOOD -> Icons.Outlined.SentimentSatisfied
    WidgetType.PHOTO -> Icons.Outlined.Image
    WidgetType.PET -> Icons.Outlined.Pets
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GalleryScreen(
    settings: AppSettings,
    onOpenWidget: (WidgetConfig) -> Unit,
    onNew: (WidgetType) -> Unit,
    onSettings: () -> Unit,
    onCalendar: () -> Unit = {},
    onTracker: () -> Unit = {},
    onAdoptPet: (WidgetConfig) -> Unit = {},
) {
    val ctx = LocalContext.current
    val c = MaterialTheme.colorScheme
    val repo = remember { Repository.get(ctx) }
    val all0 by repo.widgets.collectAsState(initial = emptyList())
    val all = all0.filter { !it.deleted }
    var installed by remember { mutableStateOf(Widgets.installedIds(ctx)) }
    var filter by remember { mutableStateOf<WidgetGroup?>(null) }
    var picker by remember { mutableStateOf(false) }

    val owner = LocalLifecycleOwner.current
    DisposableEffect(owner) {
        val obs = LifecycleEventObserver { _, e -> if (e == Lifecycle.Event.ON_RESUME) installed = Widgets.installedIds(ctx) }
        owner.lifecycle.addObserver(obs)
        onDispose { owner.lifecycle.removeObserver(obs) }
    }

    // bichinho que desapareceu conta como desativado, mesmo que o widget ainda esteja na tela inicial
    val now = remember(all0) { System.currentTimeMillis() }
    fun WidgetConfig.petGone() = (content as? com.example.widgetsapp.model.PetContent)
        ?.let { com.example.widgetsapp.widget.PetLogic.evolve(it, now).goneAt != null } == true
    val installedAll = all   // chips contam todos os widgets (na tela inicial + inativos)
    // os mais usados (mais interagidos) vão para o topo
    val activeAll = all.filter { it.id in installed && !it.petGone() && (filter == null || it.type.group == filter) }
        .sortedWith(compareByDescending<WidgetConfig> { it.uses }.thenBy { it.id }).pairSmall()
    val inactiveAll = all.filter { (it.id !in installed || it.petGone()) && (filter == null || it.type.group == filter) }.pairSmall()
    // "ver mais": mostra só até um pouco antes do fim da tela; o resto fica atrás do botão
    val cfgScreen = androidx.compose.ui.platform.LocalConfiguration.current
    var expanded by rememberSaveable { mutableStateOf(false) }
    val ordered = activeAll + inactiveAll
    val budget = cfgScreen.screenHeightDp * 0.55f
    val shown = if (expanded) ordered.size else run {
        var acc = 0f; var n = 0
        var open = false   // um P esperando o par na mesma linha
        for (w in ordered) {
            if (n == activeAll.size) open = false   // seção nova, linha nova
            val gh = when { w.type == WidgetType.CALENDAR && w.size == WSize.G -> 450; w.size == WSize.G -> 280; else -> w.heightDp }
            val cw = if (w.size == WSize.P) (cfgScreen.screenWidthDp - 46f) / 2f else cfgScreen.screenWidthDp - 32f
            val h = cw * gh / w.widthDp
            acc += (if (w.size == WSize.P) h / 2f else h) + Tk.GAP
            if (acc > budget && n >= 2) break
            open = w.size == WSize.P && !open
            n++
        }
        // não corta um par de pequenos no meio: o card ao lado vem junto
        if (open && n < ordered.size && n != activeAll.size && ordered[n].size == WSize.P) n + 1 else n
    }
    val visible = ordered.take(shown)
    val active = activeAll.filter { it in visible }
    val inactive = inactiveAll.filter { it in visible }
    val hidden = ordered.size - shown
    val scope = rememberCoroutineScope()
    var toDelete by remember { mutableStateOf<WidgetConfig?>(null) }
    val creatable = WidgetType.entries
    val today = remember { java.time.LocalDate.now() }
    val dateLabel = remember(today) {
        today.format(java.time.format.DateTimeFormatter.ofPattern("EEEE, d 'de' MMMM", java.util.Locale("pt", "BR")))
            .replaceFirstChar { it.uppercase() }
    }

    Box(Modifier.fillMaxSize()) {
        LazyVerticalGrid(
            columns = GridCells.Fixed(6),
            modifier = Modifier.fillMaxSize().statusBarsPadding(),
            contentPadding = PaddingValues(start = Tk.MARGIN.dp, end = Tk.MARGIN.dp, top = 12.dp, bottom = 120.dp),
            horizontalArrangement = Arrangement.spacedBy(Tk.GAP.dp),
            verticalArrangement = Arrangement.spacedBy(Tk.GAP.dp),
        ) {
            item(span = { GridItemSpan(6) }) {
                Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp), verticalAlignment = Alignment.Top) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(dateLabel, fontSize = 13.sp, fontWeight = FontWeight.Medium, color = c.onSurfaceVariant)
                        Text(
                            buildAnnotatedString {
                                append(stringResource(R.string.app_name))
                                withStyle(SpanStyle(color = c.secondary)) { append("!") }
                            },
                            fontSize = 34.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = (-0.68).sp,
                        )
                    }
                    Box(
                        Modifier.size(44.dp).clip(CircleShape).background(c.surface).border(1.dp, c.outline, CircleShape).clickable(onClick = onTracker),
                        contentAlignment = Alignment.Center,
                    ) { Icon(Icons.Outlined.Insights, contentDescription = "Acompanhamento de água e humor", modifier = Modifier.size(20.dp), tint = c.onSurface) }
                    Spacer(Modifier.size(8.dp))
                    Box(
                        Modifier.size(44.dp).clip(CircleShape).background(c.surface).border(1.dp, c.outline, CircleShape).clickable(onClick = onCalendar),
                        contentAlignment = Alignment.Center,
                    ) { Icon(Icons.Outlined.CalendarMonth, contentDescription = "Calendário", modifier = Modifier.size(20.dp), tint = c.onSurface) }
                    Spacer(Modifier.size(8.dp))
                    Box(
                        Modifier.size(44.dp).clip(CircleShape).background(c.surface).border(1.dp, c.outline, CircleShape).clickable(onClick = onSettings),
                        contentAlignment = Alignment.Center,
                    ) { Icon(Icons.Outlined.Tune, contentDescription = "Ajustes", modifier = Modifier.size(20.dp), tint = c.onSurface) }
                }
            }
            item(span = { GridItemSpan(6) }) {
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    QChip(if (filter == null) "Todos · ${installedAll.size}" else "Todos", filter == null, { filter = null })
                    WidgetGroup.entries.forEach { g ->
                        val n = installedAll.count { it.type.group == g }
                        QChip(if (filter == g) "${g.label} · $n" else g.label, filter == g, { filter = g })
                    }
                }
            }
            item(span = { GridItemSpan(6) }) { SectionLabel("na tela inicial", Modifier.padding(start = 4.dp, top = 4.dp)) }

            if (active.isEmpty() && inactive.isEmpty()) {
                item(span = { GridItemSpan(6) }) {
                    Text(
                        "Nada por aqui ainda. Toque em “novo widget” ou escolha um tipo abaixo.",
                        color = c.onSurfaceVariant, fontSize = 15.sp, modifier = Modifier.padding(vertical = 12.dp, horizontal = 4.dp),
                    )
                }
            }
            items(active, key = { it.id }, span = { GridItemSpan(if (it.size == WSize.P) 3 else 6) }) { cfg ->
                // o rótulo "TIPO · TAMANHO" fica dentro do próprio card do widget; sem legenda solta embaixo
                // na galeria os grandes ficam mais baixos (menos rolagem e sem vãos); na tela inicial vale o tamanho real
                val gh = when {
                    cfg.type == WidgetType.CALENDAR && cfg.size == WSize.G -> 450
                    cfg.size == WSize.G -> 280
                    else -> cfg.heightDp
                }
                WidgetPreview(
                    cfg,
                    Modifier.fillMaxWidth().aspectRatio(cfg.widthDp.toFloat() / gh),
                    maxScale = 1.4f,
                    heightDp = gh,
                    onClick = {
                        scope.launch { repo.update(cfg.id) { it.copy(uses = it.uses + 1) } }
                        onOpenWidget(cfg)
                    },
                )
            }

            if (inactive.isNotEmpty()) {
                item(span = { GridItemSpan(6) }) { SectionLabel("desativados", Modifier.padding(start = 4.dp, top = 10.dp)) }
                items(inactive, key = { "off${it.id}" }, span = { GridItemSpan(if (it.size == WSize.P) 3 else 6) }) { cfg ->
                    val gh = when {
                        cfg.type == WidgetType.CALENDAR && cfg.size == WSize.G -> 450
                        cfg.size == WSize.G -> 280
                        else -> cfg.heightDp
                    }
                    val shape = RoundedCornerShape(Tk.RADIUS_CARD.dp)
                    if (cfg.petGone()) {
                        // o card já vem cinza ("desapareceu"); embaixo, Adotar outro (mesmo widget) e Remover
                        Column {
                            WidgetPreview(cfg, Modifier.fillMaxWidth().aspectRatio(cfg.widthDp.toFloat() / gh), maxScale = 1.4f, heightDp = gh, onClick = { onOpenWidget(cfg) })
                            Row(Modifier.padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(
                                    Modifier.height(42.dp).clip(RoundedCornerShape(21.dp)).background(Tk.deep)
                                        .clickable { onAdoptPet(cfg) }.padding(horizontal = 22.dp),
                                    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Icon(Icons.Outlined.Pets, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                                    Text("Adotar outro", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                                }
                                Box(
                                    Modifier.height(42.dp).clip(RoundedCornerShape(21.dp)).border(1.dp, c.outline, RoundedCornerShape(21.dp))
                                        .clickable { toDelete = cfg }.padding(horizontal = 18.dp),
                                    contentAlignment = Alignment.Center,
                                ) { Text("Remover", fontSize = 14.sp, fontWeight = FontWeight.Bold) }
                            }
                        }
                        return@items
                    }
                    Box(Modifier.fillMaxWidth().aspectRatio(cfg.widthDp.toFloat() / gh)) {
                        Box(Modifier.matchParentSize().alpha(0.55f)) {
                            WidgetPreview(cfg, Modifier.fillMaxSize(), maxScale = 1.4f, heightDp = gh, onClick = { onOpenWidget(cfg) })
                        }
                        Box(Modifier.matchParentSize().clip(shape).background(Color(0xFF9A9094).copy(alpha = 0.28f)))
                        // excluir de vez
                        Box(
                            Modifier.align(Alignment.TopEnd).padding(6.dp).size(44.dp).clip(CircleShape)
                                .clickable { toDelete = cfg },
                            contentAlignment = Alignment.Center,
                        ) {
                            Box(Modifier.size(30.dp).clip(CircleShape).background(c.surface).border(1.dp, c.outline, CircleShape), contentAlignment = Alignment.Center) {
                                Icon(Icons.Filled.Close, contentDescription = "Excluir ${cfg.type.tileLabel}", modifier = Modifier.size(16.dp), tint = c.onSurface)
                            }
                        }
                        // ativar: pede ao launcher para fixar na tela inicial
                        Box(
                            Modifier.align(Alignment.BottomCenter).padding(bottom = 10.dp).height(44.dp)
                                .clip(RoundedCornerShape(22.dp)).background(c.primary)
                                .clickable {
                                    scope.launch {
                                        if (!Pinning.request(ctx, cfg)) {
                                            android.widget.Toast.makeText(
                                                ctx, "Seu launcher não permite adicionar daqui. Segure um espaço vazio da tela inicial e escolha Widgets › Pinly.",
                                                android.widget.Toast.LENGTH_LONG,
                                            ).show()
                                        }
                                    }
                                }
                                .padding(horizontal = 20.dp),
                            contentAlignment = Alignment.Center,
                        ) { Text("Ativar", color = c.onPrimary, fontSize = 15.sp, fontWeight = FontWeight.Bold) }
                    }
                }
            }

            if (hidden > 0 || (expanded && ordered.size > 2)) {
                item(span = { GridItemSpan(6) }, key = "more") {
                    val bg = c.background
                    Box(
                        Modifier.fillMaxWidth().height(56.dp).then(
                            if (!expanded) Modifier.drawBehind {
                                // fade na cor do fundo: dá a impressão de que a lista terminou ali
                                val fade = 130.dp.toPx()
                                drawRect(
                                    brush = Brush.verticalGradient(listOf(Color.Transparent, bg), startY = -fade, endY = size.height * 0.45f),
                                    topLeft = Offset(0f, -fade), size = androidx.compose.ui.geometry.Size(size.width, fade + size.height),
                                )
                            } else Modifier,
                        ),
                        contentAlignment = Alignment.Center,
                    ) {
                        Row(
                            Modifier.height(44.dp).clip(RoundedCornerShape(22.dp)).background(c.surface).border(1.dp, c.outline, RoundedCornerShape(22.dp))
                                .clickable { expanded = !expanded }.padding(horizontal = 18.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(if (expanded) "Ver menos" else "Ver mais · $hidden", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = c.onSurface)
                            Spacer(Modifier.size(4.dp))
                            Icon(if (expanded) Icons.Filled.KeyboardArrowUp else Icons.Filled.KeyboardArrowDown, null, Modifier.size(20.dp), tint = c.onSurface)
                        }
                    }
                }
            }

            item(span = { GridItemSpan(6) }) { SectionLabel("criar novo", Modifier.padding(start = 4.dp, top = 10.dp)) }
            items(creatable, span = { GridItemSpan(2) }) { type -> NewTile(type) { onNew(type) } }
        }

        toDelete?.let { w ->
            AlertDialog(
                onDismissRequest = { toDelete = null },
                title = { Text("Excluir ${w.type.tileLabel}?") },
                text = { Text("O conteúdo deste widget será apagado de vez.") },
                confirmButton = {
                    TextButton(onClick = {
                        toDelete = null
                        scope.launch {
                            if (w.id in installed) {
                                // ainda está na tela inicial (bichinho que desapareceu): marca como excluído
                                val gone = w.copy(deleted = true)
                                repo.save(gone)
                                com.example.widgetsapp.work.Scheduler.onWidgetDeactivated(ctx, gone)
                                Widgets.refresh(ctx, gone)
                                android.widget.Toast.makeText(ctx, "Excluído. Agora tire da tela inicial: segure o widget e arraste para Remover.", android.widget.Toast.LENGTH_LONG).show()
                            } else {
                                com.example.widgetsapp.work.Scheduler.onWidgetRemoved(ctx, w)
                                repo.delete(w.id)
                            }
                        }
                    }) { Text("Excluir") }
                },
                dismissButton = { TextButton(onClick = { toDelete = null }) { Text("Cancelar") } },
            )
        }

        // FAB: pílula de 56dp, tinta, sombra suave
        Box(Modifier.align(Alignment.BottomEnd).navigationBarsPadding().padding(end = Tk.MARGIN.dp, bottom = 28.dp)) {
            val shape = RoundedCornerShape(28.dp)
            Row(
                Modifier.height(56.dp).shadow(12.dp, shape, ambientColor = c.onSurface, spotColor = c.onSurface).clip(shape)
                    .background(c.primary).clickable { picker = true }.padding(start = 18.dp, end = 22.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Filled.Add, contentDescription = null, tint = c.onPrimary, modifier = Modifier.size(20.dp))
                Spacer(Modifier.size(8.dp))
                Text("novo widget", color = c.onPrimary, fontSize = 15.sp, fontWeight = FontWeight.Bold)
            }
        }
    }

    if (picker) {
        ModalBottomSheet(onDismissRequest = { picker = false }, containerColor = c.background) {
            Column(Modifier.padding(horizontal = 20.dp).padding(bottom = 24.dp).navigationBarsPadding(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SectionLabel("escolha o tipo")
                WidgetType.entries.chunked(3).forEach { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        row.forEach { t -> NewTile(t, Modifier.weight(1f)) { picker = false; onNew(t) } }
                        repeat(3 - row.size) { Box(Modifier.weight(1f)) }
                    }
                }
            }
        }
    }
}

@Composable
private fun NewTile(type: WidgetType, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val c = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(Tk.RADIUS_MINI.dp)
    Column(
        modifier.height(96.dp).clip(shape).background(c.surface).border(1.dp, c.outline, shape).clickable(onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center,
    ) {
        Box(Modifier.size(36.dp).clip(CircleShape).background(c.surfaceVariant), contentAlignment = Alignment.Center) {
            Icon(type.icon(), contentDescription = null, modifier = Modifier.size(18.dp), tint = c.tertiary)
        }
        Spacer(Modifier.height(8.dp))
        Text(type.tileLabel, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = c.onSurface, maxLines = 1)
    }
}
