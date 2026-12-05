package com.example.widgetsapp.ui

import android.widget.Toast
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
    onBack: () -> Unit,
    onDone: () -> Unit,
) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val c = MaterialTheme.colorScheme
    var cfg by remember { mutableStateOf(initial) }
    var tab by remember { mutableIntStateOf(0) }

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
            if (existing) {
                Text("salvar", color = c.secondary, fontWeight = FontWeight.SemiBold, fontSize = 16.sp,
                    modifier = Modifier.clip(RoundedCornerShape(12.dp)).clickable { commit() }.padding(horizontal = 12.dp, vertical = 8.dp))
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
        }

        QButton(
            if (existing) "Atualizar widget" else "Adicionar à tela inicial",
            onClick = { commit() },
            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 10.dp).navigationBarsPadding(),
        )
    }
}
