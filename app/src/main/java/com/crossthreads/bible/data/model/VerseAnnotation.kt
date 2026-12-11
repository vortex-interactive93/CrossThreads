package com.crossthreads.bible.data.model

import androidx.compose.ui.graphics.Color

enum class HighlightColor(
    val label: String,
    val hexValue: Long,
    val composeColor: Color,
    val categoryName: String
) {
    GOLD("Gold", 0xD4AF37, Color(0xFFD4AF37), "Promises"),
    SAGE("Sage", 0x7F9A65, Color(0xFF7F9A65), "Wisdom & Growth"),
    SAPPHIRE("Sapphire", 0x5A82A6, Color(0xFF5A82A6), "Truth & Grace"),
    ROSE("Rose", 0xA85865, Color(0xFFA85865), "Mercy & Covenant")
}

data class VerseAnnotation(
    val canonicalKey: String,
    val highlightColor: HighlightColor? = null,
    val noteText: String = "",
    val updatedAt: Long = System.currentTimeMillis()
)
