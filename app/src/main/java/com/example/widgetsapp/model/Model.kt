package com.example.widgetsapp.model

import com.example.widgetsapp.ui.Tk
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

enum class WSize(val label: String, val cells: String, val widthDp: Int, val heightDp: Int) {
    P("P", "2×2", 170, 170),
    M("M", "4×2", 358, 170),
    G("G", "4×4", 358, 358),
}

/** Medidas (dp) de [WidgetConfig] ao desenhar: o calendário G é mais alto, para caber grade, legenda e “Próximos”. */
val WidgetConfig.widthDp: Int get() = size.widthDp
val WidgetConfig.heightDp: Int get() = if (type == WidgetType.CALENDAR && size == WSize.G) 560 else size.heightDp

enum class WidgetGroup(val label: String) { TEMPO("Tempo"), TEXTO("Texto"), ROTINA("Rotina"), FOTO("Foto") }

enum class WidgetType(
    val label: String,
    val tileLabel: String,
    val group: WidgetGroup,
    val sizes: List<WSize>,
) {
    COUNTDOWN("Contagem regressiva", "Contagem", WidgetGroup.TEMPO, listOf(WSize.P, WSize.M, WSize.G)),
    NOTE("Nota", "Nota", WidgetGroup.TEXTO, listOf(WSize.P, WSize.M, WSize.G)),
    CHECKLIST("Checklist", "Checklist", WidgetGroup.ROTINA, listOf(WSize.M, WSize.G)),
    POMODORO("Pomodoro", "Pomodoro", WidgetGroup.TEMPO, listOf(WSize.P, WSize.M)),
    QUOTE("Citação do dia", "Citação", WidgetGroup.TEXTO, listOf(WSize.M)),
    CALENDAR("Calendário mini", "Calendário", WidgetGroup.TEMPO, listOf(WSize.M, WSize.G)),
    GOALS("Metas do dia", "Metas", WidgetGroup.ROTINA, listOf(WSize.M, WSize.G)),
    WEATHER("Clima", "Clima", WidgetGroup.TEMPO, listOf(WSize.P, WSize.M)),
    WATER("Contador de água", "Água", WidgetGroup.ROTINA, listOf(WSize.P)),
    MOOD("Humor do dia", "Humor", WidgetGroup.ROTINA, listOf(WSize.P, WSize.M)),
    PHOTO("Foto / álbum", "Foto", WidgetGroup.FOTO, listOf(WSize.P, WSize.G)),
    PET("Bichinho virtual", "Bichinho", WidgetGroup.ROTINA, listOf(WSize.P, WSize.M)),
}

enum class FontChoice(val label: String) {
    HANDWRITTEN("Manuscrita"),
    MONO("Mono"),
    SERIF_ITALIC("Serifa"),
    SANS_HEAVY("Sans"),
}

enum class BgKind(val label: String) { COLOR("Cor"), GRADIENT("Gradiente"), PHOTO("Foto") }

@Serializable
data class StyleConfig(
    val bgColor: Long = ThemeColors.WHITE,
    val bgKind: BgKind = BgKind.COLOR,
    val gradientColor: Long = ThemeColors.ACCENT,
    val gradientAngle: Int = 135,
    val photoPath: String? = null,
    val font: FontChoice = FontChoice.SANS_HEAVY,
    val cornerRadius: Int = 28,
    val transparency: Int = 0,
    val border: Boolean = false,
)

/** Atalhos para os tokens do redesign (a fonte da verdade é ui/Tokens.kt). */
object ThemeColors {
    const val WHITE = Tk.SURFACE
    const val INK = Tk.INK
    const val PAPER = Tk.SOFT
    const val SAGE = Tk.WATER_BG
    const val ACCENT = Tk.ACCENT
    const val PRIMARY = Tk.PRIMARY
    const val DEEP = Tk.DEEP
}

enum class CountUnit(val label: String) { DAYS("Dias"), WEEKS("Semanas"), FULL("Completo d/h/m") }
enum class OnZero(val label: String) { TODAY("Mostrar “Hoje!”"), COUNT_UP("Contar “há X dias”") }
enum class NoteAlign { START, CENTER, END }
enum class PomodoroPhase { FOCUS, BREAK }

@Serializable
data class CheckItem(val text: String, val done: Boolean = false)

@Serializable
data class MoodEntry(val date: String, val value: Int)

@Serializable
sealed interface Content

@Serializable
@SerialName("countdown")
data class CountdownContent(
    val title: String = "Meu evento",
    val targetMillis: Long = 0L,
    val unit: CountUnit = CountUnit.DAYS,
    val startMillis: Long? = null,
    val onZero: OnZero = OnZero.TODAY,
    /** Quando há "progresso desde…", a contagem vira um desafio no calendário; este é o nome dele (ex.: "sem refri"). */
    val challengeName: String = "",
) : Content

@Serializable
@SerialName("note")
data class NoteContent(
    val title: String = "",
    val body: String = "",
    val tapOpens: Boolean = true,
    val bold: Boolean = false,
    val italic: Boolean = false,
    val align: NoteAlign = NoteAlign.START,
    val autoSize: Boolean = false,
    val checklist: Boolean = false,
    /** Data (AAAA-MM-DD) em que a nota aparece no calendário; vazio = nota sem data. */
    val date: String? = null,
) : Content

@Serializable
@SerialName("checklist")
data class ChecklistContent(
    val title: String = "hoje",
    val items: List<CheckItem> = emptyList(),
) : Content

@Serializable
@SerialName("pomodoro")
data class PomodoroContent(
    val focusMin: Int = 25,
    val breakMin: Int = 5,
    val cycles: Int = 4,
    val phase: PomodoroPhase = PomodoroPhase.FOCUS,
    val cycle: Int = 1,
    val running: Boolean = false,
    val endAtMillis: Long = 0L,
    val remainingMs: Long = 25 * 60_000L,
) : Content

@Serializable
@SerialName("quote")
data class QuoteContent(
    val custom: Boolean = false,
    val text: String = "",
    val author: String = "",
) : Content

@Serializable
@SerialName("calendar")
data class CalendarContent(val showEvents: Boolean = false) : Content

@Serializable
data class GoalItem(val name: String, val target: Int = 1, val count: Int = 0)

@Serializable
@SerialName("goals")
data class GoalsContent(
    val title: String = "metas de hoje",
    val goals: List<GoalItem> = emptyList(),
    val date: String = "",
) : Content

@Serializable
data class DayForecast(val date: String, val code: Int, val max: Int, val min: Int)

@Serializable
@SerialName("weather")
data class WeatherContent(
    val city: String = "",
    val lat: Double? = null,
    val lon: Double? = null,
    val useLocation: Boolean = false,
    val temp: Int? = null,
    val code: Int = 0,
    val isDay: Boolean = true,
    val high: Int? = null,
    val low: Int? = null,
    val rain: Int? = null,
    val days: List<DayForecast> = emptyList(),
    val updatedMillis: Long = 0L,
) : Content

@Serializable
data class WaterDay(val date: String, val count: Int, val goal: Int)

/** Água em ml. [goal]/[count] em ml; [quick] = valores dos botões rápidos; [last] = última adição (para desfazer). */
@Serializable
@SerialName("water")
data class WaterContent(
    val goal: Int = 2000,
    val count: Int = 0,
    val date: String = "",
    /** Histórico diário (para a aba de acompanhamento), em ml. */
    val log: List<WaterDay> = emptyList(),
    val quick: List<Int> = listOf(250, 500),
    val last: Int = 0,
) : Content {
    /** Dados antigos eram em copos (meta 3–10): converte para ml (1 copo = 250 ml). Idempotente. */
    fun normalized(): WaterContent {
        if (goal > 40 && log.none { it.goal in 1..40 }) return this
        fun ml(v: Int, g: Int) = if (g in 1..40) v * 250 else v
        return copy(
            goal = if (goal in 1..40) goal * 250 else goal,
            count = ml(count, goal),
            log = log.map { if (it.goal in 1..40) it.copy(count = it.count * 250, goal = it.goal * 250) else it },
        )
    }
}

private val PT_BR = java.util.Locale("pt", "BR")

/** "750 ml", "2 L", "1,25 L" (número e unidade separados, para o número ir grande). */
fun mlParts(ml: Int): Pair<String, String> =
    if (ml >= 1000) {
        val s = if (ml % 1000 == 0) "${ml / 1000}" else String.format(PT_BR, "%.2f", ml / 1000.0).trimEnd('0').trimEnd(',')
        s to "L"
    } else "$ml" to "ml"

fun mlLabel(ml: Int): String = mlParts(ml).let { (n, u) -> "$n $u" }

@Serializable
@SerialName("mood")
data class MoodContent(val log: List<MoodEntry> = emptyList()) : Content

enum class PetKind(val label: String, val defaultName: String) {
    FISH("Peixe", "Blubi"), CAT("Gato", "Mingau"), DOG("Cachorro", "Paçoca")
}

@Serializable
@SerialName("pet")
data class PetContent(
    /** Espécie. Salvo como "species": "kind" já é o campo que diz o tipo de conteúdo no JSON. */
    @SerialName("species") val kind: PetKind = PetKind.CAT,
    val name: String = "",
    val adoptedAt: Long = 0L,
    /** Medidores de 0f a 8f (8 "copinhos", igual ao widget de Água). */
    val hunger: Float = 6f,      // Barriga (8 = cheia)
    val joy: Float = 6f,         // Alegria
    val clean: Float = 8f,       // Limpeza
    /** Instante dos valores acima; o decaimento é calculado a partir daqui (PetLogic.evolve). */
    val updatedAt: Long = 0L,
    val lastFedAt: Long = 0L,
    /** Quando a barriga chegou a 0 (null se não está zerada). */
    val emptySince: Long? = null,
    /** Preenchido quando desaparece. A partir daí o conteúdo é só leitura. */
    val goneAt: Long? = null,
    /** Fora da tela inicial (em Desativados) o tempo para: instante da pausa. */
    val pausedAt: Long? = null,
    /** Limite do carinho (+3 de alegria por hora): início da janela e quanto já ganhou nela. */
    val petWindowStart: Long = 0L,
    val petGain: Float = 0f,
) : Content {
    val adopted: Boolean get() = adoptedAt > 0L
}

@Serializable
@SerialName("photo")
data class PhotoContent(
    val album: String = "",
    val caption: String = "",
    val photos: List<String> = emptyList(),
    val index: Int = 0,
    val intervalMin: Int = 60,
    val lastChangeMillis: Long = 0L,
) : Content

@Serializable
data class WidgetConfig(
    val id: Int,
    val type: WidgetType,
    val size: WSize,
    val style: StyleConfig = StyleConfig(),
    val content: Content,
    /** Quantas vezes a pessoa interagiu com o widget: os mais usados sobem na galeria. */
    val uses: Int = 0,
    /** Excluído pelo app, mas ainda na tela inicial: mostra "Widget excluído" até ser removido. */
    val deleted: Boolean = false,
)

@Serializable
data class Birthday(val name: String, val day: Int, val month: Int, val year: Int? = null)

enum class ThemeMode(val label: String) { LIGHT("Claro"), SYSTEM("Sistema"), DARK("Escuro") }
enum class WeekStart(val label: String) { SUNDAY("Domingo"), MONDAY("Segunda") }

@Serializable
data class AppSettings(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val materialYou: Boolean = false,
    val defaultFont: FontChoice = FontChoice.SANS_HEAVY,
    val defaultTheme: Long = ThemeColors.WHITE,
    val defaultCorner: Int = 28,
    val weekStart: WeekStart = WeekStart.SUNDAY,
    val notifyCountdown: Boolean = true,
    val waterReminder: Boolean = false,
    val waterEveryHours: Int = 2,
    val moodQuestion: Boolean = false,
    val moodHour: Int = 21,
    val birthdays: List<Birthday> = emptyList(),
    /** Já viu o tutorial de boas-vindas. */
    val onboarded: Boolean = false,
    /** Mostrar os eventos da agenda do celular no calendário do app. */
    val phoneCalendar: Boolean = false,
    /** Notificações do bichinho virtual (fome, fraqueza, desaparecimento). */
    val petReminders: Boolean = true,
)
