package com.example.widgetsapp.widget

import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import androidx.glance.GlanceModifier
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
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.TextAlign
import androidx.compose.ui.graphics.Color
import com.example.widgetsapp.model.CountUnit
import com.example.widgetsapp.model.CountdownContent
import com.example.widgetsapp.model.OnZero
import com.example.widgetsapp.model.WSize
import com.example.widgetsapp.model.WidgetConfig
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.abs

data class CountdownView(
    val hero: String,
    val heroIsWord: Boolean,
    val unit: String,
    val detail: String,
    val progress: Float?,
    val compact: Boolean = false,
)

fun countdownView(c: CountdownContent, now: Long): CountdownView {
    val diff = c.targetMillis - now
    val reached = diff <= 0
    val progress = c.startMillis?.takeIf { c.targetMillis > it }?.let {
        ((now - it).toFloat() / (c.targetMillis - it)).coerceIn(0f, 1f)
    }
    if (reached && c.onZero == OnZero.TODAY) return CountdownView("Hoje!", true, "", "", 1f)

    val totalMin = abs(diff) / 60_000
    val days = totalMin / 1440
    val hours = (totalMin % 1440) / 60
    val mins = totalMin % 60
    val hm = "%02dh %02dm".format(hours, mins)

    if (reached) {
        return if (days == 0L) CountdownView("Hoje!", true, "", "", 1f)
        else CountdownView(days.toString(), false, if (days == 1L) "dia atrás" else "dias atrás", hm, 1f)
    }
    return when (c.unit) {
        CountUnit.WEEKS -> {
            val weeks = days / 7
            CountdownView(weeks.toString(), false, if (weeks == 1L) "semana" else "semanas", "${days % 7}d · %02dh".format(hours), progress)
        }
        CountUnit.FULL -> CountdownView("${days}d %02dh %02dm".format(hours, mins), false, "restantes", "", progress, compact = true)
        else -> CountdownView(days.toString(), false, if (days == 1L) "dia" else "dias", hm, progress)
    }
}

private val shortDate = DateTimeFormatter.ofPattern("d MMM yyyy", Locale("pt", "BR"))
private val longDate = DateTimeFormatter.ofPattern("EEE, d MMM yyyy · HH:mm", Locale("pt", "BR"))

private fun heroSize(v: CountdownView, normal: Float, word: Float, compact: Float) = when {
    v.compact -> compact
    v.heroIsWord -> fitHero(word, v.hero.length)
    else -> fitHero(normal, v.hero.length)
}

@Composable
fun CountdownUi(cfg: WidgetConfig, c: CountdownContent, env: RenderEnv, pal: WPalette) {
    val ctx = androidx.glance.LocalContext.current
    val v = countdownView(c, env.nowMillis)
    val font = cfg.style.font
    val zone = ZoneId.systemDefault()
    val target = Instant.ofEpochMilli(c.targetMillis).atZone(zone)
    val heroWeight = FontWeight.Bold
    val day = 86_400_000L
    val total = c.startMillis?.takeIf { c.targetMillis > it }?.let { ((c.targetMillis - it) / day).toInt().coerceAtLeast(1) }
    val elapsed = c.startMillis?.let { (((env.nowMillis - it) / day).toInt() + 1).coerceIn(1, total ?: Int.MAX_VALUE) }

    when (cfg.size) {
        WSize.P -> Column(
            modifier = GlanceModifier.fillMaxSize(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            val low = LocalSize.current.height < 150.dp   // card baixo: sem a linha da data, título em 1 linha
            QText(c.title, 13f, pal.text, font, weight = FontWeight.Bold, maxLines = if (low) 1 else 2, align = TextAlign.Center)
            Spacer(GlanceModifier.height(2.dp))
            QText(v.hero, heroSize(v, if (low) 38f else 46f, if (low) 28f else 32f, 22f), pal.hero, font, weight = heroWeight, align = TextAlign.Center)
            if (v.unit.isNotEmpty()) QText(v.unit + if (v.detail.isNotEmpty()) " · ${v.detail}" else "", 12f, pal.sub, font, weight = FontWeight.Bold, maxLines = 1)
            if (!low) {
                Spacer(GlanceModifier.height(2.dp))
                QText(target.format(shortDate), 11f, pal.sub, font, maxLines = 1)
            }
        }

        WSize.M -> Row(modifier = GlanceModifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
            Column(GlanceModifier.defaultWeight()) {
                QCaps(cfg.caption(), pal.sub, 10f)
                Spacer(GlanceModifier.height(4.dp))
                QText(c.title, 18f, pal.text, font, weight = FontWeight.Bold, maxLines = 2)
                Spacer(GlanceModifier.height(4.dp))
                QText(target.format(shortDate), 13f, pal.sub, font, maxLines = 1)
            }
            Spacer(GlanceModifier.width(8.dp))
            Row(verticalAlignment = Alignment.Bottom) {
                QText(v.hero, heroSize(v, 52f, 36f, 26f), pal.hero, font, weight = heroWeight)
                if (v.unit.isNotEmpty()) {
                    Spacer(GlanceModifier.width(6.dp))
                    Column {
                        QText(v.unit, 13f, pal.hero, font, weight = FontWeight.Bold)
                        if (v.detail.isNotEmpty()) QText(v.detail, 12f, pal.sub, font)
                        Spacer(GlanceModifier.height(4.dp))
                    }
                }
            }
        }

        WSize.G -> {
          val tight = LocalSize.current.height < 320.dp   // widget G "baixo": reduz para nada ficar cortado
          Column(modifier = GlanceModifier.fillMaxSize()) {
            Row(GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
                Column(GlanceModifier.defaultWeight()) {
                    QCaps(cfg.caption(), pal.sub, 11f)
                    Spacer(GlanceModifier.height(4.dp))
                    QText(c.title, if (tight) 18f else 20f, pal.text, font, weight = FontWeight.Bold, maxLines = if (tight) 1 else 2)
                    Spacer(GlanceModifier.height(4.dp))
                    QText(target.format(longDate), 13f, pal.sub, font, maxLines = 1)
                }
                Spacer(GlanceModifier.width(10.dp))
                IconBadge(com.example.widgetsapp.R.drawable.ic_w_hourglass, pal.text, badgeBg(pal))
            }
            Spacer(GlanceModifier.defaultWeight())
            Row(GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.Bottom) {
                QText(v.hero, heroSize(v, if (tight) 60f else 88f, if (tight) 44f else 60f, 36f), pal.hero, font, weight = heroWeight)
                if (v.unit.isNotEmpty()) {
                    Spacer(GlanceModifier.width(12.dp))
                    Column {
                        QText(v.unit, 20f, pal.text, font, weight = FontWeight.Bold)
                        if (v.detail.isNotEmpty()) QText(v.detail, 14f, pal.sub, font)
                        Spacer(GlanceModifier.height(6.dp))
                    }
                }
            }
            v.progress?.let { p ->
                Spacer(GlanceModifier.height(if (tight) 8.dp else 14.dp))
                val barWidth = LocalSize.current.width - 32.dp
                Box(GlanceModifier.fillMaxWidth().height(8.dp).background(pal.divider).cornerRadius(4.dp)) {
                    Box(GlanceModifier.width(barWidth * p).height(8.dp).background(pal.accent).cornerRadius(4.dp)) {}
                }
                Spacer(GlanceModifier.height(if (tight) 4.dp else 8.dp))
                Row(modifier = GlanceModifier.fillMaxWidth()) {
                    QText("${(p * 100).toInt()}% do caminho", 12f, pal.sub, font, GlanceModifier.defaultWeight())
                    if (total != null && elapsed != null) QText("dia $elapsed de $total", 12f, pal.sub, font)
                }
            }
        }
        }
    }
}
