package com.example.widgetsapp.ui

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import com.example.widgetsapp.data.Repository
import com.example.widgetsapp.model.WidgetConfig
import com.example.widgetsapp.work.PinResultReceiver
import com.example.widgetsapp.widget.ALL_RECEIVERS

object Pinning {
    /** Guarda o rascunho e pede ao launcher para fixar o widget; o [PinResultReceiver] liga o rascunho ao novo id. */
    suspend fun request(context: Context, cfg: WidgetConfig): Boolean {
        val awm = AppWidgetManager.getInstance(context)
        if (!awm.isRequestPinAppWidgetSupported) return false
        val receiver = ALL_RECEIVERS[cfg.type to cfg.size] ?: return false
        Repository.get(context).savePending(cfg)
        val callback = PendingIntent.getBroadcast(
            context, 0, Intent(context, PinResultReceiver::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE,
        )
        return awm.requestPinAppWidget(ComponentName(context, receiver), null, callback)
    }
}
