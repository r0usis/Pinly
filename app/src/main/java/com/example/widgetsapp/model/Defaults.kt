package com.example.widgetsapp.model

import com.example.widgetsapp.ui.Tk
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId

object Defaults {
    fun content(type: WidgetType, now: Long = System.currentTimeMillis()): Content = when (type) {
        WidgetType.COUNTDOWN -> CountdownContent(
            targetMillis = LocalDate.now().plusDays(30).atTime(LocalTime.of(9, 0))
                .atZone(ZoneId.systemDefault()).toInstant().toEpochMilli(),
            startMillis = now,
        )
        WidgetType.NOTE -> NoteContent(title = "Lembrete", body = "Escreva aqui o que não pode esquecer.")
        WidgetType.CHECKLIST -> ChecklistContent(
            items = listOf(CheckItem("Beber água"), CheckItem("Responder e-mails"), CheckItem("Caminhar 20 min")),
        )
        WidgetType.POMODORO -> PomodoroContent()
        WidgetType.QUOTE -> QuoteContent()
        WidgetType.CALENDAR -> CalendarContent()
        WidgetType.GOALS -> GoalsContent(
            goals = listOf(GoalItem("Lavar o rosto", 2), GoalItem("Escovar os dentes", 3), GoalItem("Beber água", 8)),
        )
        WidgetType.WEATHER -> WeatherContent()
        WidgetType.WATER -> WaterContent()
        WidgetType.MOOD -> MoodContent()
        WidgetType.PHOTO -> PhotoContent()
        WidgetType.PET -> PetContent()   // sem bichinho: o app abre a tela Adotar
    }

    /** Cor de fundo inicial de cada widget, como no redesign. */
    private fun designBg(type: WidgetType, size: WSize): Long = when (type) {
        WidgetType.COUNTDOWN -> if (size == WSize.G) Tk.PRIMARY else Tk.SOFT
        WidgetType.QUOTE -> Tk.DEEP
        WidgetType.WATER -> Tk.WATER_BG
        WidgetType.CALENDAR -> if (size == WSize.P) Tk.ACCENT else Tk.SURFACE
        WidgetType.PHOTO -> Tk.SOFT
        WidgetType.PET -> Tk.SOFT
        else -> Tk.SURFACE
    }

    fun newConfig(type: WidgetType, size: WSize, settings: AppSettings, id: Int = 0): WidgetConfig {
        val bg = if (type == WidgetType.WEATHER) Tk.WEATHER_TOP else designBg(type, size)
        val light = bg == Tk.SURFACE
        return WidgetConfig(
            id = id,
            type = type,
            size = size,
            style = StyleConfig(
                bgColor = bg,
                font = settings.defaultFont,
                cornerRadius = settings.defaultCorner,
                border = light || bg == Tk.WATER_BG,
                bgKind = if (type == WidgetType.WEATHER) BgKind.GRADIENT else BgKind.COLOR,
                gradientColor = Tk.WEATHER_BOTTOM,
                gradientAngle = 90,
            ),
            content = content(type),
        )
    }
}
