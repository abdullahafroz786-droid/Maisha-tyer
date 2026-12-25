package com.example.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

@Immutable
data class MaishaSemanticColors(
    val profit: Color,
    val profitContainer: Color,
    val onProfitContainer: Color,
    val warning: Color,
    val warningContainer: Color,
    val onWarningContainer: Color,
    val danger: Color,
    val dangerContainer: Color,
    val onDangerContainer: Color,
    val navyHero: Color,
    val navyHeroEnd: Color
)

private val LightSemanticColors = MaishaSemanticColors(
    profit = EmeraldProfit,
    profitContainer = EmeraldContainer,
    onProfitContainer = OnEmeraldContainer,
    warning = AmberSecondary,
    warningContainer = AmberContainer,
    onWarningContainer = OnAmberContainer,
    danger = CrimsonAlert,
    dangerContainer = CrimsonContainer,
    onDangerContainer = OnCrimsonContainer,
    navyHero = NavyPrimary,
    navyHeroEnd = NavyPrimaryLight
)

private val DarkSemanticColors = MaishaSemanticColors(
    profit = EmeraldDarkTertiary,
    profitContainer = Color(0xFF0A3327),
    onProfitContainer = Color(0xFFA7F3D0),
    warning = AmberDarkSecondary,
    warningContainer = Color(0xFF3F2605),
    onWarningContainer = Color(0xFFFDE68A),
    danger = Color(0xFFF87171),
    dangerContainer = Color(0xFF451414),
    onDangerContainer = Color(0xFFFECACA),
    navyHero = Color(0xFF102A43),
    navyHeroEnd = Color(0xFF1E3A5F)
)

val LocalMaishaColors = staticCompositionLocalOf { LightSemanticColors }

private val LightColorScheme = lightColorScheme(
    primary = NavyPrimary,
    onPrimary = Color.White,
    primaryContainer = NavyPrimaryContainer,
    onPrimaryContainer = OnNavyPrimaryContainer,
    secondary = AmberSecondary,
    onSecondary = Color.White,
    secondaryContainer = AmberContainer,
    onSecondaryContainer = OnAmberContainer,
    tertiary = EmeraldProfit,
    onTertiary = Color.White,
    tertiaryContainer = EmeraldContainer,
    onTertiaryContainer = OnEmeraldContainer,
    error = CrimsonAlert,
    onError = Color.White,
    errorContainer = CrimsonContainer,
    onErrorContainer = OnCrimsonContainer,
    background = SurfaceBgLight,
    onBackground = TextPrimaryLight,
    surface = SurfaceCardLight,
    onSurface = TextPrimaryLight,
    surfaceVariant = SurfaceVariantLight,
    onSurfaceVariant = TextSecondaryLight,
    outline = OutlineLight
)

private val DarkColorScheme = darkColorScheme(
    primary = NavyDarkPrimary,
    onPrimary = Color(0xFF07192B),
    primaryContainer = Color(0xFF1A3A57),
    onPrimaryContainer = Color(0xFFD6E4F2),
    secondary = AmberDarkSecondary,
    onSecondary = Color(0xFF3B1E02),
    secondaryContainer = Color(0xFF4A2C06),
    onSecondaryContainer = Color(0xFFFDE68A),
    tertiary = EmeraldDarkTertiary,
    onTertiary = Color(0xFF052E16),
    tertiaryContainer = Color(0xFF0A3D2E),
    onTertiaryContainer = Color(0xFFA7F3D0),
    error = Color(0xFFF87171),
    onError = Color(0xFF450A0A),
    errorContainer = Color(0xFF5C1515),
    onErrorContainer = Color(0xFFFECACA),
    background = SurfaceBgDark,
    onBackground = TextPrimaryDark,
    surface = SurfaceCardDark,
    onSurface = TextPrimaryDark,
    surfaceVariant = SurfaceVariantDark,
    onSurfaceVariant = TextSecondaryDark,
    outline = OutlineDark
)

val AppShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun MaishaTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val semanticColors = if (darkTheme) DarkSemanticColors else LightSemanticColors
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = !darkTheme
            }
        }
    }

    CompositionLocalProvider(LocalMaishaColors provides semanticColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = AppTypography,
            shapes = AppShapes,
            content = content
        )
    }
}
