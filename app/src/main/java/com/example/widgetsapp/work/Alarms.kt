package com.example.widgetsapp.work

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build

object Alarms {
    const val COUNTDOWN_ZERO = "com.example.widgetsapp.COUNTDOWN_ZERO"
    const val POMODORO_END = "com.example.widgetsapp.POMODORO_END"
    const val DAY_TICK = "com.example.widgetsapp.DAY_TICK"
    const val WATER_REMIND = "com.example.widgetsapp.WATER_REMIND"
    const val MOOD_ASK = "com.example.widgetsapp.MOOD_ASK"
    const val WATER_ADD = "com.example.widgetsapp.WATER_ADD"
    const val MOOD_SET = "com.example.widgetsapp.MOOD_SET"
    const val PET_HUNGRY = "com.example.widgetsapp.PET_HUNGRY"
    const val PET_WEAK = "com.example.widgetsapp.PET_WEAK"
    const val PET_LAST_HOURS = "com.example.widgetsapp.PET_LAST_HOURS"
    const val PET_GONE = "com.example.widgetsapp.PET_GONE"
    val PET_ALL = listOf(PET_HUNGRY, PET_WEAK, PET_LAST_HOURS, PET_GONE)
    const val EXTRA_ID = "id"
    const val EXTRA_VALUE = "value"

    fun intent(context: Context, action: String, id: Int, extra: Int = 0): Intent =
        Intent(context, AlarmReceiver::class.java)
            .setAction(action)
            .setData(Uri.parse("quadro://alarm/$action/$id/$extra"))
            .putExtra(EXTRA_ID, id)
            .putExtra(EXTRA_VALUE, extra)

    fun pending(context: Context, action: String, id: Int, extra: Int = 0): PendingIntent =
        PendingIntent.getBroadcast(context, 0, intent(context, action, id, extra), PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)

    fun schedule(context: Context, action: String, id: Int, atMillis: Long, exact: Boolean = false) {
        val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val pi = pending(context, action, id)
        val canExact = exact && (Build.VERSION.SDK_INT < Build.VERSION_CODES.S || am.canScheduleExactAlarms())
        runCatching {
            if (canExact) am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, atMillis, pi)
            else am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, atMillis, pi)
        }
    }

    fun cancel(context: Context, action: String, id: Int) {
        val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        am.cancel(pending(context, action, id))
    }
}
