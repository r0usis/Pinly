package com.example.widgetsapp.ui

import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.widgetsapp.data.PhotoStore
import com.example.widgetsapp.model.AppSettings
import com.example.widgetsapp.model.BgKind
import com.example.widgetsapp.model.FontChoice
import com.example.widgetsapp.model.StyleConfig
import com.example.widgetsapp.model.ThemeColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

fun Color.toLongArgb(): Long = toArgb().toLong() and 0xFFFFFFFFL

/** Cinco temas do wireframe; com Material You ligado derivam das cores dinâmicas do sistema. */
@Composable
fun themeSwatches(settings: AppSettings): List<Long> {
    val ctx = LocalContext.current
    val dark = settings.themeMode == com.example.widgetsapp.model.ThemeMode.DARK
    if (settings.materialYou && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        val s = if (dark) androidx.compose.material3.dynamicDarkColorScheme(ctx) else androidx.compose.material3.dynamicLightColorScheme(ctx)
        return listOf(s.surface, s.onSurface, s.tertiaryContainer, s.secondaryContainer, s.primary).map { it.toLongArgb() }
    }
    return listOf(ThemeColors.WHITE, ThemeColors.PAPER, ThemeColors.PRIMARY, ThemeColors.DEEP, ThemeColors.ACCENT, ThemeColors.SAGE, ThemeColors.INK)
}

@Composable
fun ColorRow(selected: Long, colors: List<Long>, onPick: (Long) -> Unit) {
    var custom by remember { mutableStateOf(false) }
    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
        colors.forEach { Swatch(Color(it), selected == it, { onPick(it) }) }
        val isCustom = selected !in colors
        Box(
            Modifier.size(40.dp).clip(CircleShape).clickable { custom = true }.padding(3.dp)
                .then(if (isCustom) Modifier.border(2.dp, MaterialTheme.colorScheme.secondary, CircleShape).padding(3.dp) else Modifier),
            contentAlignment = Alignment.Center,
        ) {
            Box(
                Modifier.fillMaxWidth().height(34.dp).clip(CircleShape)
                    .background(if (isCustom) Color(selected) else Color.Transparent)
                    .dashedBorder(MaterialTheme.colorScheme.outline, 17.dp),
                contentAlignment = Alignment.Center,
            ) { if (!isCustom) Text("+", fontSize = 18.sp, color = MaterialTheme.colorScheme.onSurfaceVariant) }
        }
    }
    if (custom) CustomColorDialog(Color(selected), { custom = false }) { onPick(it.toLongArgb()); custom = false }
}

@Composable
fun CustomColorDialog(initial: Color, onDismiss: () -> Unit, onPick: (Color) -> Unit) {
    var r by remember { mutableStateOf(initial.red) }
    var g by remember { mutableStateOf(initial.green) }
    var b by remember { mutableStateOf(initial.blue) }
    val c = MaterialTheme.colorScheme
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Cor personalizada") },
        text = {
            Column {
                Box(Modifier.fillMaxWidth().height(48.dp).clip(RoundedCornerShape(12.dp)).background(Color(r, g, b)).border(1.5.dp, c.outline, RoundedCornerShape(12.dp)))
                listOf("R" to (r to { v: Float -> r = v }), "G" to (g to { v: Float -> g = v }), "B" to (b to { v: Float -> b = v })).forEach { (n, p) ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(n, Modifier.size(24.dp, 20.dp))
                        Slider(p.first, p.second, colors = SliderDefaults.colors(thumbColor = c.secondary, activeTrackColor = c.secondary))
                    }
                }
            }
        },
        confirmButton = { TextButton({ onPick(Color(r, g, b)) }) { Text("Usar") } },
        dismissButton = { TextButton(onDismiss) { Text("Cancelar") } },
    )
}

@Composable
fun FontTiles(selected: FontChoice, onPick: (FontChoice) -> Unit) {
    val c = MaterialTheme.colorScheme
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        FontChoice.entries.forEach { f ->
            val on = f == selected
            Column(
                Modifier.weight(1f).clip(RoundedCornerShape(12.dp))
                    .border(if (on) 2.dp else 1.5.dp, if (on) c.primary else c.outline, RoundedCornerShape(12.dp))
                    .clickable { onPick(f) }.padding(vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text("Aa", style = TextStyle(fontSize = 24.sp, fontFamily = f.composeFamily(), fontStyle = f.composeStyle(), fontWeight = f.composeWeight()), color = c.onSurface)
                Text(f.label, fontSize = 11.sp, color = c.onSurfaceVariant, maxLines = 1)
            }
        }
    }
}

@Composable
fun StylePanel(style: StyleConfig, settings: AppSettings, onChange: (StyleConfig) -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val swatches = themeSwatches(settings)
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) scope.launch {
            val path = withContext(Dispatchers.IO) { PhotoStore.importUri(ctx, uri) }
            if (path != null) onChange(style.copy(bgKind = BgKind.PHOTO, photoPath = path))
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        SectionLabel("Tema")
        ColorRow(style.bgColor, swatches) { onChange(style.copy(bgColor = it, bgKind = if (style.bgKind == BgKind.PHOTO) BgKind.COLOR else style.bgKind)) }

        SectionLabel("Fonte")
        FontTiles(style.font) { onChange(style.copy(font = it)) }

        SectionLabel("Fundo")
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            BgKind.entries.forEach { k ->
                QChip(k.label, style.bgKind == k, {
                    if (k == BgKind.PHOTO && style.photoPath == null) picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    else onChange(style.copy(bgKind = k))
                })
            }
        }
        when (style.bgKind) {
            BgKind.GRADIENT -> {
                SectionLabel("Segunda cor")
                ColorRow(style.gradientColor, swatches) { onChange(style.copy(gradientColor = it)) }
                QSliderRow("Ângulo", style.gradientAngle.toFloat(), 0f..360f, "${style.gradientAngle}°", { onChange(style.copy(gradientAngle = it.toInt())) })
            }
            BgKind.PHOTO -> QButton("Trocar foto", { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }, Modifier.fillMaxWidth(), primary = false)
            BgKind.COLOR -> {}
        }

        QSliderRow("Cantos", style.cornerRadius.toFloat(), 0f..32f, "${style.cornerRadius}", { onChange(style.copy(cornerRadius = it.toInt())) })
        QSliderRow("Transparência", style.transparency.toFloat(), 0f..100f, "${style.transparency}%", { onChange(style.copy(transparency = it.toInt())) })
        QSwitchRow("Borda", style.border, { onChange(style.copy(border = it)) })
    }
}
