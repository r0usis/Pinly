@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.example.widgetsapp.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.widgetsapp.model.CountUnit
import com.example.widgetsapp.model.CountdownContent
import com.example.widgetsapp.model.NoteAlign
import com.example.widgetsapp.model.NoteContent
import com.example.widgetsapp.model.OnZero
import com.example.widgetsapp.model.WidgetConfig
import com.example.widgetsapp.model.WidgetType
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Locale

private val dateFmt = DateTimeFormatter.ofPattern("d 'de' MMM 'de' yyyy", Locale("pt", "BR"))

@Composable
fun ContentPanel(cfg: WidgetConfig, settings: com.example.widgetsapp.model.AppSettings, onChange: (WidgetConfig) -> Unit) {
    when (val c = cfg.content) {
        is CountdownContent -> CountdownPanel(c) { onChange(cfg.copy(content = it)) }
        is NoteContent -> NotePanel(c) { onChange(cfg.copy(content = it)) }
        else -> MorePanels(cfg, settings, onChange)
    }
}

@Composable
private fun PickButton(text: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val c = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(14.dp)
    Box(
        modifier.clip(shape).border(1.5.dp, c.outline, shape).clickable(onClick = onClick).padding(horizontal = 14.dp, vertical = 11.dp),
        contentAlignment = Alignment.CenterStart,
    ) { Text(text, fontSize = 15.sp, color = c.onSurface) }
}

@Composable
fun DateDialog(initial: LocalDate, onDismiss: () -> Unit, onPick: (LocalDate) -> Unit) {
    val state = rememberDatePickerState(initialSelectedDateMillis = initial.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli())
    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton({
                state.selectedDateMillis?.let { onPick(Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate()) }
            }) { Text("OK") }
        },
        dismissButton = { TextButton(onDismiss) { Text("Cancelar") } },
    ) { DatePicker(state) }
}

@Composable
fun TimeDialog(initial: LocalTime, onDismiss: () -> Unit, onPick: (LocalTime) -> Unit) {
    val state = rememberTimePickerState(initial.hour, initial.minute, is24Hour = true)
    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = { TextButton({ onPick(LocalTime.of(state.hour, state.minute)) }) { Text("OK") } },
        dismissButton = { TextButton(onDismiss) { Text("Cancelar") } },
        text = { TimePicker(state) },
    )
}

@Composable
fun CountdownPanel(c: CountdownContent, onChange: (CountdownContent) -> Unit) {
    val zone = ZoneId.systemDefault()
    val target = Instant.ofEpochMilli(c.targetMillis).atZone(zone)
    val start = c.startMillis?.let { Instant.ofEpochMilli(it).atZone(zone) }
    var dialog by remember { mutableIntStateOf(0) } // 1 data alvo · 2 hora alvo · 3 data inicial

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        SectionLabel("Título")
        QTextField(c.title, { onChange(c.copy(title = it)) }, hint = "Meu evento")

        SectionLabel("Data e hora alvo")
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            PickButton(target.toLocalDate().format(dateFmt), Modifier.weight(1f)) { dialog = 1 }
            PickButton(target.toLocalTime().format(DateTimeFormatter.ofPattern("HH:mm")), Modifier.width(96.dp)) { dialog = 2 }
        }

        SectionLabel("Unidade")
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            CountUnit.entries.forEach { QChip(it.label, c.unit == it, { onChange(c.copy(unit = it)) }) }
        }

        SectionLabel("Mostrar progresso desde…")
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            PickButton(start?.toLocalDate()?.format(dateFmt) ?: "Sem barra de progresso", Modifier.weight(1f)) { dialog = 3 }
            if (start != null) QChip("limpar", false, { onChange(c.copy(startMillis = null)) })
        }
        if (start != null) {
            SectionLabel("Nome do desafio no calendário")
            QTextField(c.challengeName, { onChange(c.copy(challengeName = it)) }, hint = "ex.: sem refri")
        }

        SectionLabel("Ao zerar")
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OnZero.entries.forEach { QChip(it.label, c.onZero == it, { onChange(c.copy(onZero = it)) }) }
        }

        SectionLabel("Compartilhar")
        val shareCtx = androidx.compose.ui.platform.LocalContext.current
        QButton("Gerar imagem para compartilhar", onClick = { ShareImage.share(shareCtx, c) }, modifier = Modifier.fillMaxWidth())
    }

    when (dialog) {
        1 -> DateDialog(target.toLocalDate(), { dialog = 0 }) {
            onChange(c.copy(targetMillis = it.atTime(target.toLocalTime()).atZone(zone).toInstant().toEpochMilli())); dialog = 0
        }
        2 -> TimeDialog(target.toLocalTime(), { dialog = 0 }) {
            onChange(c.copy(targetMillis = target.toLocalDate().atTime(it).atZone(zone).toInstant().toEpochMilli())); dialog = 0
        }
        3 -> DateDialog((start?.toLocalDate() ?: LocalDate.now()), { dialog = 0 }) {
            onChange(c.copy(startMillis = it.atStartOfDay(zone).toInstant().toEpochMilli())); dialog = 0
        }
    }
}

@Composable
private fun ToolButton(label: String, active: Boolean, modifier: Modifier = Modifier, style: TextStyle = TextStyle(fontSize = 16.sp, fontWeight = FontWeight.Bold), onClick: () -> Unit) {
    val c = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(10.dp)
    Box(
        modifier.size(height = 40.dp, width = 40.dp).clip(shape)
            .background(if (active) c.primary else androidx.compose.ui.graphics.Color.Transparent)
            .border(1.5.dp, if (active) c.primary else c.outline, shape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { Text(label, style = style, color = if (active) c.onPrimary else c.onSurface) }
}

@Composable
fun NotePanel(c: NoteContent, onChange: (NoteContent) -> Unit) {
    val cc = MaterialTheme.colorScheme
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        QTextField(
            c.title, { onChange(c.copy(title = it)) }, hint = "Título", underline = true,
            textStyle = TextStyle(fontSize = 22.sp, fontWeight = FontWeight.Bold),
        )
        QTextField(
            c.body, { onChange(c.copy(body = it)) }, hint = "Escreva sua nota…", singleLine = false, minHeight = 90.dp,
            textStyle = TextStyle(fontSize = 15.sp),
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            ToolButton("B", c.bold) { onChange(c.copy(bold = !c.bold)) }
            ToolButton("I", c.italic, style = TextStyle(fontSize = 16.sp, fontStyle = androidx.compose.ui.text.font.FontStyle.Italic, fontWeight = FontWeight.Bold)) { onChange(c.copy(italic = !c.italic)) }
            ToolButton("☑", c.checklist) { onChange(c.copy(checklist = !c.checklist)) }
            ToolButton(
                when (c.align) { NoteAlign.START -> "≡"; NoteAlign.CENTER -> "☰"; NoteAlign.END -> "⫸" },
                false,
            ) { onChange(c.copy(align = NoteAlign.entries[(c.align.ordinal + 1) % NoteAlign.entries.size])) }
            Box(Modifier.weight(1f))
            QChip("tamanho auto", c.autoSize, { onChange(c.copy(autoSize = !c.autoSize)) })
        }
        QSwitchRow("Toque no widget abre a nota", c.tapOpens, { onChange(c.copy(tapOpens = it)) })
        SectionLabel("Aparece no calendário em")
        var dateDialog by remember { mutableStateOf(false) }
        val noteDate = runCatching { LocalDate.parse(c.date) }.getOrNull()
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            PickButton(noteDate?.format(dateFmt) ?: "Sem data", Modifier.weight(1f)) { dateDialog = true }
            if (noteDate != null) QChip("limpar", false, { onChange(c.copy(date = null)) })
        }
        if (dateDialog) DateDialog(noteDate ?: LocalDate.now(), { dateDialog = false }) { onChange(c.copy(date = it.toString())); dateDialog = false }
    }
}
