package com.example.widgetsapp.widget

import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import androidx.glance.GlanceModifier
import androidx.glance.LocalSize
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Row
import androidx.glance.layout.width
import androidx.glance.layout.Column
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.text.FontWeight
import androidx.glance.text.TextAlign
import com.example.widgetsapp.model.NoteAlign
import com.example.widgetsapp.model.NoteContent
import com.example.widgetsapp.model.WSize
import com.example.widgetsapp.model.WidgetConfig
import kotlin.math.ceil

/** Maior tamanho de fonte (10–32sp) cujo texto estimado ainda cabe na área. */
fun autoFontSize(text: String, widthDp: Float, heightDp: Float): Float {
    var size = 32f
    while (size > 10f) {
        val perLine = (widthDp / (size * 0.55f)).coerceAtLeast(1f)
        val lines = text.split("\n").sumOf { ceil(it.length.coerceAtLeast(1) / perLine).toInt() }
        if (lines * size * 1.3f <= heightDp) return size
        size -= 1f
    }
    return 10f
}

@Composable
fun NoteUi(cfg: WidgetConfig, c: NoteContent, pal: WPalette) {
    val font = cfg.style.font
    val pad = if (cfg.size == WSize.P) 14f else 16f
    val big = cfg.size != WSize.P
    val titleSize = when (cfg.size) { WSize.P -> 15f; WSize.M -> 18f; WSize.G -> 20f }
    val hasTitle = c.title.isNotBlank()
    val body = if (c.checklist) c.body.lines().filter { it.isNotBlank() }.joinToString("\n") { "☐  $it" } else c.body

    val size = LocalSize.current
    val headerH = if (big) 32f + 18f else if (hasTitle) titleSize * 1.3f + 11f else 0f
    val availW = size.width.value - pad * 2
    val availH = size.height.value - pad * 2 - headerH
    val baseSize = when (cfg.size) { WSize.P -> 12f; WSize.M -> 15f; WSize.G -> 16f }
    val bodySize = if (c.autoSize) autoFontSize(body, availW, availH) else baseSize
    val maxLines = (availH / (bodySize * 1.35f)).toInt().coerceAtLeast(1)
    val align = when (c.align) { NoteAlign.START -> TextAlign.Start; NoteAlign.CENTER -> TextAlign.Center; NoteAlign.END -> TextAlign.End }

    Column(modifier = GlanceModifier.fillMaxSize()) {
        if (big) {
            Row(GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                IconBadge(com.example.widgetsapp.R.drawable.ic_w_pin, pal.accent, badgeBg(pal), box = 32.dp, icon = 16.dp)
                Spacer(GlanceModifier.width(10.dp))
                QText(c.title.ifBlank { "Nota" }, titleSize, pal.text, font, GlanceModifier.defaultWeight(), FontWeight.Bold, maxLines = 1)
            }
            Spacer(GlanceModifier.height(8.dp))
            Box(GlanceModifier.fillMaxWidth().height(1.dp).background(pal.divider)) {}
            Spacer(GlanceModifier.height(8.dp))
        } else if (hasTitle) {
            QText(c.title, titleSize, pal.text, font, GlanceModifier.fillMaxWidth(), FontWeight.Bold, maxLines = 1, align = align)
            Spacer(GlanceModifier.height(4.dp))
            Box(GlanceModifier.fillMaxWidth().height(1.dp).background(pal.divider)) {}
            Spacer(GlanceModifier.height(6.dp))
        }
        QText(
            body, bodySize, pal.body, font, GlanceModifier.fillMaxWidth(),
            weight = if (c.bold) FontWeight.Bold else FontWeight.Normal,
            italic = c.italic, maxLines = maxLines, align = align,
        )
    }
}
