package com.example.widgetsapp.widget

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import androidx.annotation.DrawableRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.glance.ColorFilter
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.appwidget.cornerRadius
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.size
import androidx.glance.text.FontWeight
import androidx.glance.unit.ColorProvider
import com.example.widgetsapp.model.FontChoice
import com.example.widgetsapp.model.WidgetConfig
import com.example.widgetsapp.ui.Tk

/** Ícone de traço (res/drawable/ic_w_*) pintado na cor pedida. */
@Composable
fun GIcon(@DrawableRes res: Int, tint: Color, size: Dp, modifier: GlanceModifier = GlanceModifier) =
    Image(ImageProvider(res), contentDescription = null, modifier = modifier.size(size), colorFilter = ColorFilter.tint(ColorProvider(tint)))

/** Fundo dos círculos de ícone: rosa-claro nos cards claros, branco translúcido nos escuros. */
fun badgeBg(pal: WPalette): Color = if (pal.dark) Color.White.copy(alpha = 0.16f) else Tk.soft

@Composable
fun IconBadge(@DrawableRes res: Int, tint: Color, bg: Color, box: Dp = 44.dp, icon: Dp = 20.dp, modifier: GlanceModifier = GlanceModifier) =
    Box(modifier.size(box).cornerRadius(box / 2).background(bg), contentAlignment = Alignment.Center) { GIcon(res, tint, icon) }

/** Rótulo de seção: caixa alta, negrito, pequeno ("CONTAGEM · G"). */
@Composable
fun QCaps(text: String, color: Color, size: Float = 10f, modifier: GlanceModifier = GlanceModifier) =
    QText(text.uppercase(), size, color, FontChoice.SANS_HEAVY, modifier, weight = FontWeight.Bold, maxLines = 1)

/** Rótulo do tipo ("CONTAGEM"); o tamanho (P/M/G) não aparece no widget. */
fun WidgetConfig.caption(): String = type.tileLabel

/** Imagens desenhadas à mão (Glance não faz arcos nem usa a fonte do app). */
object Painters {
    fun jakarta(context: android.content.Context, weight: Int): Typeface =
        runCatching {
            Typeface.Builder(context.assets, "fonts/plus_jakarta_sans.ttf")
                .setFontVariationSettings("'wght' $weight").build()
        }.getOrNull() ?: Typeface.DEFAULT_BOLD

    /** Anel de progresso com texto no centro (Pomodoro). */
    fun ring(context: android.content.Context, sizeDp: Float, progress: Float, track: Color, arc: Color, label: String, labelColor: Color): Bitmap {
        val d = context.resources.displayMetrics.density
        val px = (sizeDp * d).toInt().coerceAtLeast(8)
        val bmp = Bitmap.createBitmap(px, px, Bitmap.Config.ARGB_8888)
        val cv = Canvas(bmp)
        val stroke = px * 8f / 84f
        val r = RectF(stroke / 2, stroke / 2, px - stroke / 2, px - stroke / 2)
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = stroke; strokeCap = Paint.Cap.ROUND }
        p.color = track.toArgb2(); cv.drawArc(r, 0f, 360f, false, p)
        if (progress > 0.005f) { p.color = arc.toArgb2(); cv.drawArc(r, -90f, 360f * progress.coerceIn(0f, 1f), false, p) }
        val t = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = labelColor.toArgb2(); textSize = px * 0.17f; textAlign = Paint.Align.CENTER; typeface = jakarta(context, 700)
        }
        cv.drawText(label, px / 2f, px / 2f + t.textSize * 0.35f, t)
        return bmp
    }
}

fun Color.toArgb2(): Int = android.graphics.Color.argb((alpha * 255).toInt(), (red * 255).toInt(), (green * 255).toInt(), (blue * 255).toInt())
