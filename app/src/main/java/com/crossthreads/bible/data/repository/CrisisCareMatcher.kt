package com.crossthreads.bible.data.repository

import java.util.Locale

/**
 * Pure Kotlin offline detector for crisis and self-harm queries so CrossThreads can
 * immediately surface compassionate 988 Suicide & Crisis Lifeline support alongside Scripture.
 */
object CrisisCareMatcher {

    private val crisisPhrases = listOf(
        "suicide",
        "suicidal",
        "kill myself",
        "end my life",
        "ending my life",
        "want to die",
        "wanna die",
        "wish i were dead",
        "wish i was dead",
        "self harm",
        "self-harm",
        "hurt myself",
        "hurting myself",
        "cut myself",
        "no reason to live",
        "better off dead",
        "take my own life"
    )

    fun isCrisisQuery(query: String): Boolean {
        val clean = query.trim().lowercase(Locale.US)
        if (clean.length < 4) return false
        return crisisPhrases.any { phrase -> clean.contains(phrase) }
    }
}
