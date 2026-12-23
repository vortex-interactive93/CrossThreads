package com.crossthreads.bible.ui.reader

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

class SoundscapeSynthEngineTest {

    @Test
    fun fromIdFallsBackToOff() {
        assertEquals(AmbientSoundscape.SOFT_RAIN, AmbientSoundscape.fromId("SOFT_RAIN"))
        assertEquals(AmbientSoundscape.WARM_HEARTH, AmbientSoundscape.fromId("WARM_HEARTH"))
        assertEquals(AmbientSoundscape.SCRIPTORIUM_PAD, AmbientSoundscape.fromId("SCRIPTORIUM_PAD"))
        assertEquals(AmbientSoundscape.QUIET_STREAM, AmbientSoundscape.fromId("QUIET_STREAM"))
        assertEquals(AmbientSoundscape.OFF, AmbientSoundscape.fromId(null))
        assertEquals(AmbientSoundscape.OFF, AmbientSoundscape.fromId("UNKNOWN"))
    }

    @Test
    fun offSoundscapeProducesSilence() {
        val engine = SoundscapeSynthEngine()
        val buffer = ShortArray(1024)
        engine.fillPcm16Buffer(AmbientSoundscape.OFF, buffer, volume = 0.8f, targetActive = true)
        assertTrue(buffer.all { it == 0.toShort() })
        assertTrue(engine.isSilent)
    }

    @Test
    fun activeSoundscapesStayBoundedWithoutClippingAndFadeToSilence() {
        val modes = AmbientSoundscape.entries.filter { it != AmbientSoundscape.OFF }
        for (mode in modes) {
            val engine = SoundscapeSynthEngine()
            val buffer = ShortArray(2048)

            var hasNonZero = false
            repeat(6) {
                engine.fillPcm16Buffer(mode, buffer, volume = 0.75f, targetActive = true)
                for (sample in buffer) {
                    assertTrue("Sample out of bounds for $mode: $sample", abs(sample.toInt()) <= 29000)
                    if (sample != 0.toShort()) hasNonZero = true
                }
            }
            assertTrue("Expected non-zero audio for $mode", hasNonZero)
            assertFalse("Expected engine active for $mode", engine.isSilent)

            // Fade out smoothly until silent
            repeat(12) {
                engine.fillPcm16Buffer(mode, buffer, volume = 0.75f, targetActive = false)
            }
            assertTrue("Expected fade-out silence for $mode", engine.isSilent)
        }
    }
}
