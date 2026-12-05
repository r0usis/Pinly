package com.example.widgetsapp.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.widgetsapp.model.FontChoice

@Composable
fun SectionLabel(text: String, modifier: Modifier = Modifier) = Text(
    text.uppercase(), modifier = modifier,
    fontFamily = Jakarta, fontWeight = FontWeight.Bold, fontSize = 11.sp, letterSpacing = 1.1.sp,
    color = MaterialTheme.colorScheme.onSurfaceVariant,
)

@Composable
fun QChip(label: String, selected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val c = MaterialTheme.colorScheme
    Box(
        modifier
            .clip(CircleShape)
            .background(if (selected) c.primary else Color.Transparent)
            .border(1.dp, if (selected) c.primary else c.outline, CircleShape)
            .clickable(onClick = onClick)
            .height(36.dp).padding(horizontal = 14.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(label, color = if (selected) c.onPrimary else c.onSurface, fontSize = 13.sp, fontWeight = FontWeight.Bold, maxLines = 1)
    }
}

@Composable
fun QSegmented(options: List<String>, selected: Int, onSelect: (Int) -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true) {
    val c = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(12.dp)
    Row(
        modifier
            .alpha(if (enabled) 1f else 0.45f)
            .clip(shape)
            .border(1.5.dp, c.outline, shape),
    ) {
        options.forEachIndexed { i, label ->
            Box(
                Modifier
                    .weight(1f)
                    .background(if (i == selected) c.primary else Color.Transparent)
                    .clickable(enabled = enabled) { onSelect(i) }
                    .padding(vertical = 8.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(label, color = if (i == selected) c.onPrimary else c.onSurface, fontSize = 14.sp, fontWeight = FontWeight.Medium, maxLines = 1)
            }
        }
    }
}

@Composable
fun QTabs(tabs: List<String>, selected: Int, onSelect: (Int) -> Unit, modifier: Modifier = Modifier) {
    val c = MaterialTheme.colorScheme
    Row(modifier.fillMaxWidth().drawBehind {
        drawLine(c.outlineVariant, Offset(0f, size.height), Offset(size.width, size.height), 1.5.dp.toPx())
    }) {
        tabs.forEachIndexed { i, t ->
            Box(
                Modifier.clickable { onSelect(i) }.padding(end = 22.dp, top = 8.dp)
                    .drawBehind {
                        if (i == selected) drawLine(c.secondary, Offset(0f, size.height), Offset(size.width - 22.dp.toPx(), size.height), 3.dp.toPx())
                    }
                    .padding(bottom = 8.dp),
            ) {
                Text(t, fontSize = 16.sp, fontWeight = if (i == selected) FontWeight.Bold else FontWeight.Normal,
                    color = if (i == selected) c.onSurface else c.onSurfaceVariant)
            }
        }
    }
}

@Composable
fun QSwitchRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit, modifier: Modifier = Modifier, hint: String? = null) {
    val c = MaterialTheme.colorScheme
    Row(modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(label, fontSize = 15.sp, color = c.onSurface)
            if (hint != null) Text(hint, fontSize = 12.sp, color = c.onSurfaceVariant)
        }
        Switch(
            checked = checked, onCheckedChange = onChange,
            colors = SwitchDefaults.colors(checkedTrackColor = c.secondary, checkedThumbColor = Color.White,
                uncheckedTrackColor = c.surfaceVariant, uncheckedBorderColor = c.outline),
        )
    }
}

@Composable
fun QSliderRow(label: String, value: Float, range: ClosedFloatingPointRange<Float>, valueText: String, onChange: (Float) -> Unit, steps: Int = 0) {
    val c = MaterialTheme.colorScheme
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(label, fontSize = 15.sp, color = c.onSurface, modifier = Modifier.padding(end = 12.dp).size(width = 96.dp, height = 24.dp))
        Slider(
            value = value, onValueChange = onChange, valueRange = range, steps = steps, modifier = Modifier.weight(1f),
            colors = SliderDefaults.colors(thumbColor = c.secondary, activeTrackColor = c.secondary, inactiveTrackColor = c.outlineVariant),
        )
        Text(valueText, fontFamily = FontFamily.Monospace, fontSize = 13.sp, color = c.onSurfaceVariant,
            modifier = Modifier.padding(start = 8.dp).size(width = 44.dp, height = 20.dp), textAlign = TextAlign.End)
    }
}

/** Campo de texto simples: borda de 1.5dp ou apenas sublinhado. */
@Composable
fun QTextField(
    value: String,
    onChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    hint: String = "",
    underline: Boolean = false,
    textStyle: TextStyle = TextStyle(fontSize = 15.sp),
    minHeight: Dp = 0.dp,
    singleLine: Boolean = true,
    keyboardOptions: KeyboardOptions = KeyboardOptions(imeAction = if (singleLine) ImeAction.Done else ImeAction.Default),
) {
    val c = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(14.dp)
    val deco = if (underline) Modifier.drawBehind {
        drawLine(c.outline, Offset(0f, size.height), Offset(size.width, size.height), 1.5.dp.toPx())
    }.padding(vertical = 6.dp) else Modifier.border(1.5.dp, c.outline, shape).padding(horizontal = 12.dp, vertical = 10.dp)
    BasicTextField(
        value = value, onValueChange = onChange, singleLine = singleLine,
        textStyle = textStyle.copy(color = c.onSurface),
        cursorBrush = SolidColor(c.secondary),
        keyboardOptions = keyboardOptions,
        modifier = modifier.fillMaxWidth().then(deco).heightIn(min = minHeight),
        decorationBox = { inner ->
            Box(contentAlignment = if (singleLine) Alignment.CenterStart else Alignment.TopStart) {
                if (value.isEmpty()) Text(hint, style = textStyle, color = c.onSurfaceVariant.copy(alpha = 0.7f))
                inner()
            }
        },
    )
}

@Composable
fun QButton(label: String, onClick: () -> Unit, modifier: Modifier = Modifier, primary: Boolean = true, enabled: Boolean = true) {
    val c = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(25.dp)
    Box(
        modifier.alpha(if (enabled) 1f else 0.5f).height(50.dp).clip(shape)
            .background(if (primary) c.primary else Color.Transparent)
            .then(if (primary) Modifier else Modifier.border(1.5.dp, c.outline, shape))
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(label, color = if (primary) c.onPrimary else c.onSurface, fontSize = 15.sp, fontWeight = FontWeight.Bold)
    }
}

/** Linha de configuração: rótulo, valor em cinza e ›. */
@Composable
fun QRow(label: String, value: String? = null, onClick: (() -> Unit)? = null, trailing: (@Composable () -> Unit)? = null) {
    val c = MaterialTheme.colorScheme
    Row(
        Modifier.fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .drawBehind { drawLine(c.outlineVariant, Offset(0f, size.height), Offset(size.width, size.height), 1.5.dp.toPx()) }
            .padding(vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, fontSize = 16.sp, color = c.onSurface, modifier = Modifier.weight(1f))
        if (value != null) Text(value, fontSize = 15.sp, color = c.onSurfaceVariant)
        if (trailing != null) trailing()
        else if (onClick != null) Text("  ›", fontSize = 18.sp, color = c.onSurfaceVariant)
    }
}

@Composable
fun Swatch(color: Color, selected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val c = MaterialTheme.colorScheme
    Box(
        modifier.size(40.dp).clip(CircleShape).clickable(onClick = onClick)
            .then(if (selected) Modifier.border(2.dp, c.secondary, CircleShape) else Modifier)
            .padding(3.dp),
    ) {
        Box(Modifier.fillMaxSize().clip(CircleShape).background(color).border(1.dp, c.outline, CircleShape))
    }
}

fun FontChoice.composeFamily(): FontFamily = when (this) {
    FontChoice.HANDWRITTEN -> FontFamily.Cursive
    FontChoice.MONO -> FontFamily.Monospace
    FontChoice.SERIF_ITALIC -> FontFamily.Serif
    FontChoice.SANS_HEAVY -> FontFamily.SansSerif
}

fun FontChoice.composeStyle() = if (this == FontChoice.SERIF_ITALIC) FontStyle.Italic else FontStyle.Normal
fun FontChoice.composeWeight() = if (this == FontChoice.SANS_HEAVY) FontWeight.Bold else FontWeight.Medium

/** Papel de parede de mentira: padrão hachurado, como no wireframe. */
@Composable
fun HatchBackground(modifier: Modifier = Modifier) {
    val c = MaterialTheme.colorScheme
    Canvas(modifier.background(c.surfaceVariant)) {
        val step = 14.dp.toPx()
        var x = -size.height
        while (x < size.width) {
            drawLine(c.outline.copy(alpha = 0.45f), Offset(x, size.height), Offset(x + size.height, 0f), 1.dp.toPx())
            x += step
        }
    }
}

fun Modifier.dashedBorder(color: Color, radius: Dp, width: Dp = 1.5.dp) = drawBehind {
    drawRoundRect(
        color, cornerRadius = CornerRadius(radius.toPx()),
        style = Stroke(width.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f))),
    )
}
