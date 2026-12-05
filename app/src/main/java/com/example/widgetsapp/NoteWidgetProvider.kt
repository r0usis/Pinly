package com.example.widgetsapp

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.util.TypedValue
import android.widget.RemoteViews

class NoteWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        for (id in ids) update(context, manager, id)
    }

    override fun onDeleted(context: Context, ids: IntArray) {
        for (id in ids) WidgetStore.delete(context, id)
    }

    companion object {
        fun update(context: Context, manager: AppWidgetManager, id: Int) {
            val c = WidgetStore.loadNote(context, id)
            val views = RemoteViews(context.packageName, R.layout.widget_note)

            views.setInt(R.id.widget_bg, "setColorFilter", c.bgColor)
            views.setInt(R.id.widget_bg, "setImageAlpha", c.bgAlphaPercent * 255 / 100)

            views.setTextViewText(R.id.note_title, c.title)
            views.setViewVisibility(R.id.note_title, if (c.title.isEmpty()) android.view.View.GONE else android.view.View.VISIBLE)
            views.setTextColor(R.id.note_title, c.textColor)
            views.setTextViewTextSize(R.id.note_title, TypedValue.COMPLEX_UNIT_SP, c.textSizeSp + 2f)

            views.setTextViewText(R.id.note_text, c.text)
            views.setTextColor(R.id.note_text, c.textColor)
            views.setTextViewTextSize(R.id.note_text, TypedValue.COMPLEX_UNIT_SP, c.textSizeSp.toFloat())

            val intent = Intent(context, NoteConfigActivity::class.java)
                .putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id)
            val pending = PendingIntent.getActivity(
                context, id, intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            views.setOnClickPendingIntent(R.id.widget_root, pending)

            manager.updateAppWidget(id, views)
        }
    }
}
