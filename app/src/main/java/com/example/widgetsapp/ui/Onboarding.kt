package com.example.widgetsapp.ui

import android.Manifest
import com.example.widgetsapp.model.heightDp
import com.example.widgetsapp.model.widthDp
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.draw.drawBehind
import androidx.compose.foundation.layout.aspectRatio
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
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
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.foundation.layout.offset
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.Event
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Insights
import androidx.compose.material.icons.outlined.SentimentDissatisfied
import androidx.compose.material.icons.outlined.SentimentNeutral
import androidx.compose.material.icons.outlined.SentimentSatisfied
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.widgetsapp.data.CalendarEvents
import com.example.widgetsapp.data.Repository
import com.example.widgetsapp.model.AppSettings
import com.example.widgetsapp.model.Defaults
import com.example.widgetsapp.model.NoteContent
import com.example.widgetsapp.model.ThemeColors
import com.example.widgetsapp.model.WSize
import com.example.widgetsapp.model.WaterContent
import com.example.widgetsapp.model.WeatherContent
import com.example.widgetsapp.model.WeekStart
import com.example.widgetsapp.model.WidgetConfig
import com.example.widgetsapp.model.WidgetType
import com.example.widgetsapp.work.Scheduler
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.TextStyle
import java.util.Locale

private const val STEPS = 8
private val CTAS = listOf("Bora começar", "Continuar", "Ficou lindo", "Entendi", "Entendi", "Continuar", "Quase lá", "Ir pro Pinly!")

/**
 * Primeiros passos (design "Onboarding Pinly · 1a Passo a passo"): telas cheias, cada uma com um widget de verdade
 * pra mexer, explicando o que não é óbvio: botões que funcionam na tela inicial, Desativados/Excluir,
 * agenda do celular x lembrete do Pinly, histórico de água e humor e backup.
 */
@Composable
fun OnboardingScreen(settings: AppSettings, onFinish: () -> Unit) {
    val c = MaterialTheme.colorScheme
    var step by rememberSaveable { mutableIntStateOf(0) }
    val last = step == STEPS - 1
    BackHandler(enabled = step > 0) { step-- }

    Column(Modifier.fillMaxSize().background(c.background).statusBarsPadding().navigationBarsPadding()) {
        Row(Modifier.fillMaxWidth().height(56.dp).padding(start = 8.dp, end = 16.dp), verticalAlignment = Alignment.CenterVertically) {
            if (step > 0) {
                Box(Modifier.size(44.dp).clip(CircleShape).clickable { step-- }, contentAlignment = Alignment.Center) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Voltar", modifier = Modifier.size(26.dp))
                }
            } else Spacer(Modifier.size(44.dp))
            Spacer(Modifier.weight(1f))
            if (!last) {
                Box(
                    Modifier.height(36.dp).clip(CircleShape).background(c.surface).border(1.dp, c.outline, CircleShape)
                        .clickable(onClick = onFinish).padding(horizontal = 14.dp),
                    contentAlignment = Alignment.Center,
                ) { Text("Pular", fontSize = 13.sp, fontWeight = FontWeight.Bold) }
            }
        }

        AnimatedContent(step, Modifier.weight(1f), transitionSpec = { fadeIn() togetherWith fadeOut() }, label = "passo") { s ->
            Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp).padding(bottom = 12.dp)) {
                when (s) {
                    0 -> StepWelcome(settings)
                    1 -> StepTypes()
                    2 -> StepStyle(settings)
                    3 -> StepInactive(settings)
                    4 -> StepCalendar(settings)
                    5 -> StepTracking(settings)
                    6 -> StepPet()
                    else -> StepBackup()
                }
            }
        }

        Column(Modifier.padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Row(Modifier.padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    repeat(STEPS) { i ->
                        Box(Modifier.size(width = 14.dp, height = 18.dp).clip(RoundedCornerShape(5.dp)).background(if (i <= step) Tk.primary else c.outlineVariant))
                    }
                }
                Spacer(Modifier.weight(1f))
                Text(buildAnnotatedString {
                    withStyle(SpanStyle(fontSize = 18.sp, fontWeight = FontWeight.Black, color = c.onSurface)) { append("${step + 1}") }
                    withStyle(SpanStyle(fontSize = 14.sp, fontWeight = FontWeight.ExtraBold, color = Tk.primary)) { append("/$STEPS") }
                })
            }
            QButton(CTAS[step], onClick = { if (last) onFinish() else step++ }, modifier = Modifier.fillMaxWidth())
        }
    }
}

// ───────────────────────── peças comuns ─────────────────────────

@Composable
private fun StepHeader(title: String, sub: String) {
    Column(Modifier.padding(horizontal = 4.dp)) {
        Text(title, fontSize = 28.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = (-0.6).sp, lineHeight = 32.sp)
        Text(sub, fontSize = 15.sp, lineHeight = 22.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 8.dp))
    }
}

@Composable
private fun Label(text: String, modifier: Modifier = Modifier) = SectionLabel(text, modifier.padding(horizontal = 4.dp))

@Composable
private fun Hint(text: String, modifier: Modifier = Modifier) =
    Text(text, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Tk.primary, modifier = modifier.padding(horizontal = 4.dp))

/** Cartão de explicação: ícone redondo, título e texto. */
@Composable
private fun InfoCard(icon: ImageVector, title: String, body: String, extra: (@Composable () -> Unit)? = null) {
    val c = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(22.dp)
    Column(Modifier.fillMaxWidth().clip(shape).background(c.surface).border(1.dp, c.outlineVariant, shape).padding(14.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Box(Modifier.size(36.dp).clip(CircleShape).background(Tk.soft), contentAlignment = Alignment.Center) {
                Icon(icon, null, Modifier.size(20.dp), tint = Tk.primary)
            }
            Column(Modifier.weight(1f)) {
                Text(title, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold)
                Text(body, fontSize = 13.sp, lineHeight = 19.sp, color = c.onSurfaceVariant, modifier = Modifier.padding(top = 2.dp))
            }
        }
        extra?.invoke()
    }
}

/** Configuração de exemplo, igual à de um widget novo. */
private fun sample(type: WidgetType, size: WSize, settings: AppSettings, id: Int) = Defaults.newConfig(type, size, settings, id)

private fun weatherSample(settings: AppSettings) = sample(WidgetType.WEATHER, WSize.P, settings, -902).let {
    it.copy(content = WeatherContent(city = "Minha localização", temp = 27, code = 0, isDay = false, high = 30, low = 26, rain = 51, updatedMillis = System.currentTimeMillis()))
}

/** Prévia com contorno de destaque (o "toque aqui" do design). */
@Composable
private fun Ringed(on: Boolean, modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    // o contorno é desenhado por fora do card: não empurra nada e tudo continua alinhado
    Box(
        modifier.drawBehind {
            if (on) {
                val out = 5.dp.toPx()
                drawRoundRect(
                    Tk.accent, topLeft = Offset(-out, -out), size = Size(size.width + 2 * out, size.height + 2 * out),
                    cornerRadius = CornerRadius(30.dp.toPx() + out), style = Stroke(2.dp.toPx()),
                )
            }
        },
    ) { content() }
}

// ───────────────────────── 1 · boas-vindas ─────────────────────────

@Composable
private fun StepWelcome(settings: AppSettings) {
    val c = MaterialTheme.colorScheme
    var ml by remember { mutableIntStateOf(250) }
    var tapped by remember { mutableStateOf(false) }
    val water = remember(ml) {
        sample(WidgetType.WATER, WSize.P, settings, -901).copy(content = WaterContent(count = ml, date = LocalDate.now().toString()))
    }
    val countdown = remember { sample(WidgetType.COUNTDOWN, WSize.M, settings, -903) }

    Column(Modifier.padding(horizontal = 4.dp)) {
        SectionLabel("Bem-vindo ao")
        Text(
            buildAnnotatedString { append("Pinly"); withStyle(SpanStyle(color = Tk.accent)) { append("!") } },
            fontSize = 54.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = (-1.6).sp, lineHeight = 60.sp,
        )
        Text(
            "Sua tela inicial merece mais que ícones. Monte widgets de água, clima, contagem e o que mais der na telha.",
            fontSize = 15.sp, lineHeight = 22.sp, color = c.onSurfaceVariant, modifier = Modifier.padding(top = 8.dp),
        )
    }
    // grade como a da tela inicial: dois P quadrados lado a lado e o M ocupando a largura toda, mesmas bordas
    Row(Modifier.padding(top = 22.dp), horizontalArrangement = Arrangement.spacedBy(Tk.GAP.dp)) {
        Ringed(!tapped, Modifier.weight(1f).aspectRatio(1f)) {
            WidgetPreview(water, Modifier.fillMaxSize(), maxScale = 3f) {
                ml = if (ml >= 2000) 0 else ml + 250
                tapped = true
            }
        }
        WidgetPreview(weatherSample(settings), Modifier.weight(1f).aspectRatio(1f), maxScale = 3f)
    }
    WidgetPreview(countdown, Modifier.padding(top = Tk.GAP.dp).fillMaxWidth().aspectRatio(countdown.widthDp.toFloat() / countdown.heightDp), maxScale = 3f)
    Hint(
        when {
            !tapped -> "Experimenta: toca no widget de água."
            ml == 0 -> "Ué, zerou? Toca de novo."
            ml >= 2000 -> "Meta de 2 L batida. Hidratação em dia!"
            ml < 1000 -> "Isso! Cada toque soma 250 ml."
            else -> "Seu rim tá orgulhoso."
        },
        Modifier.padding(top = 12.dp),
    )
    Text(
        "Na tela inicial é igual: os botões dos widgets funcionam direto, sem abrir o app.",
        fontSize = 13.sp, color = c.onSurfaceVariant, modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp),
    )
}

// ───────────────────────── 2 · tipos ─────────────────────────

private fun WidgetType.explain(): String = when (this) {
    WidgetType.COUNTDOWN -> "Conta os dias até uma data. Ligando “progresso desde…”, vira um desafio: ganha faixa no calendário e, no fim, uma imagem pra compartilhar."
    WidgetType.NOTE -> "Um recado na tela inicial. Se tiver data, aparece também no calendário do Pinly."
    WidgetType.CHECKLIST -> "Lista de tarefas. Dá pra marcar os itens direto na tela inicial."
    WidgetType.POMODORO -> "Timer de foco e pausa. Avisa quando cada fase termina."
    WidgetType.QUOTE -> "Uma frase nova todo dia."
    WidgetType.CALENDAR -> "O mês na tela inicial, com suas contagens, notas, rotinas, aniversários e feriados. Também pode mostrar a agenda do celular."
    WidgetType.GOALS -> "Pequenas metas do dia, tipo escovar os dentes 3 vezes. Cada toque soma um."
    WidgetType.WEATHER -> "Temperatura e previsão da sua região, pela localização aproximada."
    WidgetType.WATER -> "Toque em +250 ou +500 ml ao longo do dia. Tudo vira histórico."
    WidgetType.MOOD -> "Toque no rostinho que combina com o seu dia. Vira um mapa do seu mês."
    WidgetType.PHOTO -> "Suas fotos na tela inicial. Com várias, elas vão se revezando."
    WidgetType.PET -> "Um peixe, gato ou cachorro que mora no widget e se mexe sozinho. Comida, brincadeira e carinho são aqui no app."
}

@Composable
private fun StepTypes() {
    val c = MaterialTheme.colorScheme
    var sel by remember { mutableStateOf(WidgetType.COUNTDOWN) }
    StepHeader("Tem widget pra tudo. Quase tudo.", "São ${WidgetType.entries.size} tipos. Toque num pra ver o que ele faz.")
    Column(Modifier.padding(top = 20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        WidgetType.entries.chunked(3).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                row.forEach { t ->
                    val on = t == sel
                    val shape = RoundedCornerShape(20.dp)
                    Column(
                        Modifier.weight(1f).height(76.dp).clip(shape).background(if (on) c.primary else c.surface)
                            .border(1.dp, if (on) c.primary else c.outline, shape).clickable { sel = t },
                        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center,
                    ) {
                        Box(
                            Modifier.size(34.dp).clip(CircleShape).background(if (on) Color.White.copy(alpha = 0.16f) else Tk.soft),
                            contentAlignment = Alignment.Center,
                        ) { Icon(t.icon(), null, Modifier.size(19.dp), tint = if (on) Color.White else Tk.primary) }
                        Text(t.tileLabel, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = if (on) c.onPrimary else c.onSurface, modifier = Modifier.padding(top = 6.dp))
                    }
                }
                repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
    Spacer(Modifier.height(14.dp))
    InfoCard(sel.icon(), sel.label, sel.explain())
}

// ───────────────────────── 3 · estilo ─────────────────────────

@Composable
private fun StepStyle(settings: AppSettings) {
    var size by remember { mutableStateOf(WSize.M) }
    var color by remember { mutableStateOf(ThemeColors.PAPER) }
    val cfg = remember(size, color) {
        sample(WidgetType.COUNTDOWN, size, settings, -904).let {
            it.copy(style = it.style.copy(bgColor = color, border = color == ThemeColors.WHITE || color == ThemeColors.SAGE))
        }
    }
    StepHeader("Do seu jeitinho", "Pequeno, médio ou grandão. Rosa, branco, vinho ou azul. Você manda.")
    Box(Modifier.padding(top = 18.dp).fillMaxWidth().height(286.dp).clip(RoundedCornerShape(28.dp))) {
        HatchBackground(Modifier.fillMaxSize())
        WidgetPreview(cfg, Modifier.fillMaxSize().padding(14.dp), maxScale = 1f)
    }
    val sizes = WidgetType.COUNTDOWN.sizes
    QSegmented(sizes.map { "${it.label} ${it.cells}" }, sizes.indexOf(size), { size = sizes[it] }, Modifier.padding(top = 16.dp))
    Row(Modifier.fillMaxWidth().padding(top = 16.dp, start = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        SectionLabel("Tema", Modifier.weight(1f))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(ThemeColors.PAPER, ThemeColors.WHITE, ThemeColors.DEEP, ThemeColors.SAGE).forEach { col ->
                Swatch(Color(col), col == color, { color = col })
            }
        }
    }
    Text(
        "Fonte, cantos, transparência e foto de fundo também mudam, na aba Estilo de cada widget.",
        fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(horizontal = 4.dp, vertical = 14.dp),
    )
}

// ───────────────────────── 4 · desativados e excluir ─────────────────────────

@Composable
private fun StepInactive(settings: AppSettings) {
    val c = MaterialTheme.colorScheme
    val cards = remember {
        mapOf(
            WidgetType.WATER to sample(WidgetType.WATER, WSize.P, settings, -905).copy(content = WaterContent(count = 750, date = LocalDate.now().toString())),
            WidgetType.NOTE to sample(WidgetType.NOTE, WSize.P, settings, -906).copy(content = NoteContent(title = "Não esquecer!", body = "Comprar presente da mãe")),
            WidgetType.PHOTO to sample(WidgetType.PHOTO, WSize.P, settings, -907),
        )
    }
    val state = remember { mutableStateMapOf(WidgetType.WATER to "on", WidgetType.NOTE to "off", WidgetType.PHOTO to "off") }
    var event by remember { mutableStateOf("") }

    StepHeader(
        "Saiu da tela? Fica guardado.",
        "Tirou um widget da tela inicial? Ele vai para Desativados, cinza, com tudo o que tinha. Toque em Ativar pra trazer de volta.",
    )
    val on = cards.keys.filter { state[it] == "on" }
    val off = cards.keys.filter { state[it] == "off" }
    Column(Modifier.padding(top = 16.dp).animateContentSize(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Label("Na tela inicial")
        CardGrid(on.map { cards.getValue(it) }, inactive = false)
        if (off.isNotEmpty()) {
            Label("Desativados")
            CardGrid(
                off.map { cards.getValue(it) }, inactive = true, ring = event.isEmpty(),
                onActivate = { state[it.type] = "on"; event = "on" },
                onRemove = { state[it.type] = "gone"; event = "gone" },
            )
        }
    }
    if (event.isNotEmpty()) Hint(
        if (event == "on") "Voltou! No app de verdade, o Ativar põe ele de novo na tela inicial." else "Tchau, widget. O ✕ apaga de vez.",
        Modifier.padding(top = 12.dp),
    )
    Spacer(Modifier.height(14.dp))
    InfoCard(
        Icons.Outlined.DeleteOutline, "Apagar de vez",
        "Abra o widget no Pinly e toque em Excluir widget, no fim da tela. Se ele estiver na tela inicial, depois é só segurar e arrastar até Remover.",
    )
    Text(
        "Ninguém some sem querer: tirar da tela inicial nunca apaga nada.",
        fontSize = 13.sp, color = c.onSurfaceVariant, modifier = Modifier.padding(horizontal = 4.dp, vertical = 12.dp),
    )
}

@Composable
private fun CardGrid(
    list: List<WidgetConfig>, inactive: Boolean, ring: Boolean = false,
    onActivate: (WidgetConfig) -> Unit = {}, onRemove: (WidgetConfig) -> Unit = {},
) {
    val c = MaterialTheme.colorScheme
    list.chunked(2).forEach { row ->
        Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            row.forEach { cfg ->
                Box(Modifier.weight(1f).aspectRatio(1f)) {
                    WidgetPreview(cfg, Modifier.fillMaxSize().then(if (inactive) Modifier.alpha(0.55f) else Modifier), maxScale = 3f)
                    if (inactive) {
                        Box(Modifier.matchParentSize().clip(RoundedCornerShape(28.dp)).background(c.surfaceVariant.copy(alpha = 0.55f)))
                        Box(
                            Modifier.align(Alignment.TopEnd).padding(10.dp).size(32.dp).clip(CircleShape).background(c.surface)
                                .border(1.dp, c.outline, CircleShape).clickable { onRemove(cfg) },
                            contentAlignment = Alignment.Center,
                        ) { Icon(Icons.Filled.Close, "Excluir", Modifier.size(16.dp)) }
                        Box(
                            Modifier.align(Alignment.BottomCenter).padding(bottom = 14.dp)
                                .then(if (ring) Modifier.border(2.dp, Tk.accent, CircleShape).padding(3.dp) else Modifier)
                                .height(42.dp).clip(CircleShape).background(c.primary).clickable { onActivate(cfg) }.padding(horizontal = 22.dp),
                            contentAlignment = Alignment.Center,
                        ) { Text("Ativar", color = c.onPrimary, fontWeight = FontWeight.Bold, fontSize = 15.sp) }
                    }
                }
            }
            if (row.size == 1) Spacer(Modifier.weight(1f))
        }
    }
}

// ───────────────────────── 5 · calendário ─────────────────────────

private val FIXED_HOLIDAYS = setOf(1 to 1, 4 to 21, 5 to 1, 9 to 7, 10 to 12, 11 to 2, 11 to 15, 11 to 20, 12 to 25)

@Composable
private fun StepCalendar(settings: AppSettings) {
    val c = MaterialTheme.colorScheme
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val today = remember { LocalDate.now() }
    val month = remember { YearMonth.from(today) }
    var end by remember { mutableStateOf(minOf(today.plusDays(14), month.atEndOfMonth())) }
    val phoneDays = remember { setOf(today.plusDays(3), today.plusDays(9)).filter { YearMonth.from(it) == month }.toSet() }
    var phoneOn by remember { mutableStateOf(settings.phoneCalendar && CalendarEvents.hasPermission(ctx)) }

    fun setPhone(on: Boolean) = scope.launch {
        val repo = Repository.get(ctx)
        repo.saveSettings(repo.settingsNow().copy(phoneCalendar = on))
        phoneOn = on
    }
    val ask = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok ->
        if (ok) setPhone(true) else Toast.makeText(ctx, "Tudo bem! Dá pra ligar depois em Ajustes.", Toast.LENGTH_SHORT).show()
    }

    StepHeader(
        "O calendário junta tudo",
        "Contagens, notas com data, rotinas, aniversários e feriados aparecem sozinhos. Toque num dia pra marcar o fim do seu desafio.",
    )
    val shape = RoundedCornerShape(28.dp)
    Column(Modifier.padding(top = 14.dp).fillMaxWidth().clip(shape).background(c.surface).border(1.dp, c.outlineVariant, shape).padding(12.dp)) {
        Text(
            month.month.getDisplayName(TextStyle.FULL, Locale("pt", "BR")).replaceFirstChar { it.uppercase() } + " " + month.year,
            fontSize = 17.sp, fontWeight = FontWeight.ExtraBold, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
        )
        val monday = settings.weekStart == WeekStart.MONDAY
        val letters = if (monday) listOf("S", "T", "Q", "Q", "S", "S", "D") else listOf("D", "S", "T", "Q", "Q", "S", "S")
        Row(Modifier.padding(top = 4.dp)) { letters.forEach { Text(it, Modifier.weight(1f), fontSize = 11.sp, fontWeight = FontWeight.Bold, color = c.onSurfaceVariant, textAlign = TextAlign.Center) } }
        val lead = (month.atDay(1).dayOfWeek.value % 7).let { if (monday) (it + 6) % 7 else it }
        val cells = List(lead) { null } + (1..month.lengthOfMonth()).map { month.atDay(it) }
        cells.chunked(7).forEach { week ->
            Row(Modifier.padding(top = 2.dp)) {
                week.forEachIndexed { col, d ->
                    Column(Modifier.weight(1f).height(40.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        if (d != null) {
                            val inBand = !d.isBefore(today) && !d.isAfter(end)
                            val startCap = inBand && (d == today || col == 0)
                            val endCap = inBand && (d == end || col == 6 || d == month.atEndOfMonth())
                            val holiday = (d.monthValue to d.dayOfMonth) in FIXED_HOLIDAYS
                            Box(
                                Modifier.fillMaxWidth().height(30.dp)
                                    .background(
                                        if (inBand) Tk.soft else Color.Transparent,
                                        RoundedCornerShape(topStart = if (startCap) 15.dp else 0.dp, bottomStart = if (startCap) 15.dp else 0.dp, topEnd = if (endCap) 15.dp else 0.dp, bottomEnd = if (endCap) 15.dp else 0.dp),
                                    )
                                    .clickable(enabled = d.isAfter(today)) { end = d },
                                contentAlignment = Alignment.Center,
                            ) {
                                Box(
                                    Modifier.size(28.dp).clip(CircleShape)
                                        .background(if (d == today) Tk.accent else Color.Transparent)
                                        .then(if (d == end && d != today) Modifier.border(2.dp, c.onSurface, CircleShape) else Modifier),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        "${d.dayOfMonth}", fontSize = 13.sp,
                                        fontWeight = if (d == today || holiday) FontWeight.ExtraBold else FontWeight.SemiBold,
                                        color = when {
                                            d == today -> Color.White
                                            inBand -> Tk.ink
                                            holiday -> Tk.c(Tk.HOLIDAY_TEXT)
                                            else -> c.onSurface
                                        },
                                    )
                                }
                            }
                            val dot = when {
                                holiday -> Tk.c(Tk.DOT_FERIADO)
                                d in phoneDays -> Tk.c(Tk.DOT_NOTA)
                                else -> Color.Transparent
                            }
                            Box(Modifier.padding(top = 3.dp).size(5.dp).clip(CircleShape).background(dot))
                        }
                    }
                }
                repeat(7 - week.size) { Spacer(Modifier.weight(1f)) }
            }
        }
        Row(Modifier.padding(top = 8.dp, start = 4.dp), horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Legend(Modifier.size(width = 14.dp, height = 10.dp).clip(CircleShape).background(Tk.soft), "desafio · ${java.time.temporal.ChronoUnit.DAYS.between(today, end) + 1} dias")
            Legend(Modifier.size(7.dp).clip(CircleShape).background(Tk.c(Tk.DOT_FERIADO)), "feriado")
            Legend(Modifier.size(7.dp).clip(CircleShape).background(Tk.c(Tk.DOT_NOTA)), "agenda do celular")
        }
    }
    Spacer(Modifier.height(14.dp))
    InfoCard(
        Icons.Outlined.Event, "Agenda do celular",
        "O Pinly pode mostrar no calendário os eventos da agenda do seu celular. Ele só lê: nunca cria, muda ou apaga nada lá.",
    ) {
        QSwitchRow(
            "Mostrar agenda do celular", phoneOn,
            { want ->
                if (!want) setPhone(false)
                else if (CalendarEvents.hasPermission(ctx)) setPhone(true)
                else ask.launch(Manifest.permission.READ_CALENDAR)
            },
            Modifier.padding(top = 6.dp),
        )
    }
    Spacer(Modifier.height(10.dp))
    InfoCard(
        Icons.Outlined.EditNote, "Lembrete do Pinly não vai pra agenda",
        "No calendário, “Lembrete neste dia” cria uma nota com data dentro do Pinly. Ela aparece aqui e pode ir pra tela inicial, mas não entra na agenda do celular nem toca alarme.",
    )
}

@Composable
private fun Legend(swatch: Modifier, text: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Box(swatch)
        Text(text, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.85f))
    }
}

// ───────────────────────── 6 · água e humor ─────────────────────────

@Composable
private fun StepTracking(settings: AppSettings) {
    val c = MaterialTheme.colorScheme
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var mood by remember { mutableIntStateOf(0) }
    var s by remember { mutableStateOf(settings) }
    val notif = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {}
    fun save(next: AppSettings, needsNotif: Boolean) {
        s = next
        if (needsNotif && Build.VERSION.SDK_INT >= 33) notif.launch(Manifest.permission.POST_NOTIFICATIONS)
        scope.launch {
            val repo = Repository.get(ctx)
            val merged = repo.settingsNow().copy(waterReminder = next.waterReminder, moodQuestion = next.moodQuestion, notifyCountdown = next.notifyCountdown)
            repo.saveSettings(merged)
            Scheduler.applySettings(ctx, merged)
        }
    }

    StepHeader("Água e humor viram histórico", "Cada toque nos widgets fica guardado. Dá pra ver sequência, média e o mês inteiro.")

    val shape = RoundedCornerShape(28.dp)
    Column(Modifier.padding(top = 16.dp).fillMaxWidth().clip(shape).background(c.surface).border(1.dp, c.outlineVariant, shape).padding(16.dp)) {
        SectionLabel("Como foi seu dia?")
        Row(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            listOf(1, 2, 3).forEach { v ->
                val on = mood == v
                Column(
                    Modifier.weight(1f).clip(RoundedCornerShape(18.dp)).background(if (on) moodTint(v) else Tk.soft.copy(alpha = 0.6f))
                        .clickable { mood = v }.padding(vertical = 10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Icon(moodIco(v), null, Modifier.size(28.dp), tint = if (on) Color.White else moodTint(v))
                    Text(listOf("Ruim", "Mais ou menos", "Bem")[v - 1], fontSize = 12.sp, fontWeight = FontWeight.Bold, color = if (on) Color.White else Tk.ink)
                }
            }
        }
        // a semana: os 6 dias anteriores são de exemplo, hoje é o que a pessoa tocou
        val week = listOf(3, 2, 3, 1, 3, 2, mood)
        val days = (6 downTo 0).map { LocalDate.now().minusDays(it.toLong()) }
        Row(Modifier.padding(top = 14.dp)) {
            week.zip(days).forEach { (v, d) ->
                Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(
                        Modifier.size(26.dp).clip(CircleShape).background(if (v == 0) Color.Transparent else moodTint(v))
                            .then(if (v == 0) Modifier.border(1.5.dp, c.outline, CircleShape) else Modifier),
                    )
                    Text(d.dayOfWeek.getDisplayName(TextStyle.NARROW, Locale("pt", "BR")).uppercase(), fontSize = 11.sp, fontWeight = FontWeight.Bold, color = c.onSurfaceVariant, modifier = Modifier.padding(top = 4.dp))
                }
            }
        }

        SectionLabel("Água na semana", Modifier.padding(top = 18.dp))
        val water = listOf(2000, 1500, 2250, 1000, 2000, 1750, 1250)
        Row(Modifier.padding(top = 10.dp).fillMaxWidth().height(70.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.Bottom) {
            water.forEach { ml ->
                Box(
                    Modifier.weight(1f).fillMaxHeight(minOf(1f, ml / 2250f)).clip(RoundedCornerShape(6.dp))
                        .background(if (ml >= 2000) Tk.c(Tk.WATER) else Tk.c(Tk.WATER_EMPTY)),
                )
            }
        }
        Text("meta de 2 L · 3 dias batidos", fontSize = 12.sp, color = c.onSurfaceVariant, modifier = Modifier.padding(top = 6.dp))
    }

    Row(Modifier.padding(top = 14.dp, start = 4.dp, end = 4.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Box(Modifier.size(44.dp).clip(CircleShape).background(c.surface).border(1.dp, c.outline, CircleShape), contentAlignment = Alignment.Center) {
            Icon(Icons.Outlined.Insights, null, Modifier.size(20.dp))
        }
        Text("O histórico fica neste botão, no topo da galeria: abas Água e Humor.", fontSize = 13.sp, color = c.onSurfaceVariant, modifier = Modifier.weight(1f))
    }

    Label("Lembretes (opcional)", Modifier.padding(top = 18.dp, bottom = 2.dp))
    Column(Modifier.padding(horizontal = 4.dp)) {
        QSwitchRow("Lembrete de água", s.waterReminder, { save(s.copy(waterReminder = it), it) }, hint = "a cada ${s.waterEveryHours}h, se a meta não foi batida")
        QSwitchRow("Pergunta do humor", s.moodQuestion, { save(s.copy(moodQuestion = it), it) }, hint = "todo dia às %02d:00".format(s.moodHour))
        QSwitchRow("Avisar quando contagem zerar", s.notifyCountdown, { save(s.copy(notifyCountdown = it), it) }, hint = "no dia e na hora do evento")
        Text("Tudo isso muda depois em Ajustes.", fontSize = 12.sp, color = c.onSurfaceVariant, modifier = Modifier.padding(top = 4.dp))
    }
}

private fun moodTint(v: Int) = Tk.c(when (v) { 1 -> Tk.MOOD_BAD; 2 -> Tk.MOOD_OK; else -> Tk.MOOD_GOOD })
private fun moodIco(v: Int): ImageVector = when (v) { 1 -> Icons.Outlined.SentimentDissatisfied; 2 -> Icons.Outlined.SentimentNeutral; else -> Icons.Outlined.SentimentSatisfied }

// ───────────────────────── 7 · bichinho ─────────────────────────

@Composable
private fun StepPet() {
    val c = MaterialTheme.colorScheme
    var kind by rememberSaveable { mutableStateOf(com.example.widgetsapp.model.PetKind.CAT) }
    var reactKey by remember { mutableIntStateOf(0) }
    Label("novidade")
    Spacer(Modifier.height(4.dp))
    StepHeader("Um bichinho pra chamar de seu", "Ele mora num widget, se mexe sozinho e conta com você pra comer, brincar e ganhar carinho.")
    PetStage(
        kind, 268.dp,
        Modifier.padding(top = 18.dp).clickable(
            remember { androidx.compose.foundation.interaction.MutableInteractionSource() }, indication = null,
            onClickLabel = "Fazer carinho",
        ) { reactKey++ },
        compact = true,
    ) {
        PetArt(
            kind, com.example.widgetsapp.widget.PetMood.HAPPY, 170.dp,
            Modifier.align(Alignment.BottomCenter).offset(y = (-36).dp),
            reaction = if (reactKey > 0) PetReaction.PET else null, reactKey = reactKey,
        )
        PetSpeech(com.example.widgetsapp.widget.PetLogic.hello(kind), Modifier.align(Alignment.TopStart).padding(16.dp), maxWidth = 220.dp)
    }
    Row(Modifier.fillMaxWidth().padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)) {
        com.example.widgetsapp.model.PetKind.entries.forEach { k -> QChip(k.label, k == kind, { kind = k; reactKey = 0 }) }
    }
    Column(Modifier.padding(top = 14.dp)) {
        listOf(
            Icons.Rounded.Restaurant to "Alimente todo dia pelo app",
            Icons.Rounded.Favorite to "Brinque, dê banho e faça carinho",
            Icons.Rounded.Cloud to "Esqueceu dele por 2 dias? Ele desaparece.",
        ).forEach { (icon, text) ->
            Row(
                Modifier.fillMaxWidth()
                    .drawBehind { drawLine(c.outlineVariant, Offset(0f, size.height), Offset(size.width, size.height), 1.5.dp.toPx()) }
                    .padding(horizontal = 4.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(Modifier.size(30.dp).clip(CircleShape).background(c.surfaceVariant), contentAlignment = Alignment.Center) {
                    Icon(icon, null, Modifier.size(17.dp), tint = c.tertiary)
                }
                Text(text, fontSize = 15.sp)
            }
        }
    }
}

// ───────────────────────── 8 · backup ─────────────────────────

@Composable
private fun StepBackup() {
    StepHeader(
        "Trocou de celular? Leva tudo junto.",
        "O backup é um arquivo com todos os seus widgets e ajustes. O Pinly não salva nada na nuvem sozinho, então faça um de vez em quando.",
    )
    // o arquivo, de enfeite
    Row(
        Modifier.padding(top = 18.dp).fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(Tk.soft).padding(16.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(Modifier.size(44.dp).clip(RoundedCornerShape(12.dp)).background(Color.White), contentAlignment = Alignment.Center) {
            Icon(Icons.Outlined.Description, null, Modifier.size(24.dp), tint = Tk.primary)
        }
        Column {
            Text("pinly-backup.json", fontSize = 15.sp, fontWeight = FontWeight.ExtraBold, color = Tk.ink)
            Text("widgets, conteúdo, histórico e ajustes", fontSize = 12.sp, color = Tk.c(Tk.SOFT_SUB))
        }
    }
    Column(Modifier.padding(top = 14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        BackupStep(1, "Salvar", "Ajustes › Backup e restauração › Exportar backup. Escolha onde guardar: Downloads, Drive ou mande pra você mesmo.")
        BackupStep(2, "Recuperar", "No celular novo, instale o Pinly e vá em Ajustes › Backup e restauração › Restaurar de um arquivo.")
        BackupStep(3, "Ativar", "Os widgets voltam em Desativados. Toque em Ativar nos que você quer na tela inicial.")
    }
    Spacer(Modifier.height(14.dp))
    InfoCard(Icons.Outlined.Image, "As fotos não vão no backup", "Os widgets de foto voltam sem as imagens. É só escolher as fotos de novo.")
    Spacer(Modifier.height(10.dp))
    InfoCard(Icons.Outlined.CloudOff, "Tudo fica no seu celular", "Sem conta e sem nuvem: seus widgets e históricos não saem do aparelho, a não ser pelo backup que você mesmo salvar.")
    Text("Pronto, agora é com você!", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Tk.primary, modifier = Modifier.padding(horizontal = 4.dp, vertical = 14.dp))
}

@Composable
private fun BackupStep(n: Int, title: String, body: String) {
    val c = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(22.dp)
    Row(
        Modifier.fillMaxWidth().clip(shape).background(c.surface).border(1.dp, c.outlineVariant, shape).padding(14.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(Modifier.size(32.dp).clip(CircleShape).background(c.primary), contentAlignment = Alignment.Center) {
            Text("$n", color = c.onPrimary, fontWeight = FontWeight.Black, fontSize = 15.sp)
        }
        Column(Modifier.weight(1f)) {
            Text(title, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold)
            Text(body, fontSize = 13.sp, lineHeight = 19.sp, color = c.onSurfaceVariant, modifier = Modifier.padding(top = 2.dp))
        }
    }
}
