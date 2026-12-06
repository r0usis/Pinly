package com.example.widgetsapp.widget

import android.appwidget.AppWidgetManager
import android.content.Context
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import com.example.widgetsapp.data.Repository
import com.example.widgetsapp.model.WSize
import com.example.widgetsapp.model.WidgetType
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

abstract class QuadroReceiver(private val type: WidgetType, private val size: WSize) : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget get() = QuadroWidget(type, size)

    override fun onDeleted(context: Context, appWidgetIds: IntArray) {
        super.onDeleted(context, appWidgetIds)
        val pending: PendingResult? = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val repo = Repository.get(context)
                appWidgetIds.forEach { id ->
                    // sair da tela inicial não apaga nada: o widget fica na galeria como "inativo"
                    val cfg = repo.get(id)
                    if (cfg?.deleted == true) {
                        // já tinha sido excluído no app: agora apaga de vez
                        com.example.widgetsapp.work.Scheduler.onWidgetRemoved(context, cfg)
                        repo.delete(id)
                    } else {
                        cfg?.let { com.example.widgetsapp.work.Scheduler.onWidgetDeactivated(context, it) }
                        repo.deactivate(id)
                    }
                }
            } finally {
                pending?.finish()   // goAsync() pode vir nulo (ex.: durante atualização do app)
            }
        }
    }

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        super.onUpdate(context, appWidgetManager, appWidgetIds)
        com.example.widgetsapp.work.Scheduler.ensureScheduled(context)
    }
}

class CountdownPReceiver : QuadroReceiver(WidgetType.COUNTDOWN, WSize.P)
class CountdownMReceiver : QuadroReceiver(WidgetType.COUNTDOWN, WSize.M)
class CountdownGReceiver : QuadroReceiver(WidgetType.COUNTDOWN, WSize.G)
class NotePReceiver : QuadroReceiver(WidgetType.NOTE, WSize.P)
class NoteMReceiver : QuadroReceiver(WidgetType.NOTE, WSize.M)
class NoteGReceiver : QuadroReceiver(WidgetType.NOTE, WSize.G)
class ChecklistMReceiver : QuadroReceiver(WidgetType.CHECKLIST, WSize.M)
class ChecklistGReceiver : QuadroReceiver(WidgetType.CHECKLIST, WSize.G)
class GoalsMReceiver : QuadroReceiver(WidgetType.GOALS, WSize.M)
class GoalsGReceiver : QuadroReceiver(WidgetType.GOALS, WSize.G)
class WeatherPReceiver : QuadroReceiver(WidgetType.WEATHER, WSize.P)
class WeatherMReceiver : QuadroReceiver(WidgetType.WEATHER, WSize.M)
class PomodoroPReceiver : QuadroReceiver(WidgetType.POMODORO, WSize.P)
class PomodoroMReceiver : QuadroReceiver(WidgetType.POMODORO, WSize.M)
class QuoteMReceiver : QuadroReceiver(WidgetType.QUOTE, WSize.M)
class CalendarMReceiver : QuadroReceiver(WidgetType.CALENDAR, WSize.M)
class CalendarGReceiver : QuadroReceiver(WidgetType.CALENDAR, WSize.G)
class WaterPReceiver : QuadroReceiver(WidgetType.WATER, WSize.P)
class MoodPReceiver : QuadroReceiver(WidgetType.MOOD, WSize.P)
class MoodMReceiver : QuadroReceiver(WidgetType.MOOD, WSize.M)
class PhotoPReceiver : QuadroReceiver(WidgetType.PHOTO, WSize.P)
class PhotoGReceiver : QuadroReceiver(WidgetType.PHOTO, WSize.G)
class PetPReceiver : QuadroReceiver(WidgetType.PET, WSize.P)
class PetMReceiver : QuadroReceiver(WidgetType.PET, WSize.M)

val ALL_RECEIVERS: Map<Pair<WidgetType, WSize>, Class<out QuadroReceiver>> = mapOf(
    (WidgetType.COUNTDOWN to WSize.P) to CountdownPReceiver::class.java,
    (WidgetType.COUNTDOWN to WSize.M) to CountdownMReceiver::class.java,
    (WidgetType.COUNTDOWN to WSize.G) to CountdownGReceiver::class.java,
    (WidgetType.NOTE to WSize.P) to NotePReceiver::class.java,
    (WidgetType.NOTE to WSize.M) to NoteMReceiver::class.java,
    (WidgetType.NOTE to WSize.G) to NoteGReceiver::class.java,
    (WidgetType.CHECKLIST to WSize.M) to ChecklistMReceiver::class.java,
    (WidgetType.CHECKLIST to WSize.G) to ChecklistGReceiver::class.java,
    (WidgetType.GOALS to WSize.M) to GoalsMReceiver::class.java,
    (WidgetType.GOALS to WSize.G) to GoalsGReceiver::class.java,
    (WidgetType.WEATHER to WSize.P) to WeatherPReceiver::class.java,
    (WidgetType.WEATHER to WSize.M) to WeatherMReceiver::class.java,
    (WidgetType.POMODORO to WSize.P) to PomodoroPReceiver::class.java,
    (WidgetType.POMODORO to WSize.M) to PomodoroMReceiver::class.java,
    (WidgetType.QUOTE to WSize.M) to QuoteMReceiver::class.java,
    (WidgetType.CALENDAR to WSize.M) to CalendarMReceiver::class.java,
    (WidgetType.CALENDAR to WSize.G) to CalendarGReceiver::class.java,
    (WidgetType.WATER to WSize.P) to WaterPReceiver::class.java,
    (WidgetType.MOOD to WSize.P) to MoodPReceiver::class.java,
    (WidgetType.MOOD to WSize.M) to MoodMReceiver::class.java,
    (WidgetType.PHOTO to WSize.P) to PhotoPReceiver::class.java,
    (WidgetType.PHOTO to WSize.G) to PhotoGReceiver::class.java,
    (WidgetType.PET to WSize.P) to PetPReceiver::class.java,
    (WidgetType.PET to WSize.M) to PetMReceiver::class.java,
)
