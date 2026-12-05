package com.example.widgetsapp

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.time.temporal.ChronoUnit

class CountdownWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        for (id in ids) update(context, manager, id)
    }

    override fun onDeleted(context: Context, ids: IntArray) {
        for (id in ids) WidgetStore.delete(context, id)
    }

    companion object {
        fun update(context: Context, manager: AppWidgetManager, id: Int) {
            val c = WidgetStore.loadCountdown(context, id)
            val views = RemoteViews(context.packageName, R.layout.widget_countdown)

            val days = ChronoUnit.DAYS.between(LocalDate.now(), c.targetDate)
            val number = if (days == 0L) "🎉" else Math.abs(days).toString()
            val label = when {
                days == 0L -> R.string.days_today
                days == 1L -> R.string.days_left_one
                days > 1L -> R.string.days_left_many
                days == -1L -> R.string.days_ago_one
                else -> R.string.days_ago_many
            }

            views.setInt(R.id.widget_bg, "setColorFilter", c.bgColor)
            views.setInt(R.id.widget_bg, "setImageAlpha", c.bgAlphaPercent * 255 / 100)

            views.setTextViewText(R.id.cd_title, c.title)
            views.setTextViewText(R.id.cd_number, number)
            views.setTextViewText(R.id.cd_label, context.getString(label))
            views.setTextViewText(
                R.id.cd_date,
                c.targetDate.format(DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM)),
            )
            for (v in intArrayOf(R.id.cd_title, R.id.cd_number, R.id.cd_label, R.id.cd_date)) {
                views.setTextColor(v, c.textColor)
            }

            val intent = Intent(context, CountdownConfigActivity::class.java)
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
