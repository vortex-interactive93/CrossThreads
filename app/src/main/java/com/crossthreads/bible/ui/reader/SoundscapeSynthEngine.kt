package com.crossthreads.bible.ui.reader

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin
import kotlin.math.tanh
import kotlin.random.Random

enum class AmbientSoundscape(
    val id: String,
    val title: String,
    val subtitle: String
) {
    OFF("OFF", "Silence", "No ambient atmosphere"),
    SOFT_RAIN("SOFT_RAIN", "Soft Rain", "Gentle rain on the scriptorium roof"),
    WARM_HEARTH("WARM_HEARTH", "Candlelit Hearth", "Warm low ember rumble & subtle crackle"),
    SCRIPTORIUM_PAD("SCRIPTORIUM_PAD", "Peaceful Pad", "Warm, soothing ambient pad for quiet prayer"),
    QUIET_STREAM("QUIET_STREAM", "Quiet Stream", "Soft flowing water & meadow breeze");

    companion object {
        fun fromId(id: String?): AmbientSoundscape = entries.firstOrNull { it.id == id } ?: OFF
    }
}

/**
 * Pure-Kotlin procedural ambient soundscape synthesizer (zero Android imports for JVM testability).
 * Produces smooth, click-free 16-bit mono PCM audio 100% offline with zero bundled media bloat.
 */
class SoundscapeSynthEngine(
    private val sampleRate: Int = 22050,
    seed: Long = 0x5C81970L
) {
    private val rng = Random(seed)

    // Smooth gain envelope for click-free start, stop, switch, and volume fades
    private var currentGain = 0f

    // Voss-McCartney 6-row pink noise state
    private val pinkRows = FloatArray(6)
    private var pinkRunningSum = 0f
    private var pinkIndex = 0

    // Filter & modulation states
    private var lp1 = 0f
    private var lp2 = 0f
    private var brownState = 0f
    private var streamBp = 0f
    private var streamLp = 0f
    private var crackleEnv = 0f
    private var crackleTone = 0f
    private var rainDropEnv = 0f

    // Phase accumulators
    private var sampleCounter = 0L
    private val padFreqs = doubleArrayOf(73.42, 110.0, 146.83, 185.0, 220.0, 293.66)
    private val padDetune = doubleArrayOf(0.18, -0.14, 0.22, -0.19, 0.16, -0.21)
    private val padWeights = floatArrayOf(0.24f, 0.20f, 0.18f, 0.12f, 0.14f, 0.08f)
    private val padPhaseA = DoubleArray(padFreqs.size)
    private val padPhaseB = DoubleArray(padFreqs.size)

    val isSilent: Boolean
        get() = currentGain < 0.0005f

    fun fillPcm16Buffer(
        soundscape: AmbientSoundscape,
        out: ShortArray,
        volume: Float,
        targetActive: Boolean
    ) {
        val safeVolume = volume.coerceIn(0f, 1f)
        val desiredGain = if (targetActive && soundscape != AmbientSoundscape.OFF) safeVolume else 0f
        val smoothCoeff = 0.0018f
        val twoPiOverSr = (2.0 * PI) / sampleRate.toDouble()

        for (i in out.indices) {
            currentGain += (desiredGain - currentGain) * smoothCoeff

            val rawSample = when (soundscape) {
                AmbientSoundscape.OFF -> 0f
                AmbientSoundscape.SOFT_RAIN -> nextSoftRainSample(twoPiOverSr)
                AmbientSoundscape.WARM_HEARTH -> nextWarmHearthSample()
                AmbientSoundscape.SCRIPTORIUM_PAD -> nextPeacefulPadSample(twoPiOverSr)
                AmbientSoundscape.QUIET_STREAM -> nextQuietStreamSample(twoPiOverSr)
            }

            val scaled = (rawSample * currentGain).coerceIn(-0.85f, 0.85f)
            out[i] = (scaled * Short.MAX_VALUE).toInt().toShort()
            sampleCounter++
        }
    }

    private fun nextWhiteNoise(): Float = rng.nextFloat() * 2f - 1f

    private fun nextPinkNoise(): Float {
        pinkIndex = (pinkIndex + 1) and 0x3F
        var row = 0
        while (row < pinkRows.size && ((pinkIndex shr row) and 1) == 0) {
            row++
        }
        if (row < pinkRows.size) {
            val newVal = nextWhiteNoise()
            pinkRunningSum -= pinkRows[row]
            pinkRows[row] = newVal
            pinkRunningSum += newVal
        }
        val white = nextWhiteNoise()
        return ((pinkRunningSum + white) * 0.18f).coerceIn(-1f, 1f)
    }

    private fun nextSoftRainSample(twoPiOverSr: Double): Float {
        val pink = nextPinkNoise()
        // Gentle 0.09 Hz rain swell
        val swell = 0.82f + 0.18f * sin(sampleCounter * twoPiOverSr * 0.09).toFloat()

        // 2-pole gentle low-pass (~950 Hz at 22050 Hz)
        val alpha = 0.24f
        lp1 += alpha * (pink - lp1)
        lp2 += alpha * (lp1 - lp2)

        // Occasional soft raindrop patters
        if (rng.nextFloat() < 0.00055f) {
            rainDropEnv = 0.12f + rng.nextFloat() * 0.16f
        }
        rainDropEnv *= 0.9965f
        val drop = nextWhiteNoise() * rainDropEnv

        return (lp2 * 0.92f + drop * 0.22f) * swell
    }

    private fun nextWarmHearthSample(): Float {
        val white = nextWhiteNoise()
        // Deep warm brown noise ember rumble (~160 Hz low-pass)
        brownState = (brownState + white * 0.022f).coerceIn(-1f, 1f)
        brownState *= 0.992f
        lp1 += 0.05f * (brownState - lp1)

        // Sparse soft hearth crackle bursts
        if (rng.nextFloat() < 0.00018f) {
            crackleEnv = 0.22f + rng.nextFloat() * 0.30f
            crackleTone = 0.30f + rng.nextFloat() * 0.40f
        }
        crackleEnv *= 0.988f
        val crackle = if (crackleEnv > 0.001f) {
            white * crackleEnv * crackleTone
        } else {
            0f
        }

        return tanh((lp1 * 2.1f + crackle * 0.55f).toDouble()).toFloat() * 0.72f
    }

    private fun nextPeacefulPadSample(twoPiOverSr: Double): Float {
        var sum = 0f
        for (idx in padFreqs.indices) {
            val baseFreq = padFreqs[idx]
            val detune = padDetune[idx]
            padPhaseA[idx] = (padPhaseA[idx] + baseFreq * twoPiOverSr) % (2.0 * PI)
            padPhaseB[idx] = (padPhaseB[idx] + (baseFreq + detune) * twoPiOverSr) % (2.0 * PI)

            val modRate = 0.05 + idx * 0.007
            val breath = 0.70f + 0.30f * sin(sampleCounter * twoPiOverSr * modRate + idx * 0.9).toFloat()
            val tone = (sin(padPhaseA[idx]) * 0.55 + sin(padPhaseB[idx]) * 0.45).toFloat()
            sum += tone * padWeights[idx] * breath
        }
        return tanh((sum * 0.95).toDouble()).toFloat() * 0.62f
    }

    private fun nextQuietStreamSample(twoPiOverSr: Double): Float {
        val pink = nextPinkNoise()
        // Oscillating soft bandpass/lowpass modulation (~450–1100 Hz)
        val wave = 0.5f + 0.5f * sin(sampleCounter * twoPiOverSr * 0.14).toFloat()
        val bubble = 0.5f + 0.5f * sin(sampleCounter * twoPiOverSr * 0.47).toFloat()
        val lpCutoff = 0.12f + 0.18f * wave + 0.05f * bubble
        streamLp += lpCutoff * (pink - streamLp)
        val hp = pink - streamLp
        streamBp += 0.22f * (hp - streamBp)

        val levelMod = 0.78f + 0.22f * abs(sin(sampleCounter * twoPiOverSr * 0.11).toFloat())
        return (streamLp * 0.78f + streamBp * 0.28f) * levelMod * 0.90f
    }
}
