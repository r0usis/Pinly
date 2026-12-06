package com.example.widgetsapp.ui

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.core.content.FileProvider
import com.example.widgetsapp.model.CountdownContent
import com.example.widgetsapp.widget.Painters
import java.io.File
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

/** Imagem de compartilhamento (redes sociais) da contagem/desafio: 1080×1350, no visual do app. */
object ShareImage {
    private const val W = 1080
    private const val H = 1350
    private const val DAY = 86_400_000L
    private val fmt = DateTimeFormatter.ofPattern("d MMM yyyy", Locale("pt", "BR"))

    fun render(context: Context, c: CountdownContent, now: Long = System.currentTimeMillis()): Bitmap {
        val bmp = Bitmap.createBitmap(W, H, Bitmap.Config.ARGB_8888)
        val cv = Canvas(bmp)
        val zone = ZoneId.systemDefault()

        cv.drawRect(0f, 0f, W.toFloat(), H.toFloat(), Paint().apply {
            shader = LinearGradient(0f, 0f, W * 0.3f, H.toFloat(), Tk.PRIMARY.toInt(), Tk.DEEP.toInt(), Shader.TileMode.CLAMP)
        })
        // formas suaves de fundo
        val soft = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0x14FFFFFF }
        cv.drawCircle(W * 0.95f, H * 0.08f, 320f, soft)
        cv.drawCircle(W * 0.02f, H * 0.78f, 280f, soft)

        fun tp(weight: Int, size: Float, color: Int, spacing: Float = 0f) =
            TextPaint(Paint.ANTI_ALIAS_FLAG).apply { typeface = Painters.jakarta(context, weight); textSize = size; this.color = color; letterSpacing = spacing }

        val pad = 96f
        val white = 0xFFFFFFFF.toInt()
        val soft2 = Tk.ON_PRIMARY_SOFT.toInt()

        val done = c.targetMillis <= now
        val start = c.startMillis?.takeIf { c.targetMillis > it }
        val total = start?.let { ((c.targetMillis - it) / DAY).toInt().coerceAtLeast(1) }
        val elapsed = start?.let { (((now - it) / DAY).toInt() + 1).coerceIn(1, total ?: 1) }

        // marca
        cv.drawText("PINLY", pad, 150f, tp(800, 40f, soft2, 0.2f))

        // rótulo + título
        val label = when { done -> "CONCLUÍDO"; start != null -> "DESAFIO" else -> "CONTAGEM REGRESSIVA" }
        cv.drawText(label, pad, 330f, tp(700, 38f, soft2, 0.18f))
        val titlePaint = tp(800, 84f, white)
        val title = StaticLayout.Builder.obtain(c.title.ifBlank { "Meu evento" }, 0, c.title.ifBlank { "Meu evento" }.length, titlePaint, (W - 2 * pad).toInt())
            .setMaxLines(3).setEllipsize(android.text.TextUtils.TruncateAt.END).setLineSpacing(0f, 1.05f).setAlignment(Layout.Alignment.ALIGN_NORMAL).build()
        cv.save(); cv.translate(pad, 370f); title.draw(cv); cv.restore()

        // número herói
        val daysLeft = ((c.targetMillis - now) / DAY).toInt().coerceAtLeast(0)
        val hero = when { done -> total?.toString() ?: "Feito!"; else -> daysLeft.toString() }
        val heroSize = if (hero.length <= 3) 380f else if (hero.length <= 5) 280f else 200f
        val heroPaint = tp(800, heroSize, white)
        val baseY = 960f
        cv.drawText(hero, pad - 10f, baseY, heroPaint)
        val heroW = heroPaint.measureText(hero)
        val unit = when { done && total != null -> "dias"; done -> ""; daysLeft == 1 -> "dia"; else -> "dias" }
        if (unit.isNotEmpty()) cv.drawText(unit, pad + heroW + 18f, baseY, tp(800, 72f, white))
        val sub = when {
            done && total != null -> "de ${fmtDate(start!!, zone)} a ${fmtDate(c.targetMillis, zone)}"
            done -> fmtDate(c.targetMillis, zone)
            else -> "até ${fmtDate(c.targetMillis, zone)}"
        }
        cv.drawText(sub, pad, baseY + 70f, tp(600, 44f, soft2))

        // barra de progresso
        if (total != null && elapsed != null) {
            val p = if (done) 1f else (elapsed.toFloat() / total).coerceIn(0f, 1f)
            val top = 1120f
            val r = RectF(pad, top, W - pad, top + 26f)
            cv.drawRoundRect(r, 13f, 13f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0x40FFFFFF })
            cv.drawRoundRect(RectF(pad, top, pad + (W - 2 * pad) * p, top + 26f), 13f, 13f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = white })
            cv.drawText(if (done) "100% do caminho" else "${(p * 100).toInt()}% do caminho", pad, top + 82f, tp(600, 34f, soft2))
            val right = if (done) "$total dias" else "dia $elapsed de $total"
            val rp = tp(600, 34f, soft2)
            cv.drawText(right, W - pad - rp.measureText(right), top + 82f, rp)
        }
        return bmp
    }

    private fun fmtDate(millis: Long, zone: ZoneId) = Instant.ofEpochMilli(millis).atZone(zone).format(fmt)

    /** Gera a imagem e abre o seletor de compartilhamento do Android. */
    fun share(context: Context, c: CountdownContent) {
        val dir = File(context.cacheDir, "shared").apply { mkdirs() }
        val file = File(dir, "pinly-contagem.png")
        render(context, c).also { b -> file.outputStream().use { b.compress(Bitmap.CompressFormat.PNG, 100, it) } }
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.share", file)
        val send = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(send, "Compartilhar").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }
}
