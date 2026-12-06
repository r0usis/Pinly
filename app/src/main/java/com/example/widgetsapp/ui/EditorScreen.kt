package com.example.widgetsapp.ui

import android.widget.Toast
import androidx.compose.foundation.layout.Spacer
import androidx.compose.material3.TextButton
import androidx.compose.material3.AlertDialog
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import com.example.widgetsapp.model.WSize
import com.example.widgetsapp.model.WidgetConfig
import com.example.widgetsapp.work.Scheduler
import com.example.widgetsapp.widget.Widgets
import kotlinx.coroutines.launch

/**
 * Editor compartilhado por todos os tipos: top bar · preview ao vivo · tamanho · abas Conteúdo/Estilo · CTA.
 * [existing] = o widget já está na tela inicial (CTA "Atualizar widget" e tamanho fixo).
 */
@Composable
fun EditorScreen(
    initial: WidgetConfig,
    existing: Boolean,
    settings: AppSettings,
    inactive: Boolean = false,
    onBack: () -> Unit,
    onDone: () -> Unit,
) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val c = MaterialTheme.colorScheme
    var cfg by remember { mutableStateOf(initial) }
    var tab by remember { mutableIntStateOf(0) }

    /** Widget inativo (só na galeria): "salvar" guarda as mudanças sem mexer na tela inicial. */
    fun saveInactive() = scope.launch {
        Repository.get(ctx).save(cfg)
        Toast.makeText(ctx, "Salvo na galeria", Toast.LENGTH_SHORT).show()
        onDone()
    }

    var confirmDelete by remember { mutableStateOf(false) }

    /** Excluir: inativo some na hora; na tela inicial vira "Widget excluído" até a pessoa remover. */
    fun delete() = scope.launch {
        val repo = Repository.get(ctx)
        if (inactive) {
            Scheduler.onWidgetRemoved(ctx, cfg)
            repo.delete(cfg.id)
            Toast.makeText(ctx, "Widget excluído", Toast.LENGTH_SHORT).show()
        } else {
            val gone = initial.copy(deleted = true)
            repo.save(gone)
            Scheduler.onWidgetDeactivated(ctx, gone)
            Widgets.refresh(ctx, gone)
            Toast.makeText(ctx, "Excluído. Agora tire da tela inicial: segure o widget e arraste para Remover.", Toast.LENGTH_LONG).show()
        }
        onDone()
    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("Excluir widget?") },
            text = { Text(if (inactive) "Ele será apagado de vez, com tudo o que estiver nele."
                else "Ele será apagado de vez, com tudo o que estiver nele. Depois, é só tirá-lo da tela inicial.") },
            confirmButton = { TextButton(onClick = { confirmDelete = false; delete() }) { Text("Excluir", color = c.error) } },
            dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text("Cancelar") } },
        )
    }

    fun commit() = scope.launch {
        if (existing) {
            Repository.get(ctx).save(cfg)
            Widgets.refresh(ctx, cfg)
            Scheduler.onWidgetSaved(ctx, cfg)
            val resized = cfg.size != initial.size
            Toast.makeText(
                ctx,
                if (resized) "Layout ${cfg.size.label} aplicado. Para ajustar o espaço, segure o widget e arraste as bordas." else "Widget atualizado",
                Toast.LENGTH_LONG,
            ).show()
            onDone()
        } else if (Pinning.request(ctx, cfg)) {
            onDone()
        } else {
            Toast.makeText(
                ctx, "Seu launcher não permite adicionar daqui. Segure um espaço vazio da tela inicial e escolha Widgets › Pinly.",
                Toast.LENGTH_LONG,
            ).show()
        }
    }

    Column(Modifier.fillMaxSize().background(c.background).statusBarsPadding().imePadding()) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.clip(RoundedCornerShape(50)).clickable(onClick = onBack).padding(10.dp)) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Voltar")
            }
            Text(cfg.type.label, fontSize = 20.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f).padding(start = 4.dp))
            if (existing || inactive) {
                Text("salvar", color = c.secondary, fontWeight = FontWeight.SemiBold, fontSize = 16.sp,
                    modifier = Modifier.clip(RoundedCornerShape(12.dp)).clickable { if (inactive) saveInactive() else commit() }.padding(horizontal = 12.dp, vertical = 8.dp))
            }
        }

        Box(Modifier.padding(horizontal = 14.dp).fillMaxWidth().height(190.dp).clip(RoundedCornerShape(22.dp))) {
            HatchBackground(Modifier.fillMaxSize())
            WidgetPreview(cfg, Modifier.fillMaxSize().padding(10.dp), maxScale = 1.25f)
        }

        val sizes = cfg.type.sizes
        QSegmented(
            options = sizes.map { "${it.label} ${it.cells}" },
            selected = sizes.indexOf(cfg.size).coerceAtLeast(0),
            onSelect = { cfg = cfg.copy(size = sizes[it]) },
            enabled = sizes.size > 1,
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp),
        )

        QTabs(listOf("Conteúdo", "Estilo"), tab, { tab = it }, Modifier.padding(horizontal = 20.dp))

        Column(
            Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (tab == 0) ContentPanel(cfg, settings) { cfg = it }
            else StylePanel(cfg.style, settings) { cfg = cfg.copy(style = it) }
            if (existing || inactive) {
                Spacer(Modifier.height(8.dp))
                Text("Excluir widget", color = c.error, fontWeight = FontWeight.SemiBold, fontSize = 15.sp,
                    modifier = Modifier.align(Alignment.CenterHorizontally).clip(RoundedCornerShape(12.dp))
                        .clickable { confirmDelete = true }.padding(horizontal = 16.dp, vertical = 10.dp))
            }
        }

        QButton(
            if (existing) "Atualizar widget" else "Adicionar à tela inicial",
            onClick = { commit() },
            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 10.dp).navigationBarsPadding(),
        )
    }
}
