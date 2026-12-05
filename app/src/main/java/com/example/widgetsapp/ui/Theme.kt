package com.example.widgetsapp.ui

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import com.example.widgetsapp.model.AppSettings
import com.example.widgetsapp.model.ThemeMode

val Ink = Tk.ink
val Accent = Tk.accent

private val Light = lightColorScheme(
    primary = Tk.ink, onPrimary = Color.White,
    secondary = Tk.accent, onSecondary = Color.White,
    tertiary = Tk.primary,
    background = Tk.bg, onBackground = Tk.ink,
    surface = Tk.surface, onSurface = Tk.ink,
    surfaceVariant = Tk.soft, onSurfaceVariant = Tk.muted,
    outline = Tk.borderStrong, outlineVariant = Tk.border,
)

private val Dark = darkColorScheme(
    primary = Tk.c(Tk.DARK_TEXT), onPrimary = Tk.ink,
    secondary = Tk.accent, onSecondary = Color.White,
    tertiary = Tk.c(Tk.QUOTE_ICON),
    background = Tk.c(Tk.DARK_BG), onBackground = Tk.c(Tk.DARK_TEXT),
    surface = Tk.c(Tk.DARK_SURFACE), onSurface = Tk.c(Tk.DARK_TEXT),
    surfaceVariant = Tk.c(Tk.DARK_BORDER), onSurfaceVariant = Tk.c(Tk.DARK_MUTED),
    outline = Tk.c(Tk.DARK_BORDER), outlineVariant = Tk.c(Tk.DARK_BORDER),
)

@Composable
fun QuadroTheme(settings: AppSettings, content: @Composable () -> Unit) {
    val dark = when (settings.themeMode) {
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }
    val ctx = LocalContext.current
    val scheme = when {
        settings.materialYou && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S ->
            if (dark) dynamicDarkColorScheme(ctx) else dynamicLightColorScheme(ctx)
        dark -> Dark
        else -> Light
    }
    MaterialTheme(colorScheme = scheme, typography = jakartaTypography(), content = content)
}
