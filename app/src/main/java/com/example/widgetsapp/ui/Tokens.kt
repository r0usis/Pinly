@file:OptIn(androidx.compose.ui.text.ExperimentalTextApi::class)

package com.example.widgetsapp.ui

import androidx.compose.material3.Typography
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import com.example.widgetsapp.R

/**
 * Único lugar com cores, raios e fonte do app (redesign). Nada de hex solto nos componentes:
 * as telas usam [Tk] (ou o MaterialTheme, que é montado a partir dele) e os widgets usam [Tk] via paletteFor().
 */
object Tk {
    // Valores ARGB (Long) — usados no modelo/DataStore, que guarda cores como Long
    const val BG = 0xFFFFF4F6L
    const val SURFACE = 0xFFFFFFFFL
    const val BORDER = 0xFFF6D5DFL
    const val BORDER_STRONG = 0xFFF0C9D6L
    const val SOFT = 0xFFFFE3EAL
    const val PRIMARY = 0xFFB83A72L
    const val DEEP = 0xFF9E1050L
    const val ACCENT = 0xFFD2412CL
    const val INK = 0xFF2A1520L
    const val INK_SOFT = 0xFF4A2E3BL
    const val MUTED = 0xFF7A5866L
    const val ON_PRIMARY_SOFT = 0xFFFFE0ECL
    const val ON_DEEP_SOFT = 0xFFFFD6E6L
    const val QUOTE_ICON = 0xFFFF9EC4L
    const val SOFT_INK = 0xFF5A1638L      // texto sobre `soft`
    const val SOFT_SUB = 0xFF7A3556L
    const val WATER = 0xFF2F5E9EL
    const val WATER_BG = 0xFFEAF2FDL
    const val WATER_EMPTY = 0xFFC9DCF5L
    const val WATER_INK = 0xFF1D3E6EL
    const val DOT_CONTAGEM = PRIMARY
    const val DOT_NOTA = 0xFF4A86D9L
    const val DOT_ROTINA = 0xFF2E8B6EL
    const val DOT_FERIADO = 0xFFC26A00L
    const val MOOD_BAD = 0xFFE5736FL
    const val MOOD_OK = 0xFFF0B34AL
    const val MOOD_GOOD = 0xFF4CAF8AL
    const val DOT_ANIVERSARIO = 0xFF8E44ADL
    const val HOLIDAY_TEXT = 0xFFA34A00L
    const val WEATHER_TOP = 0xFF3E7BD0L
    const val WEATHER_BOTTOM = 0xFF8EC5F5L

    // Bichinho virtual: desenho (mesmas cores no claro e no escuro)
    const val PET_CAT_BODY = 0xFFF2A36BL
    const val PET_CAT_DARK = 0xFFE0884CL     // rabo, listras
    const val PET_CAT_LIGHT = 0xFFFDDCBFL    // barriga, patas
    const val PET_CAT_INNER = 0xFFFFB8CCL    // orelha por dentro
    const val PET_DOG_BODY = 0xFFE6B98AL
    const val PET_DOG_DARK = 0xFFA8703FL     // orelhas
    const val PET_DOG_LIGHT = 0xFFF9EAD9L    // focinho
    const val PET_DOG_SPOT = 0xFFCF9A63L
    const val PET_TONGUE = 0xFFFF7FA3L
    const val PET_FISH_BODY = 0xFFFF8FB1L
    const val PET_FISH_DARK = 0xFFF0628DL    // cauda, nadadeiras
    const val PET_FISH_LIGHT = 0xFFFFC8D8L   // listras
    const val PET_FISH_CHEEK = 0xFFE2386EL   // usado com 35%
    const val PET_CHEEK = 0xFFFF6F98L        // usado com 40%
    // Bichinho virtual: fundos por espécie (o peixe usa os de água)
    const val PET_CAT_EMPTY = 0xFFF3C3D3L    // copinho vazio do gato (fundo SOFT, texto SOFT_INK, destaque PRIMARY)
    const val PET_DOG_BG = 0xFFE2F3EBL
    const val PET_DOG_INK = 0xFF1F4D3EL      // destaque do cachorro = DOT_ROTINA
    const val PET_DOG_EMPTY = 0xFFBFE0D2L
    const val PET_GONE_BG = 0xFFEFE7E9L
    const val PET_GONE_INK = 0xFF5E4D54L
    const val PET_GONE_TEXT = 0xFF6E5C63L
    const val PET_GONE_SUB = 0xFF8F7F85L
    const val PET_GONE_BORDER = 0xFFD9C9CFL
    const val PET_CUP_EMPTY = 0xFFF3D0DBL    // copinho vazio nas linhas do app
    // Bichinho virtual: palco no app
    const val PET_STAGE_FISH_TOP = 0xFFD3E5FBL
    const val PET_SAND = 0xFFF4E6C9L
    const val PET_SAND_STONE = 0xFFD9C6A0L
    const val PET_SAND_STONE_2 = 0xFFE3D2AEL
    const val PET_CUSHION = 0xFFF7C6D5L
    const val PET_RUG = 0xFFC7E6D7L
    const val PET_BALL = 0xFFF2B544L
    // Bichinho virtual: reações
    const val PET_HEART = 0xFFFF5C8AL
    const val PET_CRUMB = 0xFFC9782FL
    const val PET_CRUMB_LIGHT = 0xFFE39A4FL

    // Modo escuro (derivado do mesmo rosa)
    const val DARK_BG = 0xFF1E0F17L
    const val DARK_SURFACE = 0xFF2A1520L
    const val DARK_BORDER = 0xFF4A2E3BL
    const val DARK_TEXT = 0xFFFFF4F6L
    const val DARK_MUTED = 0xFFC9A3B3L

    fun c(v: Long) = Color(v)
    val bg = Color(BG); val surface = Color(SURFACE); val border = Color(BORDER); val borderStrong = Color(BORDER_STRONG)
    val soft = Color(SOFT); val primary = Color(PRIMARY); val deep = Color(DEEP); val accent = Color(ACCENT)
    val ink = Color(INK); val inkSoft = Color(INK_SOFT); val muted = Color(MUTED)

    // Forma e espaço
    const val RADIUS_CARD = 28
    const val RADIUS_MINI = 20
    const val PAD_CARD = 20
    const val GAP = 14
    const val MARGIN = 16
}

/** Plus Jakarta Sans (fonte variável embutida em res/font). */
val Jakarta = FontFamily(
    listOf(400, 500, 600, 700, 800).map { w ->
        Font(R.font.plus_jakarta_sans, FontWeight(w), variationSettings = FontVariation.Settings(FontVariation.weight(w)))
    },
)

fun jakartaTypography(base: Typography = Typography()) = base.copy(
    displayLarge = base.displayLarge.copy(fontFamily = Jakarta), displayMedium = base.displayMedium.copy(fontFamily = Jakarta),
    displaySmall = base.displaySmall.copy(fontFamily = Jakarta), headlineLarge = base.headlineLarge.copy(fontFamily = Jakarta),
    headlineMedium = base.headlineMedium.copy(fontFamily = Jakarta), headlineSmall = base.headlineSmall.copy(fontFamily = Jakarta),
    titleLarge = base.titleLarge.copy(fontFamily = Jakarta), titleMedium = base.titleMedium.copy(fontFamily = Jakarta),
    titleSmall = base.titleSmall.copy(fontFamily = Jakarta), bodyLarge = base.bodyLarge.copy(fontFamily = Jakarta),
    bodyMedium = base.bodyMedium.copy(fontFamily = Jakarta), bodySmall = base.bodySmall.copy(fontFamily = Jakarta),
    labelLarge = base.labelLarge.copy(fontFamily = Jakarta), labelMedium = base.labelMedium.copy(fontFamily = Jakarta),
    labelSmall = base.labelSmall.copy(fontFamily = Jakarta),
)
