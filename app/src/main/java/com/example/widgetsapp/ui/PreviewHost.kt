package com.example.widgetsapp.ui

import android.widget.FrameLayout
import android.widget.RemoteViews
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.glance.appwidget.ExperimentalGlanceRemoteViewsApi
import androidx.glance.appwidget.GlanceRemoteViews
import com.example.widgetsapp.model.WidgetConfig
import com.example.widgetsapp.model.widthDp
import com.example.widgetsapp.model.heightDp
import com.example.widgetsapp.widget.RenderEnv
import com.example.widgetsapp.widget.WidgetRoot

/**
 * Preview fiel: renderiza o MESMO composable Glance do widget real para RemoteViews e infla aqui.
 * Qualquer ajuste no editor reinicia a composição (a anterior é cancelada) e o preview acompanha.
 */
@OptIn(ExperimentalGlanceRemoteViewsApi::class)
@Composable
fun WidgetPreview(cfg: WidgetConfig, modifier: Modifier = Modifier, maxScale: Float = 1f, heightDp: Int? = null, onClick: (() -> Unit)? = null) {
    val ctx = LocalContext.current
    val glanceViews = remember { GlanceRemoteViews() }
    var views by remember { mutableStateOf<RemoteViews?>(null) }
    val w = cfg.widthDp
    val h = heightDp ?: cfg.heightDp

    LaunchedEffect(cfg, h) {
        // se a renderização falhar (ex.: widget acabando de entrar/sair da tela inicial), tenta de novo
        repeat(3) { attempt ->
            val ok = runCatching {
                kotlinx.coroutines.withTimeout(6000) {
                    val env = RenderEnv.load(ctx, cfg)
                    views = glanceViews.compose(ctx, DpSize(w.dp, h.dp)) { WidgetRoot(cfg, env) }.remoteViews
                }
            }.onFailure { android.util.Log.e("PinlyPreview", "falha ao desenhar ${cfg.type} ${cfg.size} id=${cfg.id}", it) }.isSuccess
            if (ok) return@LaunchedEffect
            kotlinx.coroutines.delay(400L * (attempt + 1))
        }
    }

    BoxWithConstraints(modifier, contentAlignment = Alignment.Center) {
        // enquanto a prévia não chega, mostra um card neutro no lugar (em vez de um buraco em branco)
        if (views == null) {
            androidx.compose.foundation.layout.Box(
                Modifier.matchParentSize().padding(2.dp)
                    .background(androidx.compose.material3.MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f), androidx.compose.foundation.shape.RoundedCornerShape(cfg.style.cornerRadius.dp)),
            )
        }
        val scale = minOf(maxWidth / w.dp, maxHeight / h.dp, maxScale)
        // uma view nova a cada prévia: reaproveitar a mesma dentro da lista (ao rolar) deixava cards em branco
        views?.let { rv ->
            key(rv) {
                AndroidView(
                    factory = { c ->
                        FrameLayout(c).apply {
                            try { addView(rv.apply(c, this)) }
                            catch (e: Exception) { android.util.Log.e("PinlyPreview", "apply falhou ${cfg.type} id=${cfg.id}", e) }
                        }
                    },
                    modifier = Modifier.requiredSize(w.dp, h.dp).graphicsLayer(scaleX = scale, scaleY = scale),
                )
            }
        }
        // o preview é só uma imagem: as ações do RemoteViews (abrir editor, marcar item…) não devem disparar aqui
        Box(Modifier.matchParentSize().pointerInput(onClick) { detectTapGestures { onClick?.invoke() } })
    }
}
