package com.crossthreads.bible.ui.theme

import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

fun Modifier.scriptoriumBackground(themeMode: ThemeMode): Modifier = drawWithCache {
    val glowColor = when (themeMode) {
        ThemeMode.DARK -> Color(0xFFD4AF37).copy(alpha = 0.07f)
        ThemeMode.LIGHT -> Color(0xFFD4AF37).copy(alpha = 0.09f)
        ThemeMode.SEPIA -> Color(0xFFB8860B).copy(alpha = 0.09f)
    }

    val baseColor = when (themeMode) {
        ThemeMode.DARK -> MidnightBackground
        ThemeMode.LIGHT -> LightBackground
        ThemeMode.SEPIA -> SepiaBackground
    }

    val radius = size.maxDimension * 0.75f
    val centerOffset = Offset(size.width * 0.5f, 0f)

    val radialBrush = Brush.radialGradient(
        colors = listOf(glowColor, Color.Transparent),
        center = centerOffset,
        radius = radius
    )

    onDrawBehind {
        drawRect(baseColor)
        drawRect(radialBrush)
    }
}
