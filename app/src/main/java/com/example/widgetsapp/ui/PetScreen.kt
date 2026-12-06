package com.example.widgetsapp.ui

import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.rounded.BubbleChart
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Gesture
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.SentimentDissatisfied
import androidx.compose.material.icons.rounded.SentimentSatisfied
import androidx.compose.material.icons.rounded.Soap
import androidx.compose.material.icons.rounded.SportsBaseball
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.widgetsapp.data.Repository
import com.example.widgetsapp.model.AppSettings
import com.example.widgetsapp.model.Defaults
import com.example.widgetsapp.model.PetContent
import com.example.widgetsapp.model.PetKind
import com.example.widgetsapp.model.WSize
import com.example.widgetsapp.model.WidgetConfig
import com.example.widgetsapp.model.WidgetType
import com.example.widgetsapp.widget.PetAction
import com.example.widgetsapp.widget.PetLogic
import com.example.widgetsapp.widget.PetStatus
import com.example.widgetsapp.widget.Widgets
import com.example.widgetsapp.widget.petTheme
import com.example.widgetsapp.work.Scheduler
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

fun petStatusVector(s: PetStatus): ImageVector = when (s) {
    PetStatus.WEAK -> Icons.Rounded.Warning
    PetStatus.HUNGRY -> Icons.Rounded.Restaurant
    PetStatus.BORED -> Icons.Rounded.SentimentDissatisfied
    PetStatus.DIRTY -> Icons.Rounded.Soap
    PetStatus.HAPPY -> Icons.Rounded.Favorite
    PetStatus.OK -> Icons.Rounded.SentimentSatisfied
    PetStatus.GONE -> Icons.Rounded.Cloud
}

private fun playVector(k: PetKind) = when (k) {
    PetKind.FISH -> Icons.Rounded.BubbleChart
    PetKind.CAT -> Icons.Rounded.Gesture
    PetKind.DOG -> Icons.Rounded.SportsBaseball
}

/**
 * Palco do bichinho (fundo da espécie + cenário: areia, almofada ou tapete com bolinha).
 * Cores fixas, iguais no claro e no escuro, como o card do widget.
 */
@Composable
fun PetStage(kind: PetKind, height: Dp, modifier: Modifier = Modifier, compact: Boolean = false, content: @Composable BoxScope.() -> Unit) {
    val bg = when (kind) {
        PetKind.FISH -> Modifier.background(Brush.verticalGradient(listOf(Tk.c(Tk.PET_STAGE_FISH_TOP), Tk.c(Tk.WATER_BG))))
        else -> Modifier.background(Tk.c(petTheme(kind).bg))
    }
    Box(modifier.fillMaxWidth().height(height).clip(RoundedCornerShape(Tk.RADIUS_CARD.dp)).then(bg)) {
        val lift = if (compact) 30.dp else 34.dp
        when (kind) {
            PetKind.FISH -> {
                Box(Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(if (compact) 42.dp else 46.dp).background(Tk.c(Tk.PET_SAND)))
                Box(Modifier.align(Alignment.BottomStart).padding(start = 40.dp, bottom = if (compact) 26.dp else 30.dp).size(26.dp, 18.dp).clip(CircleShape).background(Tk.c(Tk.PET_SAND_STONE)))
                if (!compact) Box(Modifier.align(Alignment.BottomEnd).padding(end = 56.dp, bottom = 26.dp).size(38.dp, 22.dp).clip(CircleShape).background(Tk.c(Tk.PET_SAND_STONE_2)))
            }
            PetKind.CAT -> Box(Modifier.align(Alignment.BottomCenter).padding(bottom = lift).size(if (compact) 220.dp else 230.dp, if (compact) 44.dp else 46.dp).clip(CircleShape).background(Tk.c(Tk.PET_CUSHION)))
            PetKind.DOG -> {
                Box(Modifier.align(Alignment.BottomCenter).padding(bottom = lift).size(if (compact) 230.dp else 240.dp, if (compact) 40.dp else 42.dp).clip(CircleShape).background(Tk.c(Tk.PET_RUG)))
                Box(Modifier.align(Alignment.BottomEnd).padding(end = 44.dp, bottom = if (compact) 48.dp else 52.dp).size(if (compact) 24.dp else 26.dp).clip(CircleShape).background(Tk.c(Tk.PET_BALL)))
            }
        }
        content()
    }
}

/** Balão de fala branco, canto superior esquerdo do palco. */
@Composable
fun PetSpeech(text: String, modifier: Modifier = Modifier, maxWidth: Dp = 200.dp) {
    Text(
        text, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Tk.ink, lineHeight = 19.sp,
        modifier = modifier.widthIn(max = maxWidth)
            .clip(RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp, bottomEnd = 18.dp, bottomStart = 6.dp))
            .background(Color.White).padding(horizontal = 14.dp, vertical = 8.dp),
    )
}

/** Snackbar escuro do bichinho (frase da espécie depois de cada ação). */
@Composable
fun BoxScope.PetSnack(text: String?, key: Int) {
    AnimatedVisibility(
        visible = text != null, modifier = Modifier.align(Alignment.BottomCenter).padding(16.dp).navigationBarsPadding(),
        enter = fadeIn() + slideInVertically { it / 2 }, exit = fadeOut() + slideOutVertically { it / 2 },
    ) {
        Text(
            text ?: "", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, lineHeight = 20.sp,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            modifier = Modifier.clip(RoundedCornerShape(18.dp)).background(Tk.ink).padding(horizontal = 18.dp, vertical = 12.dp),
        )
    }
}

/** Tela do bichinho: palco animado, medidores e as 4 ações. */
@Composable
fun PetScreen(
    pet: PetContent,
    now: Long,
    reaction: PetReaction?,
    reactKey: Int,
    onBack: () -> Unit,
    onFeed: () -> Unit,
    onPlay: () -> Unit,
    onClean: () -> Unit,
    onPet: () -> Unit,
) {
    val c = MaterialTheme.colorScheme
    val dark = c.background.luminance() < 0.5f
    val name = pet.name.ifEmpty { pet.kind.defaultName }
    val status = PetLogic.status(pet)
    val days = PetLogic.daysTogether(pet, now)
    val theme = petTheme(pet.kind)

    Column(Modifier.fillMaxSize().background(c.background).statusBarsPadding()) {
        PetHeader(
            name, onBack, sub = "${pet.kind.label.lowercase()} · ${days}º dia juntos",
            trailing = {
                Row(
                    Modifier.height(36.dp).clip(RoundedCornerShape(99.dp)).background(c.surface)
                        .border(1.dp, c.outline, RoundedCornerShape(99.dp)).padding(horizontal = 14.dp),
                    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(Icons.Rounded.LocalFireDepartment, contentDescription = null, tint = c.secondary, modifier = Modifier.size(16.dp))
                    Text("$days ${if (days > 1) "dias" else "dia"}", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                }
            },
        )
        Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp)) {
            PetStage(
                pet.kind, 290.dp,
                Modifier.clickable(remember { MutableInteractionSource() }, indication = null, onClickLabel = "Fazer carinho", onClick = onPet),
            ) {
                PetArt(
                    pet.kind, PetLogic.mood(status), 180.dp, Modifier.align(Alignment.BottomCenter).offset(y = (-40).dp),
                    fade = PetLogic.fade(pet, now), reaction = reaction, reactKey = reactKey,
                )
                PetSpeech(PetLogic.speech(pet.kind, status), Modifier.align(Alignment.TopStart).padding(16.dp))
                Row(
                    Modifier.align(Alignment.TopEnd).padding(top = 16.dp, end = 14.dp).height(30.dp)
                        .clip(RoundedCornerShape(99.dp)).background(Color.White.copy(alpha = 0.75f)).padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    val sc = if (status.alert) Tk.accent else Tk.primary
                    Icon(petStatusVector(status), contentDescription = null, tint = sc, modifier = Modifier.size(15.dp))
                    Text(PetLogic.pillLabel(status), fontSize = 12.sp, fontWeight = FontWeight.ExtraBold, color = sc)
                }
                Text(
                    "TOQUE PARA FAZER CARINHO", fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.1.sp,
                    color = Tk.c(theme.accent), modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 12.dp),
                )
            }

            SectionLabel("como ele está", Modifier.padding(start = 4.dp, top = 18.dp, bottom = 6.dp))
            val full = c.tertiary
            val empty = if (dark) c.surfaceVariant else Tk.c(Tk.PET_CUP_EMPTY)
            MeterRow(Icons.Rounded.Restaurant, "Barriga", pet.hunger, full, empty)
            MeterRow(Icons.Rounded.Favorite, "Alegria", pet.joy, full, empty)
            MeterRow(Icons.Rounded.Soap, "Limpeza", pet.clean, full, empty)

            Row(Modifier.fillMaxWidth().padding(top = 16.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                ActionTile(Icons.Rounded.Restaurant, "Alimentar", onFeed)
                ActionTile(playVector(pet.kind), PetLogic.playLabel(pet.kind), onPlay)
                ActionTile(Icons.Rounded.Soap, PetLogic.cleanLabel(pet.kind), onClean)
                ActionTile(Icons.Rounded.Favorite, "Carinho", onPet)
            }

            Row(Modifier.padding(start = 4.dp, end = 4.dp, top = 14.dp, bottom = 96.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Outlined.Info, contentDescription = null, tint = c.onSurfaceVariant, modifier = Modifier.size(16.dp))
                Text(
                    if (status == PetStatus.WEAK) "$name tá fraquinho. Sem comida nas próximas ${PetLogic.hoursLeft(pet, now)}h, ele desaparece."
                    else "Cuide todo dia. Sem comida por 2 dias, $name desaparece. A gente avisa antes.",
                    fontSize = 12.sp, lineHeight = 17.sp, color = c.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun MeterRow(icon: ImageVector, label: String, value: Float, full: Color, empty: Color) {
    val c = MaterialTheme.colorScheme
    val n = kotlin.math.ceil(value - 0.001f).toInt().coerceIn(0, 8)
    Row(
        Modifier.fillMaxWidth()
            .drawBehind { drawLine(c.outlineVariant, Offset(0f, size.height), Offset(size.width, size.height), 1.5.dp.toPx()) }
            .padding(horizontal = 4.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Box(Modifier.size(30.dp).clip(CircleShape).background(c.surfaceVariant), contentAlignment = Alignment.Center) {
            Icon(icon, contentDescription = null, tint = c.tertiary, modifier = Modifier.size(17.dp))
        }
        Text(label, fontSize = 15.sp, modifier = Modifier.weight(1f))
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            repeat(8) { i -> Box(Modifier.size(14.dp, 18.dp).clip(RoundedCornerShape(5.dp)).background(if (i < n) full else empty)) }
        }
    }
}

@Composable
private fun androidx.compose.foundation.layout.RowScope.ActionTile(icon: ImageVector, label: String, onClick: () -> Unit) {
    val c = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(20.dp)
    Column(
        Modifier.weight(1f).height(74.dp).clip(shape).background(c.surface).border(1.dp, c.outline, shape).clickable(onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterVertically),
    ) {
        Box(Modifier.size(34.dp).clip(CircleShape).background(c.surfaceVariant), contentAlignment = Alignment.Center) {
            Icon(icon, contentDescription = null, tint = c.tertiary, modifier = Modifier.size(18.dp))
        }
        Text(label, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
    }
}

/**
 * Decide a tela do bichinho de um widget: Adotar (sem bichinho, ou "Adotar outro"), Desapareceu ou a tela do
 * bichinho. [widgetId] null = bichinho novo vindo da galeria (adota e pede ao launcher para fixar).
 */
@Composable
fun PetHost(initial: WidgetConfig, widgetId: Int?, settings: AppSettings, startAdopting: Boolean = false, onBack: () -> Unit, onConfigured: () -> Unit) {
    val ctx = LocalContext.current
    val repo = remember { Repository.get(ctx) }
    val scope = rememberCoroutineScope()
    var cfg by remember { mutableStateOf(initial) }
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var adopting by remember { mutableStateOf(startAdopting) }
    var reaction by remember { mutableStateOf<PetReaction?>(null) }
    var reactKey by remember { mutableIntStateOf(0) }
    var snack by remember { mutableStateOf<String?>(null) }
    var snackKey by remember { mutableIntStateOf(0) }
    val notifPerm = androidx.activity.compose.rememberLauncherForActivityResult(androidx.activity.result.contract.ActivityResultContracts.RequestPermission()) {}
    fun askNotif() {
        if (android.os.Build.VERSION.SDK_INT >= 33 &&
            androidx.core.content.ContextCompat.checkSelfPermission(ctx, android.Manifest.permission.POST_NOTIFICATIONS) != android.content.pm.PackageManager.PERMISSION_GRANTED
        ) notifPerm.launch(android.Manifest.permission.POST_NOTIFICATIONS)
    }
    val pet0 = cfg.content as? PetContent ?: PetContent()
    val pet = PetLogic.evolve(pet0, now)

    // ao abrir: grava o estado evoluído; com a tela aberta, os medidores seguem caindo
    LaunchedEffect(Unit) {
        if (widgetId != null && pet0.adopted) {
            repo.update(widgetId) { w -> (w.content as? PetContent)?.let { w.copy(content = PetLogic.evolve(it, System.currentTimeMillis())) } ?: w }
                ?.let { cfg = it }
        }
        while (true) { delay(30_000); now = System.currentTimeMillis() }
    }
    // os avisos de fome vêm ligados: pede a permissão quando a pessoa já está cuidando de um bichinho
    val caring = widgetId != null && pet.adopted && pet.goneAt == null && !adopting
    LaunchedEffect(caring) { if (caring && settings.petReminders) askNotif() }
    LaunchedEffect(snackKey) { if (snack != null) { delay(2800); snack = null } }

    fun say(text: String) { snack = text; snackKey++ }
    fun persist(next: WidgetConfig) = scope.launch {
        repo.save(next)
        if (widgetId != null && widgetId in Widgets.installedIds(ctx)) Widgets.refresh(ctx, next)
        Scheduler.onWidgetSaved(ctx, next)
    }
    fun act(a: (PetContent, Long) -> PetAction, r: PetReaction?, line: (PetContent) -> String) {
        val t = System.currentTimeMillis()
        val res = a(pet0, t)
        now = t
        if (res.content.goneAt != null) { cfg = cfg.copy(content = res.content); persist(cfg); return }
        if (res.accepted) {
            cfg = cfg.copy(content = res.content); persist(cfg)
            if (r != null) { reaction = r; reactKey++ }
        }
        say(line(res.content))
    }
    fun pinFailed() = Toast.makeText(
        ctx, "Seu launcher não permite adicionar daqui. Segure um espaço vazio da tela inicial e escolha Widgets › Pinly.",
        Toast.LENGTH_LONG,
    ).show()

    fun adopt(kind: PetKind, name: String) = scope.launch {
        val t = System.currentTimeMillis()
        val fresh = PetLogic.adopt(kind, name, t)
        if (widgetId == null) {
            val base = Defaults.newConfig(WidgetType.PET, WSize.M, settings).copy(content = fresh)
            if (Pinning.request(ctx, base)) {
                Toast.makeText(ctx, "Agora é só confirmar: ${fresh.name} vai pra tela inicial.", Toast.LENGTH_LONG).show()
                onBack()
            } else pinFailed()
            return@launch
        }
        val onHome = widgetId in Widgets.installedIds(ctx)
        // fora da tela inicial o tempo fica parado até ele ser ativado
        val next = cfg.copy(content = if (onHome) fresh else fresh.copy(pausedAt = t))
        cfg = next; now = t; adopting = false
        repo.save(next)
        if (onHome) {
            Widgets.refresh(ctx, next)
            Scheduler.onWidgetSaved(ctx, next)
            reaction = PetReaction.PET; reactKey++
            say("Bem-vindo, ${fresh.name}!")
            onConfigured()
        } else if (!Pinning.request(ctx, next)) pinFailed()
    }

    androidx.activity.compose.BackHandler(enabled = adopting && !startAdopting) { adopting = false }
    Box(Modifier.fillMaxSize()) {
        when {
            widgetId == null || !pet.adopted || adopting -> PetAdoptScreen(
                onBack = { if (adopting && !startAdopting) adopting = false else onBack() },
                onAdopt = { k, n -> adopt(k, n) },
            )
            pet.goneAt != null -> PetGoneScreen(
                pet, settings.petReminders,
                onReminders = { on -> if (on) askNotif(); scope.launch { repo.saveSettings(repo.settingsNow().copy(petReminders = on)); Scheduler.resync(ctx) } },
                onBack = onBack, onAdoptAnother = { adopting = true },
            )
            else -> PetScreen(
                pet, now, reaction, reactKey, onBack,
                onFeed = {
                    act(PetLogic::feed, PetReaction.FOOD) { c ->
                        if (pet.hunger >= 7.5f) PetLogic.fullLine(c.kind) else PetLogic.fedLine(c.kind, c.name)
                    }
                },
                onPlay = { act(PetLogic::play, PetReaction.PLAY) { c -> PetLogic.playLine(c.kind, c.name) } },
                onClean = { act(PetLogic::cleanUp, PetReaction.CLEAN) { c -> PetLogic.cleanLine(c.kind, c.name) } },
                onPet = { act(PetLogic::pet, PetReaction.PET) { c -> PetLogic.petLine(c.kind, c.name) } },
            )
        }
        PetSnack(snack, snackKey)
    }
}
