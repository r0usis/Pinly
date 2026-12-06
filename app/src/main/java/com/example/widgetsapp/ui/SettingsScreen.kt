package com.example.widgetsapp.ui

import android.Manifest
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.widgetsapp.data.Repository
import com.example.widgetsapp.model.AppSettings
import com.example.widgetsapp.model.FontChoice
import com.example.widgetsapp.model.ThemeColors
import com.example.widgetsapp.model.ThemeMode
import com.example.widgetsapp.model.WeekStart
import com.example.widgetsapp.widget.Widgets
import com.example.widgetsapp.work.Scheduler
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun <T> ChoiceDialog(title: String, options: List<Pair<String, T>>, onDismiss: () -> Unit, onPick: (T) -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                options.forEach { (label, value) ->
                    Text(label, fontSize = 16.sp, modifier = Modifier.fillMaxWidth().clickable { onPick(value) }.padding(vertical = 12.dp))
                }
            }
        },
        confirmButton = {},
        dismissButton = { TextButton(onDismiss) { Text("Cancelar") } },
    )
}

@Composable
fun SettingsScreen(settings: AppSettings, onBack: () -> Unit, onTutorial: () -> Unit = {}) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val repo = remember { Repository.get(ctx) }
    val c = MaterialTheme.colorScheme
    var dialog by remember { mutableStateOf("") }
    val appVersion = remember { runCatching { ctx.packageManager.getPackageInfo(ctx.packageName, 0).versionName }.getOrNull() ?: "" }

    fun save(next: AppSettings) = scope.launch {
        repo.saveSettings(next)
        Scheduler.applySettings(ctx, next)
        if (next.weekStart != settings.weekStart || next.birthdays != settings.birthdays) Widgets.refreshAll(ctx)
    }

    val notifPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {}
    val calPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok ->
        if (ok) save(settings.copy(phoneCalendar = true))
        else Toast.makeText(ctx, "Sem permissão, o Pinly não consegue ler a agenda", Toast.LENGTH_SHORT).show()
    }
    fun ensureNotifPermission() {
        if (Build.VERSION.SDK_INT >= 33) notifPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
    }

    val exporter = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) scope.launch {
            val ok = withContext(Dispatchers.IO) {
                runCatching { ctx.contentResolver.openOutputStream(uri)?.use { it.write(repo.exportJson().toByteArray()) } }.isSuccess
            }
            Toast.makeText(ctx, if (ok) "Backup salvo" else "Não foi possível salvar o backup", Toast.LENGTH_SHORT).show()
        }
    }
    val importer = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) scope.launch {
            val n = withContext(Dispatchers.IO) {
                runCatching {
                    val json = ctx.contentResolver.openInputStream(uri)!!.use { it.readBytes().decodeToString() }
                    repo.importJson(json)
                }.getOrNull()
            }
            if (n != null) {
                Scheduler.applySettings(ctx, repo.settingsNow())
                Widgets.refreshAll(ctx)
            }
            Toast.makeText(ctx, if (n != null) "Backup restaurado ($n widgets)" else "Arquivo de backup inválido", Toast.LENGTH_LONG).show()
        }
    }

    Column(Modifier.fillMaxSize().background(c.background).statusBarsPadding()) {
        Row(Modifier.padding(horizontal = 8.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.clip(RoundedCornerShape(50)).clickable(onClick = onBack).padding(10.dp)) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Voltar")
            }
        }
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp).navigationBarsPadding()) {
            Text("Ajustes", fontSize = 34.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(bottom = 12.dp))

            SectionLabel("Aparência do app", Modifier.padding(top = 10.dp, bottom = 8.dp))
            QSegmented(ThemeMode.entries.map { it.label }, settings.themeMode.ordinal, { save(settings.copy(themeMode = ThemeMode.entries[it])) })
            QSwitchRow(
                "Cores do papel de parede (Material You)", settings.materialYou, { save(settings.copy(materialYou = it)) },
                Modifier.padding(top = 8.dp),
                hint = if (Build.VERSION.SDK_INT < 31) "Disponível no Android 12 ou mais novo" else null,
            )

            SectionLabel("Padrões para novos widgets", Modifier.padding(top = 18.dp, bottom = 4.dp))
            QRow("Fonte", settings.defaultFont.label, { dialog = "font" })
            QRow("Tema", themeName(settings.defaultTheme), { dialog = "theme" })
            QRow("Cantos", "${settings.defaultCorner}", { dialog = "corner" })
            QRow("Início da semana", settings.weekStart.label, { dialog = "week" })

            SectionLabel("Calendário", Modifier.padding(top = 18.dp, bottom = 4.dp))
            QSwitchRow(
                "Mostrar agenda do celular", settings.phoneCalendar && com.example.widgetsapp.data.CalendarEvents.hasPermission(ctx),
                { on ->
                    if (!on) save(settings.copy(phoneCalendar = false))
                    else if (com.example.widgetsapp.data.CalendarEvents.hasPermission(ctx)) save(settings.copy(phoneCalendar = true))
                    else calPermission.launch(Manifest.permission.READ_CALENDAR)
                },
                hint = "Só lê os eventos para mostrar no calendário do Pinly. Nada é criado nem mudado na sua agenda.",
            )

            SectionLabel("Lembretes", Modifier.padding(top = 18.dp, bottom = 4.dp))
            QRow("Avisar quando contagem zerar", trailing = {
                androidx.compose.material3.Switch(settings.notifyCountdown, {
                    if (it) ensureNotifPermission()
                    save(settings.copy(notifyCountdown = it))
                })
            })
            QRow("Lembrete de água", if (settings.waterReminder) "a cada ${settings.waterEveryHours}h" else "desligado", { dialog = "water" })
            QRow("Aniversários", if (settings.birthdays.isEmpty()) "nenhum" else "${settings.birthdays.size}", { dialog = "birthdays" })
            QRow("Pergunta de humor", if (settings.moodQuestion) "%02d:00".format(settings.moodHour) else "desligado", { dialog = "mood" })
            QRow("Lembretes do bichinho", trailing = {
                androidx.compose.material3.Switch(settings.petReminders, {
                    if (it) ensureNotifPermission()
                    save(settings.copy(petReminders = it))
                })
            })

            SectionLabel("Dados", Modifier.padding(top = 18.dp, bottom = 4.dp))
            QRow("Backup e restauração", onClick = { dialog = "backup" })
            QRow("Ver o tutorial de novo", onClick = onTutorial)
            QRow("Sobre o Pinly", "v$appVersion", { dialog = "about" })
        }
    }

    val dismiss = { dialog = "" }
    when (dialog) {
        "font" -> ChoiceDialog("Fonte padrão", FontChoice.entries.map { it.label to it }, dismiss) { save(settings.copy(defaultFont = it)); dismiss() }
        "theme" -> AlertDialog(
            onDismissRequest = dismiss,
            title = { Text("Tema padrão") },
            text = { ColorRow(settings.defaultTheme, themeSwatches(settings)) { save(settings.copy(defaultTheme = it)); dismiss() } },
            confirmButton = {},
            dismissButton = { TextButton(dismiss) { Text("Cancelar") } },
        )
        "corner" -> ChoiceDialog("Cantos padrão", listOf(0, 8, 16, 20, 24, 32).map { "$it" to it }, dismiss) { save(settings.copy(defaultCorner = it)); dismiss() }
        "week" -> ChoiceDialog("Início da semana", WeekStart.entries.map { it.label to it }, dismiss) { save(settings.copy(weekStart = it)); dismiss() }
        "water" -> ChoiceDialog(
            "Lembrete de água",
            listOf("Desligado" to 0) + listOf(1, 2, 3, 4).map { "a cada ${it}h" to it }, dismiss,
        ) {
            if (it > 0) ensureNotifPermission()
            save(settings.copy(waterReminder = it > 0, waterEveryHours = if (it > 0) it else settings.waterEveryHours)); dismiss()
        }
        "mood" -> ChoiceDialog(
            "Pergunta de humor",
            listOf("Desligado" to -1) + (18..23).map { "%02d:00".format(it) to it }, dismiss,
        ) {
            if (it >= 0) ensureNotifPermission()
            save(settings.copy(moodQuestion = it >= 0, moodHour = if (it >= 0) it else settings.moodHour)); dismiss()
        }
        "birthdays" -> BirthdaysDialog(settings.birthdays, dismiss) { save(settings.copy(birthdays = it)) }
        "backup" -> ChoiceDialog("Backup e restauração", listOf("Exportar backup (.json)" to "export", "Restaurar de um arquivo" to "import"), dismiss) {
            dismiss()
            if (it == "export") exporter.launch("pinly-backup.json") else importer.launch(arrayOf("application/json", "*/*"))
        }
        "about" -> AlertDialog(
            onDismissRequest = dismiss,
            title = { Text("Pinly v$appVersion") },
            text = { Text("Monte a sua tela inicial com widgets feitos do seu jeito: cores, fontes, cantos e fotos. Um número grande, um rótulo pequeno e um único acento.") },
            confirmButton = { TextButton(dismiss) { Text("OK") } },
        )
    }
}

private fun themeName(color: Long) = when (color) {
    ThemeColors.WHITE -> "Branco"
    ThemeColors.INK -> "Tinta"
    ThemeColors.PAPER -> "Rosa claro"
    ThemeColors.SAGE -> "Azul água"
    ThemeColors.PRIMARY -> "Rosa"
    ThemeColors.DEEP -> "Vinho"
    ThemeColors.ACCENT -> "Vermelho"
    else -> "Personalizado"
}

/** Lista de aniversários: nome + dia/mês (ano opcional, para mostrar a idade). Aparecem no calendário todo ano. */
@Composable
private fun BirthdaysDialog(list: List<com.example.widgetsapp.model.Birthday>, onDismiss: () -> Unit, onChange: (List<com.example.widgetsapp.model.Birthday>) -> Unit) {
    val c = MaterialTheme.colorScheme
    var name by remember { mutableStateOf("") }
    var date by remember { mutableStateOf<java.time.LocalDate?>(null) }
    var withYear by remember { mutableStateOf(true) }
    var picking by remember { mutableStateOf(false) }
    val fmtFull = java.time.format.DateTimeFormatter.ofPattern("dd/MM/yyyy")
    val fmtDay = java.time.format.DateTimeFormatter.ofPattern("dd/MM")
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Aniversários") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (list.isEmpty()) Text("Nenhum aniversário ainda.", fontSize = 14.sp, color = c.onSurfaceVariant)
                list.sortedWith(compareBy({ it.month }, { it.day })).forEach { b ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(b.name, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                            Text("%02d/%02d".format(b.day, b.month) + (b.year?.let { "/$it" } ?: ""), fontSize = 12.sp, color = c.onSurfaceVariant)
                        }
                        Box(Modifier.size(44.dp).clip(CircleShape).clickable { onChange(list - b) }, contentAlignment = Alignment.Center) {
                            Text("✕", fontSize = 16.sp, color = c.onSurfaceVariant)
                        }
                    }
                }
                SectionLabel("Novo aniversário", Modifier.padding(top = 8.dp))
                QTextField(name, { name = it }, hint = "Nome")
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        Modifier.weight(1f).height(44.dp).clip(RoundedCornerShape(14.dp)).border(1.dp, c.outline, RoundedCornerShape(14.dp))
                            .clickable { picking = true }.padding(horizontal = 14.dp),
                        contentAlignment = Alignment.CenterStart,
                    ) { Text(date?.format(if (withYear) fmtFull else fmtDay) ?: "Escolher data", fontSize = 14.sp) }
                    QChip("com ano", withYear, { withYear = !withYear })
                }
                QButton("Adicionar", {
                    val d = date
                    if (name.isNotBlank() && d != null) {
                        onChange(list + com.example.widgetsapp.model.Birthday(name.trim(), d.dayOfMonth, d.monthValue, if (withYear) d.year else null))
                        name = ""; date = null
                    }
                }, Modifier.fillMaxWidth(), enabled = name.isNotBlank() && date != null)
            }
        },
        confirmButton = { TextButton(onDismiss) { Text("Pronto") } },
    )
    if (picking) DateDialog(date ?: java.time.LocalDate.now().minusYears(20), { picking = false }) { date = it; picking = false }
}
