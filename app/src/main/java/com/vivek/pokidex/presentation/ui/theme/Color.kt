package com.vivek.pokidex.presentation.ui.theme

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color

// Device shell
val ShellRed = Color(0xFFDC0A2D)
val ShellRedDark = Color(0xFF9E0820)
val OnShell = Color.White

// Lens
val LensBlue = Color(0xFF28AAFD)
val LensBlueDeep = Color(0xFF0B5FA5)
val LensGlow = Color(0xFF9EE3FF)
val LensRim = Color(0xFFF7F7F7)

// Indicator lights
val IndicatorRed = Color(0xFFFF3B3B)
val IndicatorYellow = Color(0xFFFFD733)
val IndicatorGreen = Color(0xFF3ACB5A)

// Screen panel and ink
val ScreenCream = Color(0xFFFFF8E7)
val ScreenCharcoal = Color(0xFF26262B)
val Ink = Color(0xFF1A1A1A)
val InkSoft = Color(0xFF4A4540)
val Paper = Color(0xFFF2EEE6)

// primaryContainer is the shell colour; PokedexShell and PokedexOpening read it from the scheme.
internal val LightColorScheme = lightColorScheme(
    primary = ShellRed,
    onPrimary = OnShell,
    primaryContainer = ShellRed,
    onPrimaryContainer = OnShell,
    secondary = LensBlueDeep,
    onSecondary = Color.White,
    secondaryContainer = LensGlow,
    onSecondaryContainer = Ink,
    tertiary = Color(0xFF7A5900),
    onTertiary = Color.White,
    tertiaryContainer = IndicatorYellow,
    onTertiaryContainer = Ink,
    background = ScreenCream,
    onBackground = Ink,
    surface = ScreenCream,
    onSurface = Ink,
    surfaceVariant = Color(0xFFF0E6D2),
    onSurfaceVariant = InkSoft,
    outline = Color(0xFF8A8072),
    outlineVariant = Color(0xFFD6CCBA),
    error = Color(0xFFB3261E),
    onError = Color.White,
    errorContainer = Color(0xFFF9DEDC),
    onErrorContainer = Color(0xFF410E0B),
)

internal val DarkColorScheme = darkColorScheme(
    primary = Color(0xFFFFB4AB),
    onPrimary = Color(0xFF690005),
    primaryContainer = ShellRedDark,
    onPrimaryContainer = OnShell,
    secondary = LensGlow,
    onSecondary = Color(0xFF00344F),
    secondaryContainer = LensBlueDeep,
    onSecondaryContainer = Color.White,
    tertiary = IndicatorYellow,
    onTertiary = Ink,
    tertiaryContainer = Color(0xFF5C4300),
    onTertiaryContainer = Color(0xFFFFE08A),
    background = Color(0xFF141416),
    onBackground = Paper,
    surface = ScreenCharcoal,
    onSurface = Paper,
    surfaceVariant = Color(0xFF3A3A40),
    onSurfaceVariant = Color(0xFFCFC8BC),
    outline = Color(0xFF8E8A84),
    outlineVariant = Color(0xFF4A4A50),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
    errorContainer = Color(0xFF93000A),
    onErrorContainer = Color(0xFFFFDAD6),
)
