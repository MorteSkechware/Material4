package com.lvl3234.material4.ui

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.spring
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.lvl3234.material4.state.DevModeController

/** Valores de tokens/material4-tokens.json. Um teste falha se os dois divergirem. */
object Material4Tokens {
    const val ThemeName = "material4-dark-neon"

    val Surface = Color(0xFF0E1117)
    val SurfaceContainer = Color(0xFF161B26)
    val SurfaceElevated = Color(0xFF1F2736)
    val Primary = Color(0xFF2EE6A6)
    val Secondary = Color(0xFF7C5CFF)
    val Error = Color(0xFFFF3B30)
    val Outline = Color(0xFF2E3A52)

    /** Cores com o nome usado no código, para o painel de tokens. */
    val Colors = listOf(
        "Surface" to Surface,
        "SurfaceContainer" to SurfaceContainer,
        "SurfaceElevated" to SurfaceElevated,
        "Outline" to Outline,
        "Primary" to Primary,
        "Secondary" to Secondary,
        "Error" to Error
    )

    val SheetShape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp)
    const val RotaryDamping = 0.82f

    /** Mola única dos movimentos do Material 4 (unified_physics). */
    fun <T> motion(): SpringSpec<T> = spring(RotaryDamping, Spring.StiffnessMediumLow)

    /** Mola sem balanço, para cor e transparência. */
    fun <T> effects(): SpringSpec<T> = spring(Spring.DampingRatioNoBouncy, Spring.StiffnessMedium)
}

// Cores de texto: não estão no JSON, foram escolhidas pelo contraste com as cores acima.
internal val TextPrimary = Color(0xFFF1F5F9)
internal val TextSecondary = Color(0xFF94A3B8)
internal val OnPrimary = Color(0xFF061018)
internal val OnSecondary = Color(0xFF000000)
internal val OnError = Color(0xFF000000)

private val DarkNeon = darkColorScheme(
    primary = Material4Tokens.Primary,
    onPrimary = OnPrimary,
    secondary = Material4Tokens.Secondary,
    onSecondary = OnSecondary,
    secondaryContainer = Material4Tokens.Outline,
    onSecondaryContainer = TextPrimary,
    error = Material4Tokens.Error,
    onError = OnError,
    background = Material4Tokens.Surface,
    onBackground = TextPrimary,
    surface = Material4Tokens.Surface,
    onSurface = TextPrimary,
    onSurfaceVariant = TextSecondary,
    surfaceContainerLow = Material4Tokens.SurfaceContainer,
    surfaceContainer = Material4Tokens.SurfaceContainer,
    surfaceContainerHigh = Material4Tokens.SurfaceElevated,
    surfaceContainerHighest = Material4Tokens.SurfaceElevated,
    outline = Material4Tokens.Outline,
    outlineVariant = Material4Tokens.Outline
)

/** Títulos com mais peso que os do Material 3, para guiar o olhar. Textos corridos não mudam. */
private val Emphasized = Typography().run {
    copy(
        displayLarge = displayLarge.copy(fontWeight = FontWeight.Bold),
        displayMedium = displayMedium.copy(fontWeight = FontWeight.Bold),
        displaySmall = displaySmall.copy(fontWeight = FontWeight.Bold),
        headlineLarge = headlineLarge.copy(fontWeight = FontWeight.Bold),
        headlineMedium = headlineMedium.copy(fontWeight = FontWeight.Bold),
        headlineSmall = headlineSmall.copy(fontWeight = FontWeight.Bold),
        titleLarge = titleLarge.copy(fontWeight = FontWeight.SemiBold),
        titleMedium = titleMedium.copy(fontWeight = FontWeight.SemiBold),
        titleSmall = titleSmall.copy(fontWeight = FontWeight.SemiBold),
        labelLarge = labelLarge.copy(fontWeight = FontWeight.SemiBold)
    )
}

@Composable
fun Material4Theme(content: @Composable () -> Unit) {
    val tier by DevModeController.tierConfig.collectAsState()
    MaterialTheme(colorScheme = DarkNeon, typography = Emphasized) {
        CompositionLocalProvider(LocalM4Glow provides tier.enableBlur, content = content)
    }
}
