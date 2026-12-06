package com.example.widgetsapp.widget

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.LocalContext
import androidx.glance.LocalSize
import androidx.glance.action.clickable
import androidx.glance.action.actionParametersOf
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.cornerRadius
import androidx.glance.background
import androidx.glance.ImageProvider
import androidx.glance.layout.Box
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.padding
import androidx.glance.text.FontStyle
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextAlign
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.example.widgetsapp.model.CalendarContent
import com.example.widgetsapp.model.ChecklistContent
import com.example.widgetsapp.model.WeatherContent
import com.example.widgetsapp.model.GoalsContent
import com.example.widgetsapp.model.CountdownContent
import com.example.widgetsapp.model.FontChoice
import com.example.widgetsapp.model.MoodContent
import com.example.widgetsapp.model.NoteContent
import com.example.widgetsapp.model.PhotoContent
import com.example.widgetsapp.model.PomodoroContent
import com.example.widgetsapp.model.QuoteContent
import com.example.widgetsapp.model.WSize
import com.example.widgetsapp.model.WaterContent
import com.example.widgetsapp.model.WidgetConfig
import com.example.widgetsapp.ui.QuadroActivity

/** Texto padrão dos widgets: aplica a fonte escolhida, a cor da paleta e os tamanhos em sp. */
@Composable
fun QText(
    text: String,
    size: Float,
    color: Color,
    font: FontChoice,
    modifier: GlanceModifier = GlanceModifier,
    weight: FontWeight = FontWeight.Normal,
    italic: Boolean = false,
    mono: Boolean = false,
    maxLines: Int = Int.MAX_VALUE,
    align: TextAlign? = null,
    strike: Boolean = false,
) {
    Text(
        text = text,
        modifier = modifier,
        maxLines = maxLines,
        style = TextStyle(
            color = ColorProvider(color),
            fontSize = size.sp,
            fontWeight = weight,
            fontStyle = if (italic) FontStyle.Italic else font.italic(),
            fontFamily = if (mono) androidx.glance.text.FontFamily.Monospace else font.family(),
            textAlign = align,
            textDecoration = if (strike) androidx.glance.text.TextDecoration.LineThrough else null,
        ),
    )
}

/** Rótulo pequeno em mono, como no wireframe. */
@Composable
fun QLabel(text: String, color: Color, size: Float = 10f, modifier: GlanceModifier = GlanceModifier, maxLines: Int = 1) =
    QText(text, size, color, FontChoice.MONO, modifier, mono = true, maxLines = maxLines)

fun fitHero(base: Float, length: Int): Float = if (length <= 3) base else (base * 3f / length).coerceAtLeast(base * 0.45f)

/**
 * Layout (P/M/G) escolhido pelo tamanho REAL do widget na tela, não pelo tamanho com que foi criado:
 * se o usuário redimensiona o widget no launcher, o conteúdo acompanha.
 * Entre os tamanhos que o tipo suporta, usa o maior que cabe (ou o menor, se nenhum couber).
 */
@Composable
fun effectiveSize(type: com.example.widgetsapp.model.WidgetType): WSize {
    val s = LocalSize.current
    val wanted = when {
        s.height >= 240.dp && s.width >= 150.dp -> WSize.G   // alto, mesmo estreito (2 colunas), usa o layout grande
        s.width >= 250.dp -> WSize.M
        else -> WSize.P
    }
    val allowed = type.sizes
    return allowed.lastOrNull { it.ordinal <= wanted.ordinal } ?: allowed.first()
}

@Composable
fun WidgetRoot(cfg0: WidgetConfig, env: RenderEnv) {
    val ctx = LocalContext.current
    val size = LocalSize.current
    val pet = cfg0.content as? com.example.widgetsapp.model.PetContent
    // o bichinho não tem editor de estilo: o fundo é sempre o da espécie (cinza quando desapareceu)
    val cfg = cfg0.copy(
        size = effectiveSize(cfg0.type),
        style = if (pet == null) cfg0.style
        else cfg0.style.copy(bgKind = com.example.widgetsapp.model.BgKind.COLOR, bgColor = petBg(PetLogic.evolve(pet, System.currentTimeMillis())), border = false),
    )
    val pal = remember(cfg, env.bgPhoto) { paletteFor(cfg, env.bgPhoto != null) }
    val bmp = remember(cfg, size, env.bgPhoto) {
        BackgroundPainter.paint(cfg, size.width.value, size.height.value, ctx.resources.displayMetrics.density, env.bgPhoto, pal)
    }
    val pad = if (cfg.size == WSize.P) 14.dp else 16.dp
    val opensApp = when (val c = cfg.content) {
        is NoteContent -> c.tapOpens
        is ChecklistContent, is GoalsContent, is WeatherContent, is PomodoroContent, is WaterContent, is MoodContent -> false
        else -> true
    }
    var mod = GlanceModifier.fillMaxSize().background(ImageProvider(bmp), contentScale = androidx.glance.layout.ContentScale.Crop)
    if (opensApp && !cfg.deleted) mod = mod.clickable(actionStartActivity(
        if (cfg.content is com.example.widgetsapp.model.CalendarContent) QuadroActivity.calendarIntent(ctx) else QuadroActivity.editIntent(ctx, cfg.id),
    ))
    // Água: os botões (+250 / +500 / desfazer) ficam dentro do widget

    if (cfg.deleted) {
        Box(modifier = mod.padding(pad), contentAlignment = androidx.glance.layout.Alignment.Center) {
            androidx.glance.layout.Column(horizontalAlignment = androidx.glance.layout.Alignment.CenterHorizontally) {
                QText("Widget excluído", 14f, pal.text, cfg.style.font, weight = FontWeight.Bold, maxLines = 1, align = TextAlign.Center)
                QText("segure e arraste para remover", 11f, pal.sub, cfg.style.font, maxLines = 2, align = TextAlign.Center)
            }
        }
        return
    }

    if (pet != null) {
        PetUi(cfg.size, pet, mod)
        return
    }

    Box(modifier = mod.padding(pad)) {
        when (val c = cfg.content) {
            is CountdownContent -> CountdownUi(cfg, c, env, pal)
            is NoteContent -> NoteUi(cfg, c, pal)
            is ChecklistContent -> ChecklistUi(cfg, c, pal)
            is GoalsContent -> GoalsUi(cfg, c, pal)
            is WeatherContent -> WeatherUi(cfg, c, pal)
            is PomodoroContent -> PomodoroUi(cfg, c, pal)
            is QuoteContent -> QuoteUi(cfg, c, env, pal)
            is CalendarContent -> CalendarUi(cfg, env, pal)
            is WaterContent -> WaterUi(cfg, c, env, pal)
            is MoodContent -> MoodUi(cfg, c, env, pal)
            is PhotoContent -> PhotoUi(cfg, c, pal)
            is com.example.widgetsapp.model.PetContent -> Unit   // desenhado acima
        }
    }
}
