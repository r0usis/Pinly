package com.example.widgetsapp.widget

import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import androidx.glance.GlanceModifier
import androidx.glance.LocalContext
import androidx.glance.LocalSize
import androidx.glance.action.actionParametersOf
import androidx.glance.action.clickable
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.layout.Alignment
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import com.example.widgetsapp.R
import com.example.widgetsapp.model.WSize
import com.example.widgetsapp.model.WeatherContent
import com.example.widgetsapp.model.WidgetConfig
import com.example.widgetsapp.ui.QuadroActivity
import java.time.LocalDate
import java.time.format.TextStyle
import java.util.Locale

private val PT = Locale("pt", "BR")

fun weatherIcon(code: Int, day: Boolean): Int = when (code) {
    0, 1 -> if (day) R.drawable.ic_w_sun else R.drawable.ic_w_moon
    2, 3 -> R.drawable.ic_w_cloud
    45, 48 -> R.drawable.ic_w_fog
    in 51..67, in 80..82 -> R.drawable.ic_w_rain
    in 71..77, 85, 86 -> R.drawable.ic_w_snow
    in 95..99 -> R.drawable.ic_w_storm
    else -> R.drawable.ic_w_cloud
}

fun weatherText(code: Int): String = when (code) {
    0 -> "Céu limpo"; 1 -> "Quase limpo"; 2 -> "Parcialmente nublado"; 3 -> "Nublado"
    45, 48 -> "Neblina"
    in 51..57 -> "Garoa"
    in 61..67 -> "Chuva"
    in 71..77, 85, 86 -> "Neve"
    in 80..82 -> "Pancadas de chuva"
    in 95..99 -> "Tempestade"
    else -> "Nublado"
}

@Composable
fun WeatherUi(cfg: WidgetConfig, c: WeatherContent, pal: WPalette) {
    val ctx = LocalContext.current
    val font = cfg.style.font
    val refresh = actionRunCallback<WeatherRefreshAction>(actionParametersOf(Keys.ID to cfg.id))
    val city = c.city.ifBlank { if (c.useLocation) "Minha localização" else "Escolha a cidade" }
    val m = cfg.size != WSize.P

    Column(GlanceModifier.fillMaxSize().clickable(refresh)) {
        Row(
            GlanceModifier.fillMaxWidth().clickable(actionStartActivity(QuadroActivity.editIntent(ctx, cfg.id))),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            GIcon(R.drawable.ic_w_pindrop, pal.text, 14.dp)
            Spacer(GlanceModifier.width(5.dp))
            QCaps(city, pal.text, 11f, GlanceModifier.defaultWeight())
        }
        if (c.temp == null) {
            Spacer(GlanceModifier.defaultWeight())
            GIcon(R.drawable.ic_w_cloud, pal.text, 32.dp)
            Spacer(GlanceModifier.height(6.dp))
            QText("Toque para atualizar o tempo", 13f, pal.sub, font, maxLines = 2)
            Spacer(GlanceModifier.defaultWeight())
            return@Column
        }
        Spacer(GlanceModifier.defaultWeight())
        val low = LocalSize.current.height < 150.dp
        if (!m && low) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                GIcon(weatherIcon(c.code, c.isDay), pal.text, 28.dp)
                Spacer(GlanceModifier.width(6.dp))
                QText("${c.temp}°", 34f, pal.hero, font, weight = FontWeight.Bold)
            }
            QText(weatherText(c.code), 12f, pal.text, font, weight = FontWeight.Bold, maxLines = 1)
        } else if (!m) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                GIcon(weatherIcon(c.code, c.isDay), pal.text, 34.dp)
                Spacer(GlanceModifier.width(8.dp))
                QText("${c.temp}°", 44f, pal.hero, font, weight = FontWeight.Bold)
            }
            Spacer(GlanceModifier.height(4.dp))
            QText(weatherText(c.code), 13f, pal.text, font, weight = FontWeight.Bold, maxLines = 1)
            QText("máx ${c.high ?: "-"}° · mín ${c.low ?: "-"}°" + (c.rain?.let { " · $it%" } ?: ""), 12f, pal.sub, font, maxLines = 1)
        } else {
            Row(GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.Bottom) {
                Column(GlanceModifier.defaultWeight()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        GIcon(weatherIcon(c.code, c.isDay), pal.text, 38.dp)
                        Spacer(GlanceModifier.width(10.dp))
                        QText("${c.temp}°", 54f, pal.hero, font, weight = FontWeight.Bold)
                    }
                    Spacer(GlanceModifier.height(2.dp))
                    QText(weatherText(c.code), 14f, pal.text, font, weight = FontWeight.Bold, maxLines = 1)
                    QText("máx ${c.high ?: "-"}° · mín ${c.low ?: "-"}°" + (c.rain?.let { " · chuva $it%" } ?: ""), 12f, pal.sub, font, maxLines = 1)
                }
                Row {
                    c.days.take(3).forEachIndexed { i, d ->
                        val date = runCatching { LocalDate.parse(d.date) }.getOrNull()
                        Column(GlanceModifier.width(50.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                            QCaps(date?.dayOfWeek?.getDisplayName(TextStyle.SHORT, PT)?.trimEnd('.') ?: "", pal.sub, 10f)
                            Spacer(GlanceModifier.height(4.dp))
                            GIcon(weatherIcon(d.code, true), pal.text, 22.dp)
                            Spacer(GlanceModifier.height(4.dp))
                            QText("${d.max}°", 14f, pal.text, font, weight = FontWeight.Bold)
                            QText("${d.min}°", 12f, pal.sub, font)
                        }
                    }
                }
            }
        }
    }
}
