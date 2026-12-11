package com.crossthreads.bible.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf

val LocalThemeMode = staticCompositionLocalOf { ThemeMode.DARK }
val LocalFontSizeSp = staticCompositionLocalOf { 18f }

val LightColorScheme: ColorScheme = lightColorScheme(
    primary = AntiqueGold,
    onPrimary = LightBackground,
    primaryContainer = LightSurfaceVariant,
    onPrimaryContainer = LightOnBackground,
    secondary = AmberGoldDark,
    onSecondary = LightBackground,
    background = LightBackground,
    onBackground = LightOnBackground,
    surface = LightSurface,
    onSurface = LightOnSurface,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = LightSecondaryText,
    outline = LightBorder
)

val SepiaColorScheme: ColorScheme = lightColorScheme(
    primary = AntiqueGold,
    onPrimary = SepiaBackground,
    primaryContainer = SepiaSurfaceVariant,
    onPrimaryContainer = SepiaOnBackground,
    secondary = AmberGoldDark,
    onSecondary = SepiaBackground,
    background = SepiaBackground,
    onBackground = SepiaOnBackground,
    surface = SepiaSurface,
    onSurface = SepiaOnSurface,
    surfaceVariant = SepiaSurfaceVariant,
    onSurfaceVariant = SepiaSecondaryText,
    outline = SepiaBorder
)

val MidnightColorScheme: ColorScheme = darkColorScheme(
    primary = AntiqueGold,
    onPrimary = MidnightBackground,
    primaryContainer = MidnightSurfaceVariant,
    onPrimaryContainer = MidnightOnBackground,
    secondary = AmberGoldLight,
    onSecondary = MidnightBackground,
    background = MidnightBackground,
    onBackground = MidnightOnBackground,
    surface = MidnightSurface,
    onSurface = MidnightOnSurface,
    surfaceVariant = MidnightSurfaceVariant,
    onSurfaceVariant = MidnightSecondaryText,
    outline = MidnightBorder
)

@Composable
fun CrossThreadsTheme(
    themeMode: ThemeMode = ThemeMode.DARK,
    fontSizeSp: Float = 18f,
    content: @Composable () -> Unit
) {
    val colorScheme = when (themeMode) {
        ThemeMode.LIGHT -> LightColorScheme
        ThemeMode.SEPIA -> SepiaColorScheme
        ThemeMode.DARK -> MidnightColorScheme
    }

    CompositionLocalProvider(
        LocalThemeMode provides themeMode,
        LocalFontSizeSp provides fontSizeSp
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            content = content
        )
    }
}
