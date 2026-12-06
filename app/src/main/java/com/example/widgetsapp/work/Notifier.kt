package com.example.widgetsapp.work

import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.example.widgetsapp.R
import com.example.widgetsapp.ui.QuadroActivity

object Notifier {
    const val CH_COUNTDOWN = "countdown"
    const val CH_POMODORO = "pomodoro"
    const val CH_WATER = "water"
    const val CH_MOOD = "mood"
    const val CH_PET = "pet"

    private fun ensureChannels(context: Context) {
        val nm = context.getSystemService(NotificationManager::class.java)
        listOf(
            CH_COUNTDOWN to "Contagem regressiva",
            CH_POMODORO to "Pomodoro",
            CH_WATER to "Lembrete de água",
            CH_MOOD to "Pergunta de humor",
            CH_PET to "Bichinho virtual",
        ).forEach { (id, name) -> nm.createNotificationChannel(NotificationChannel(id, name, NotificationManager.IMPORTANCE_DEFAULT)) }
    }

    @SuppressLint("MissingPermission")
    fun show(
        context: Context, notificationId: Int, channel: String, title: String, text: String,
        actions: List<NotificationCompat.Action> = emptyList(), target: Intent? = null,
    ) {
        ensureChannels(context)
        val open = PendingIntent.getActivity(
            context, 0, (target ?: Intent(context, QuadroActivity::class.java)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val b = NotificationCompat.Builder(context, channel)
            .setSmallIcon(R.drawable.ic_stat_quadro)
            .setContentTitle(title)
            .setContentText(text)
            .setContentIntent(open)
            .setAutoCancel(true)
        actions.forEach { b.addAction(it) }
        val nm = NotificationManagerCompat.from(context)
        if (nm.areNotificationsEnabled()) nm.notify(notificationId, b.build())
    }

    fun action(context: Context, label: String, action: String, extra: Int = 0): NotificationCompat.Action =
        NotificationCompat.Action.Builder(0, label, Alarms.pending(context, action, 0, extra)).build()
}
