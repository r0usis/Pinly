package com.example.widgetsapp.ui

import kotlinx.coroutines.launch
import android.appwidget.AppWidgetManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import com.example.widgetsapp.data.Repository
import com.example.widgetsapp.model.AppSettings
import com.example.widgetsapp.model.Defaults
import com.example.widgetsapp.model.WSize
import com.example.widgetsapp.model.WidgetConfig
import com.example.widgetsapp.model.WidgetType
import com.example.widgetsapp.widget.Widgets

sealed interface Screen {
    data object Gallery : Screen
    data object Settings : Screen
    data object Calendar : Screen
    data object Onboarding : Screen
    /** Acompanhamento de água (aba 0) e humor (aba 1). */
    data class Tracker(val tab: Int = 0) : Screen
    /** [widgetId] != null → editando um widget que já está na tela inicial. [presetDate] = nota nova já com data (vem do calendário). */
    data class Editor(val type: WidgetType, val widgetId: Int?, val presetDate: String? = null, val petAdopt: Boolean = false) : Screen
}

class QuadroActivity : ComponentActivity() {
    private var screen by mutableStateOf<Screen>(Screen.Gallery)
    private var configureMode = false

    companion object {
        const val ACTION_EDIT = "com.example.widgetsapp.EDIT"
        const val ACTION_CALENDAR = "com.example.widgetsapp.CALENDAR"

        /** Abre a tela cheia do calendário (toque no widget de calendário). */
        fun calendarIntent(context: Context): Intent =
            Intent(context, QuadroActivity::class.java).setAction(ACTION_CALENDAR).setData(Uri.parse("quadro://calendar"))

        /** Intent para abrir o editor de um widget da tela inicial (a data torna cada PendingIntent único). */
        fun editIntent(context: Context, appWidgetId: Int): Intent =
            Intent(context, QuadroActivity::class.java)
                .setAction(ACTION_EDIT)
                .setData(Uri.parse("quadro://widget/$appWidgetId"))
                .putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        handleIntent(intent, initial = true)
        setContent { QuadroApp(screen, { screen = it }, ::finishConfigure) }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleIntent(intent, initial = false)
    }

    private fun handleIntent(intent: Intent, initial: Boolean) {
        val id = intent.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID)
        configureMode = intent.action == AppWidgetManager.ACTION_APPWIDGET_CONFIGURE
        if (configureMode) setResult(RESULT_CANCELED, Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id))
        if (id != AppWidgetManager.INVALID_APPWIDGET_ID && (configureMode || intent.action == ACTION_EDIT)) {
            screen = Screen.Editor(WidgetType.COUNTDOWN, id) // o tipo real é resolvido a partir do id em QuadroApp
        } else if (intent.action == ACTION_CALENDAR) {
            screen = Screen.Calendar
        } else if (initial) screen = Screen.Gallery
    }

    private fun finishConfigure() {
        if (configureMode) {
            val id = (screen as? Screen.Editor)?.widgetId ?: AppWidgetManager.INVALID_APPWIDGET_ID
            setResult(RESULT_OK, Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id))
            finish()
        }
    }
}

@Composable
fun QuadroApp(screen: Screen, navigate: (Screen) -> Unit, onConfigured: () -> Unit) {
    val ctx = LocalContext.current
    val repo = remember { Repository.get(ctx) }
    // null = ainda lendo: evita mostrar o tutorial por um instante para quem já viu
    val loaded by repo.settings.collectAsState(initial = null as AppSettings?)
    val settings = loaded ?: AppSettings(onboarded = true)
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    val firstRun = loaded != null && !settings.onboarded && screen == Screen.Gallery
    fun finishOnboarding() {
        scope.launch { repo.saveSettings(repo.settingsNow().copy(onboarded = true)) }
        navigate(Screen.Gallery)
    }

    QuadroTheme(settings) {
        // Surface define a cor de conteúdo padrão: sem ela, textos sem cor explícita ficam pretos no modo escuro
        androidx.compose.material3.Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background, contentColor = MaterialTheme.colorScheme.onBackground) {
            if (loaded == null) return@Surface
            if (firstRun) { OnboardingScreen(settings, onFinish = ::finishOnboarding); return@Surface }
            when (screen) {
                Screen.Onboarding -> {
                    BackHandler { navigate(Screen.Settings) }
                    OnboardingScreen(settings, onFinish = ::finishOnboarding)
                }
                Screen.Gallery -> GalleryScreen(
                    settings = settings,
                    onOpenWidget = { navigate(Screen.Editor(it.type, it.id)) },
                    onNew = { navigate(Screen.Editor(it, null)) },
                    onSettings = { navigate(Screen.Settings) },
                    onCalendar = { navigate(Screen.Calendar) },
                    onTracker = { navigate(Screen.Tracker()) },
                    onAdoptPet = { navigate(Screen.Editor(it.type, it.id, petAdopt = true)) },
                )
                Screen.Calendar -> {
                    BackHandler { navigate(Screen.Gallery) }
                    CalendarScreen(
                        settings, onBack = { navigate(Screen.Gallery) },
                        onAddReminder = { navigate(Screen.Editor(WidgetType.NOTE, null, it.toString())) },
                    )
                }
                is Screen.Tracker -> {
                    BackHandler { navigate(Screen.Gallery) }
                    TrackerScreen(settings, screen.tab, onBack = { navigate(Screen.Gallery) })
                }
                Screen.Settings -> {
                    BackHandler { navigate(Screen.Gallery) }
                    SettingsScreen(settings, onBack = { navigate(Screen.Gallery) }, onTutorial = { navigate(Screen.Onboarding) })
                }
                is Screen.Editor -> EditorHost(screen, settings, repo, navigate, onConfigured)
            }
        }
    }
}

@Composable
private fun EditorHost(screen: Screen.Editor, settings: AppSettings, repo: Repository, navigate: (Screen) -> Unit, onConfigured: () -> Unit) {
    val ctx = LocalContext.current
    var initial by remember(screen) { mutableStateOf<WidgetConfig?>(null) }
    LaunchedEffect(screen, settings) {
        if (initial != null) return@LaunchedEffect
        initial = if (screen.widgetId != null) repo.get(screen.widgetId) ?: Widgets.providerOf(ctx, screen.widgetId)?.let { (t, s) -> Defaults.newConfig(t, s, settings, screen.widgetId) }
        else Defaults.newConfig(screen.type, screen.type.sizes.let { if (WSize.M in it) WSize.M else it.first() }, settings).let { base ->
            // "+ Lembrete neste dia": nota nova já com a data escolhida no calendário
            val note = base.content as? com.example.widgetsapp.model.NoteContent
            if (screen.presetDate != null && note != null) base.copy(content = note.copy(title = "", body = "", date = screen.presetDate)) else base
        }
    }
    BackHandler { navigate(if (screen.presetDate != null) Screen.Calendar else Screen.Gallery) }
    val cfg = initial
    if (cfg == null) {
        // widget aberto por id mas sem configuração salva: volta para a galeria
        if (screen.widgetId != null) LaunchedEffect(Unit) { if (repo.get(screen.widgetId) == null) navigate(Screen.Gallery) }
        return
    }
    if (cfg.content is com.example.widgetsapp.model.PetContent) {
        // o bichinho não tem editor: Adotar, a tela dele ou o aviso de que desapareceu
        PetHost(cfg, screen.widgetId, settings, startAdopting = screen.petAdopt, onBack = { navigate(Screen.Gallery) }, onConfigured = onConfigured)
        return
    }
    val onHome = screen.widgetId != null && screen.widgetId in Widgets.installedIds(ctx)
    EditorScreen(
        initial = cfg,
        existing = onHome,
        inactive = screen.widgetId != null && !onHome,
        settings = settings,
        onBack = { navigate(if (screen.presetDate != null) Screen.Calendar else Screen.Gallery) },
        onDone = { onConfigured(); navigate(Screen.Gallery) },
    )
}
