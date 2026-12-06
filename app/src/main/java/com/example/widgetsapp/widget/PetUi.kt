package com.example.widgetsapp.widget

import android.widget.RemoteViews
import androidx.annotation.DrawableRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalContext
import androidx.glance.LocalSize
import androidx.glance.appwidget.AndroidRemoteViews
import androidx.glance.appwidget.cornerRadius
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxHeight
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.TextAlign
import com.example.widgetsapp.R
import com.example.widgetsapp.model.FontChoice
import com.example.widgetsapp.model.PetContent
import com.example.widgetsapp.model.PetKind
import com.example.widgetsapp.model.WSize
import com.example.widgetsapp.ui.Tk
import kotlin.math.ceil

/** Cores de cada espécie (fundo do widget, texto, destaque, copinho vazio). Usado no widget e no app. */
data class PetTheme(val bg: Long, val ink: Long, val accent: Long, val empty: Long, val label: String)

fun petTheme(k: PetKind) = when (k) {
    PetKind.FISH -> PetTheme(Tk.WATER_BG, Tk.WATER_INK, Tk.WATER, Tk.WATER_EMPTY, "PEIXE")
    PetKind.CAT -> PetTheme(Tk.SOFT, Tk.SOFT_INK, Tk.PRIMARY, Tk.PET_CAT_EMPTY, "GATO")
    PetKind.DOG -> PetTheme(Tk.PET_DOG_BG, Tk.PET_DOG_INK, Tk.DOT_ROTINA, Tk.PET_DOG_EMPTY, "CACHORRO")
}

/** Fundo do card do widget: cor da espécie, ou cinza quando desapareceu. */
fun petBg(c: PetContent): Long = if (c.goneAt != null) Tk.PET_GONE_BG else petTheme(c.kind).bg

@DrawableRes
fun petStatusIcon(s: PetStatus): Int = when (s) {
    PetStatus.WEAK -> R.drawable.ic_pet_warning
    PetStatus.HUNGRY -> R.drawable.ic_pet_food
    PetStatus.BORED -> R.drawable.ic_pet_sad
    PetStatus.DIRTY -> R.drawable.ic_pet_soap
    PetStatus.HAPPY -> R.drawable.ic_pet_heart
    PetStatus.OK -> R.drawable.ic_pet_happy
    PetStatus.GONE -> R.drawable.ic_pet_cloud
}

/** A arte tem margem em volta da base 120 (rabo, peixe nadando): a imagem é um pouco maior que o bichinho. */
private const val ART_VIEW = 140f / 120f

private fun flipperLayout(k: PetKind, m: PetMood): Int = when (k) {
    PetKind.CAT -> when (m) { PetMood.HAPPY -> R.layout.pet_flipper_cat_happy; PetMood.NORMAL -> R.layout.pet_flipper_cat_normal; PetMood.SAD -> R.layout.pet_flipper_cat_sad }
    PetKind.DOG -> when (m) { PetMood.HAPPY -> R.layout.pet_flipper_dog_happy; PetMood.NORMAL -> R.layout.pet_flipper_dog_normal; PetMood.SAD -> R.layout.pet_flipper_dog_sad }
    PetKind.FISH -> when (m) { PetMood.HAPPY -> R.layout.pet_flipper_fish_happy; PetMood.NORMAL -> R.layout.pet_flipper_fish_normal; PetMood.SAD -> R.layout.pet_flipper_fish_sad }
}

private fun goneDrawable(k: PetKind) = when (k) {
    PetKind.CAT -> R.drawable.pet_cat_gone
    PetKind.DOG -> R.drawable.pet_dog_gone
    PetKind.FISH -> R.drawable.pet_fish_gone
}

private val FRAME_IDS = intArrayOf(R.id.pet_f0, R.id.pet_f1, R.id.pet_f2, R.id.pet_f3, R.id.pet_f4, R.id.pet_f5, R.id.pet_f6, R.id.pet_f7)

/**
 * O bichinho animado: um ViewFlipper com os quadros em VectorDrawable (o launcher troca os quadros sozinho;
 * o widget não é atualizado por quadro). Fraquinho = quadros com alfa reduzido, em 3 degraus.
 */
@Composable
private fun PetFigure(kind: PetKind, mood: PetMood?, fade: Float, view: Dp) {
    val ctx = LocalContext.current
    if (mood == null) {
        Image(ImageProvider(goneDrawable(kind)), contentDescription = null, modifier = GlanceModifier.size(view))
        return
    }
    val rv = RemoteViews(ctx.packageName, flipperLayout(kind, mood)).apply {
        if (fade < 1f) {
            val a = (fade * 255).toInt()
            val n = if (kind == PetKind.FISH) 8 else 6
            for (i in 0 until n) setInt(FRAME_IDS[i], "setImageAlpha", a)
        }
    }
    AndroidRemoteViews(rv, GlanceModifier.size(view))
}

/** Uma linha de medidor: ícone + 8 copinhos. */
@Composable
private fun Meter(@DrawableRes icon: Int, value: Float, accent: Color, empty: Color) {
    val full = ceil(value - 0.001f).toInt().coerceIn(0, 8)
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(GlanceModifier.width(22.dp)) { GIcon(icon, accent, 15.dp) }
        Row {
            for (i in 0 until 8) {
                Box(GlanceModifier.width(if (i < 7) 14.dp else 11.dp).height(9.dp)) {
                    Box(GlanceModifier.size(11.dp, 9.dp).cornerRadius(3.dp).background(if (i < full) accent else empty)) {}
                }
            }
        }
    }
}

/** Widget do bichinho virtual. Sem botões: o toque (em [mod]) abre o app. */
@Composable
fun PetUi(size: WSize, c0: PetContent, mod: GlanceModifier) {
    val now = System.currentTimeMillis()
    val c = PetLogic.evolve(c0, now)
    val box = LocalSize.current
    val font = FontChoice.SANS_HEAVY
    val gone = c.goneAt != null
    val adopted = c.adopted
    val t = petTheme(c.kind)
    val status = if (adopted) PetLogic.status(c) else PetStatus.HAPPY
    val mood = if (gone) null else PetLogic.mood(status)
    val fade = PetLogic.fadeLevel(c, now)
    val accent = if (gone) Tk.c(Tk.PET_GONE_SUB) else Tk.c(t.accent)
    val statusColor = when {
        gone -> Tk.c(Tk.PET_GONE_SUB)
        status.alert && adopted -> Tk.accent
        else -> Tk.c(t.accent)
    }
    val icon = petStatusIcon(if (gone) PetStatus.GONE else status)
    val name = c.name.ifEmpty { c.kind.defaultName }

    if (size == WSize.P) {
        val avail = minOf(box.width.value - 32f, box.height.value - 26f - 42f)
        val view = minOf(92f * ART_VIEW, avail).coerceAtLeast(40f).dp
        Column(mod.padding(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Row(GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                QText((if (adopted) name else "Bichinho").uppercase(), 11f, accent, font, GlanceModifier.defaultWeight(), weight = FontWeight.Bold, maxLines = 1)
                if (adopted) GIcon(icon, statusColor, 18.dp)
            }
            Box(GlanceModifier.fillMaxWidth().defaultWeight(), contentAlignment = Alignment.Center) {
                PetFigure(c.kind, mood, fade, view)
            }
            when {
                !adopted -> QText("toque para adotar", 13f, Tk.c(t.accent), font, weight = FontWeight.Bold, maxLines = 1, align = TextAlign.Center)
                gone -> {
                    QText("$name desapareceu", 13f, Tk.c(Tk.PET_GONE_TEXT), font, weight = FontWeight.Bold, maxLines = 1, align = TextAlign.Center)
                    QText("toque para adotar outro", 11f, Tk.c(Tk.PET_GONE_SUB), font, maxLines = 1, align = TextAlign.Center)
                }
                else -> QText(PetLogic.shortLabel(c.kind, status), 13f, statusColor, font, weight = FontWeight.Bold, maxLines = 1, align = TextAlign.Center)
            }
        }
        return
    }

    // M: palco à esquerda, informações à direita
    val stage = minOf(140f, box.height.value - 28f).coerceAtLeast(60f)
    val view = minOf(128f * ART_VIEW, stage).dp
    Row(mod.padding(start = 10.dp, end = 20.dp, top = 14.dp, bottom = 14.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(GlanceModifier.size(stage.dp), contentAlignment = Alignment.Center) { PetFigure(c.kind, mood, fade, view) }
        Spacer(GlanceModifier.width(8.dp))
        Column(GlanceModifier.defaultWeight().fillMaxHeight(), verticalAlignment = Alignment.CenterVertically) {
            when {
                !adopted -> {
                    QText("BICHINHO VIRTUAL", 11f, Tk.c(t.accent), font, weight = FontWeight.Bold, maxLines = 1)
                    QText("Adote um bichinho", 20f, Tk.c(t.ink), font, weight = FontWeight.Bold, maxLines = 2)
                    QText("Toque para escolher quem vai morar aqui.", 12f, Tk.c(t.accent), font, maxLines = 2)
                }
                gone -> {
                    QText("DESAPARECEU", 11f, Tk.c(Tk.PET_GONE_SUB), font, weight = FontWeight.Bold, maxLines = 1)
                    Spacer(GlanceModifier.height(4.dp))
                    QText("$name foi procurar outro cantinho", 19f, Tk.c(Tk.PET_GONE_INK), font, weight = FontWeight.Bold, maxLines = 3)
                    Spacer(GlanceModifier.height(4.dp))
                    QText("Ficou 2 dias sem comida. Toque para adotar outro bichinho.", 12f, Tk.c(Tk.PET_GONE_SUB), font, maxLines = 3)
                }
                else -> {
                    Row(GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        QText(t.label, 11f, accent, font, GlanceModifier.defaultWeight(), weight = FontWeight.Bold, maxLines = 1)
                        GIcon(icon, statusColor, 18.dp)
                    }
                    QText(name, 22f, Tk.c(t.ink), font, weight = FontWeight.Bold, maxLines = 1)
                    QText(PetLogic.label(c, status, now), 13f, statusColor, font, weight = FontWeight.Bold, maxLines = 1)
                    Spacer(GlanceModifier.height(10.dp))
                    val empty = Tk.c(t.empty)
                    Meter(R.drawable.ic_pet_food, c.hunger, Tk.c(t.accent), empty)
                    Spacer(GlanceModifier.height(5.dp))
                    Meter(R.drawable.ic_pet_heart, c.joy, Tk.c(t.accent), empty)
                    Spacer(GlanceModifier.height(5.dp))
                    Meter(R.drawable.ic_pet_soap, c.clean, Tk.c(t.accent), empty)
                }
            }
        }
    }
}
