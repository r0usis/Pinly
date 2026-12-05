package com.example.widgetsapp.ui

import android.widget.FrameLayout
import android.widget.RemoteViews
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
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

    LaunchedEffect(cfg) {
        val env = RenderEnv.load(ctx, cfg)
        views = glanceViews.compose(ctx, DpSize(w.dp, h.dp)) { WidgetRoot(cfg, env) }.remoteViews
    }

    BoxWithConstraints(modifier, contentAlignment = Alignment.Center) {
        val scale = minOf(maxWidth / w.dp, maxHeight / h.dp, maxScale)
        AndroidView(
            factory = { FrameLayout(it) },
            update = { frame ->
                views?.let { rv ->
                    frame.removeAllViews()
                    frame.addView(rv.apply(ctx, frame))
                }
            },
            modifier = Modifier.requiredSize(w.dp, h.dp).graphicsLayer(scaleX = scale, scaleY = scale),
        )
        // o preview é só uma imagem: as ações do RemoteViews (abrir editor, marcar item…) não devem disparar aqui
        Box(Modifier.matchParentSize().pointerInput(onClick) { detectTapGestures { onClick?.invoke() } })
    }
}
