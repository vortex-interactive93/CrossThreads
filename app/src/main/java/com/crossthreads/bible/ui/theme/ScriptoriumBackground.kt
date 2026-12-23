package com.crossthreads.bible.ui.theme

import androidx.compose.ui.Modifier

/**
 * Applies the tactile Scriptorium surface (AGSL micro-vellum grain + candlelit vignette on API 33+,
 * radial gradient fallback on API 26–32).
 */
fun Modifier.scriptoriumBackground(themeMode: ThemeMode): Modifier =
    this.scriptoriumVellumBackground(themeMode)
