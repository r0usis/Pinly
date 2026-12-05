package com.example.widgetsapp.widget

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.glance.text.FontFamily
import androidx.glance.text.FontStyle
import androidx.glance.text.FontWeight
import com.example.widgetsapp.data.PhotoStore
import com.example.widgetsapp.data.Repository
import com.example.widgetsapp.model.BgKind
import com.example.widgetsapp.model.FontChoice
import com.example.widgetsapp.model.PhotoContent
import com.example.widgetsapp.model.WaterContent
import com.example.widgetsapp.model.StyleConfig
import com.example.widgetsapp.ui.Tk
import com.example.widgetsapp.model.WeekStart
import com.example.widgetsapp.model.WidgetConfig
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.sin

/** Tudo que o desenho do widget precisa além da configuração (relógio, foto, eventos…), carregado antes de compor. */
data class RenderEnv(
    val nowMillis: Long = System.currentTimeMillis(),
    val weekStart: WeekStart = WeekStart.SUNDAY,
    val bgPhoto: Bitmap? = null,
    val eventDays: Set<Int> = emptySet(),
    val cal: com.example.widgetsapp.data.CalendarData? = null,
) {
    companion object {
        suspend fun load(context: Context, cfg: WidgetConfig): RenderEnv {
            val settings = Repository.get(context).settingsNow()
            val photo = when {
                cfg.content is PhotoContent -> {
                    val pc = cfg.content
                    PhotoStore.load(pc.photos.getOrNull(pc.index.coerceIn(0, (pc.photos.size - 1).coerceAtLeast(0))))
                }
                cfg.style.bgKind == BgKind.PHOTO -> PhotoStore.load(cfg.style.photoPath)
                else -> null
            }
            val events = if (cfg.content is com.example.widgetsapp.model.CalendarContent && cfg.content.showEvents) {
                com.example.widgetsapp.data.CalendarEvents.daysWithEvents(context)
            } else emptySet()
            val cal = if (cfg.content is com.example.widgetsapp.model.CalendarContent) com.example.widgetsapp.data.CalendarData.load(context) else null
            return RenderEnv(weekStart = settings.weekStart, bgPhoto = photo, eventDays = events, cal = cal)
        }
    }
}

/**
 * Cores de um widget. `hero` = número/palavra grande; `body` = texto corrido; `check` = caixinhas e destaques de rotina;
 * `border` = contorno do card (só existe nos cards claros).
 */
data class WPalette(
    val text: Color, val sub: Color, val accent: Color, val divider: Color, val dark: Boolean,
    val hero: Color = text, val body: Color = text, val check: Color = accent, val border: Color = divider,
    val cardBg: Color? = null,   // cor lisa do fundo (null com foto/gradiente)
)

fun paletteFor(cfg: WidgetConfig, hasPhoto: Boolean): WPalette = basePalette(cfg, hasPhoto).let { p ->
    if (!hasPhoto && cfg.style.bgKind == BgKind.COLOR) p.copy(cardBg = Color(cfg.style.bgColor)) else p
}

private fun basePalette(cfg: WidgetConfig, hasPhoto: Boolean): WPalette {
    val style = cfg.style
    val plain = !hasPhoto && style.bgKind == BgKind.COLOR
    if (plain) when (style.bgColor) {
        Tk.PRIMARY -> return WPalette(Color.White, Tk.c(Tk.ON_PRIMARY_SOFT), Color.White, Color.White.copy(alpha = 0.25f), true, check = Color.White, border = Color.White.copy(alpha = 0.3f))
        Tk.DEEP -> return WPalette(Color.White, Tk.c(Tk.ON_DEEP_SOFT), Tk.c(Tk.QUOTE_ICON), Color.White.copy(alpha = 0.25f), true, check = Tk.c(Tk.QUOTE_ICON), border = Color.White.copy(alpha = 0.3f))
        Tk.ACCENT -> return WPalette(Color.White, Color.White.copy(alpha = 0.82f), Color.White, Color.White.copy(alpha = 0.3f), true, check = Color.White, border = Color.White.copy(alpha = 0.3f))
        Tk.SOFT -> return WPalette(Tk.c(Tk.SOFT_INK), Tk.c(Tk.SOFT_SUB), Tk.deep, Tk.deep.copy(alpha = 0.18f), false, hero = Tk.deep, body = Tk.c(Tk.SOFT_INK), check = Tk.primary, border = Tk.deep.copy(alpha = 0.2f))
        Tk.WATER_BG -> return WPalette(Tk.c(Tk.WATER_INK), Tk.c(Tk.WATER), Tk.c(Tk.WATER), Tk.c(Tk.WATER_EMPTY), false, hero = Tk.c(Tk.WATER_INK), check = Tk.c(Tk.WATER), border = Tk.c(Tk.WATER_EMPTY))
        Tk.SURFACE -> return WPalette(Tk.ink, Tk.muted, Tk.accent, Tk.border, false, hero = Tk.ink, body = Tk.inkSoft, check = Tk.primary, border = Tk.border)
    }
    val dark = when {
        hasPhoto -> true
        style.bgKind == BgKind.GRADIENT ->
            (Color(style.bgColor).luminance() + Color(style.gradientColor).luminance()) / 2f < 0.5f
        else -> Color(style.bgColor).luminance() < 0.5f
    }
    val text = if (dark) Color.White else Tk.ink
    return WPalette(
        text = text,
        sub = if (dark) Color.White.copy(alpha = 0.78f) else Tk.muted,
        accent = if (dark) Color.White else Tk.accent,
        divider = text.copy(alpha = 0.25f),
        dark = dark,
        body = if (dark) Color.White else Tk.inkSoft,
        check = if (dark) Color.White else Tk.primary,
        border = if (dark) Color.White.copy(alpha = 0.3f) else Tk.border,
    )
}

fun FontChoice.family(): FontFamily = when (this) {
    FontChoice.HANDWRITTEN -> FontFamily.Cursive
    FontChoice.MONO -> FontFamily.Monospace
    FontChoice.SERIF_ITALIC -> FontFamily.Serif
    FontChoice.SANS_HEAVY -> FontFamily.SansSerif
}

fun FontChoice.italic(): FontStyle? = if (this == FontChoice.SERIF_ITALIC) FontStyle.Italic else null

fun FontChoice.heavy(): FontWeight = if (this == FontChoice.SANS_HEAVY) FontWeight.Bold else FontWeight.Medium

object BackgroundPainter {
    private const val MAX_PIXELS = 1_400_000

    fun paint(cfg: WidgetConfig, widthDp: Float, heightDp: Float, density: Float, photo: Bitmap?, pal: WPalette): Bitmap {
        val style = cfg.style
        var scale = density
        val area = widthDp * heightDp * scale * scale
        if (area > MAX_PIXELS) scale *= kotlin.math.sqrt(MAX_PIXELS / area)
        val w = (widthDp * scale).toInt().coerceAtLeast(2)
        val h = (heightDp * scale).toInt().coerceAtLeast(2)

        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val stroke = if (style.border) 1.2f * scale else 0f
        val inset = stroke / 2f
        val rect = RectF(inset, inset, w - inset, h - inset)
        val radius = (style.cornerRadius * scale).coerceAtMost(minOf(rect.width(), rect.height()) / 2f)
        val alpha = ((100 - style.transparency) * 255) / 100

        val fill = Paint(Paint.ANTI_ALIAS_FLAG)
        val usePhoto = (cfg.content is PhotoContent || style.bgKind == BgKind.PHOTO) && photo != null
        when {
            usePhoto -> fill.shader = BitmapShader(photo!!, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP).apply {
                val s = max(w.toFloat() / photo.width, h.toFloat() / photo.height)
                setLocalMatrix(Matrix().apply {
                    setScale(s, s)
                    postTranslate((w - photo.width * s) / 2f, (h - photo.height * s) / 2f)
                })
            }
            style.bgKind == BgKind.GRADIENT -> {
                val rad = Math.toRadians(style.gradientAngle.toDouble())
                val dx = cos(rad).toFloat()
                val dy = sin(rad).toFloat()
                val half = abs(w / 2f * dx) + abs(h / 2f * dy)
                fill.shader = LinearGradient(
                    w / 2f - dx * half, h / 2f - dy * half, w / 2f + dx * half, h / 2f + dy * half,
                    style.bgColor.toInt(), style.gradientColor.toInt(), Shader.TileMode.CLAMP,
                )
            }
            else -> fill.color = style.bgColor.toInt()
        }
        fill.alpha = alpha
        canvas.drawRoundRect(rect, radius, radius, fill)

        if (usePhoto) {
            val caption = (cfg.content as? PhotoContent)?.let { it.caption.isNotBlank() || it.album.isNotBlank() } == true
            val isPhotoWidget = cfg.content is PhotoContent
            if (!isPhotoWidget || caption) {
                // foto como fundo de outro widget: véu leve em tudo; widget de foto: degradê escuro só na base, sob a legenda
                val scrim = Paint(Paint.ANTI_ALIAS_FLAG)
                if (isPhotoWidget) {
                    scrim.shader = LinearGradient(0f, h * 0.45f, 0f, h.toFloat(), 0x00000000, android.graphics.Color.argb((alpha * 0.7f).toInt(), 0, 0, 0), Shader.TileMode.CLAMP)
                } else {
                    scrim.color = android.graphics.Color.BLACK; scrim.alpha = (alpha * 0.32f).toInt()
                }
                canvas.drawRoundRect(rect, radius, radius, scrim)
            }
        }
        if (style.border) {
            val bc = pal.border
            val line = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                this.style = Paint.Style.STROKE
                strokeWidth = stroke
                color = android.graphics.Color.argb((bc.alpha * 255).toInt(), (bc.red * 255).toInt(), (bc.green * 255).toInt(), (bc.blue * 255).toInt())
            }
            canvas.drawRoundRect(rect, radius, radius, line)
        }
        return bmp
    }

    /** Nível de água com duas ondas sobrepostas, recortado pelo mesmo retângulo arredondado do widget. */
    private fun drawWater(canvas: Canvas, rect: RectF, radius: Float, level: Float, scale: Float) {
        val top = rect.bottom - rect.height() * level
        val amp = 3f * scale
        val layer = canvas.saveLayer(null, null)
        listOf(0x66 to 0f, 0x99 to 1.7f).forEach { (alpha, phase) ->
            val wave = android.graphics.Path().apply {
                moveTo(rect.left, rect.bottom)
                lineTo(rect.left, top)
                var x = rect.left
                while (x <= rect.right) {
                    lineTo(x, top + amp * kotlin.math.sin((x - rect.left) / rect.width() * 2f * Math.PI.toFloat() * 1.5f + phase))
                    x += 4f
                }
                lineTo(rect.right, rect.bottom)
                close()
            }
            canvas.drawPath(wave, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = android.graphics.Color.argb(alpha, 0x3B, 0x9B, 0xE0) })
        }
        val mask = Paint(Paint.ANTI_ALIAS_FLAG).apply { xfermode = android.graphics.PorterDuffXfermode(android.graphics.PorterDuff.Mode.DST_IN) }
        canvas.drawRoundRect(rect, radius, radius, mask)
        canvas.restoreToCount(layer)
    }
}
