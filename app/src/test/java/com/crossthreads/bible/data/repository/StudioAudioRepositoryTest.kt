package com.crossthreads.bible.data.repository

import org.junit.Assert.assertEquals
import org.junit.Test

class StudioAudioRepositoryTest {

    @Test
    fun buildChapterUrl_formatsCanonicalR2Path() {
        assertEquals(
            "https://pub-a74df8e6f94c4fba819a4703112d37bf.r2.dev/bsb_hays/JHN/4.m4a",
            StudioAudioRepository.buildChapterUrl("JHN", 4)
        )
    }

    @Test
    fun buildChapterUrl_normalizesCaseAndWhitespace() {
        assertEquals(
            "https://pub-a74df8e6f94c4fba819a4703112d37bf.r2.dev/bsb_hays/GEN/1.m4a",
            StudioAudioRepository.buildChapterUrl(" gen ", 1)
        )
    }

    @Test
    fun cacheFileName_normalizesBookId() {
        assertEquals("1SA_17.m4a", StudioAudioRepository.cacheFileName("1SA", 17))
        assertEquals("PSA_119.m4a", StudioAudioRepository.cacheFileName(" psa ", 119))
    }

    @Test
    fun formatDurationMs_handlesZeroMinutesAndLongChapters() {
        assertEquals("0:00", StudioAudioRepository.formatDurationMs(-500))
        assertEquals("0:00", StudioAudioRepository.formatDurationMs(0))
        assertEquals("3:05", StudioAudioRepository.formatDurationMs(185_000))
        assertEquals("61:01", StudioAudioRepository.formatDurationMs(3_661_000))
    }

    @Test
    fun formatCacheSize_formatsBytesKbAndMb() {
        assertEquals("0 MB", StudioAudioRepository.formatCacheSize(0L))
        assertEquals("5.0 KB", StudioAudioRepository.formatCacheSize(5L * 1024L))
        assertEquals("512 KB", StudioAudioRepository.formatCacheSize(512L * 1024L))
        assertEquals("1.4 MB", StudioAudioRepository.formatCacheSize((1.4 * 1024 * 1024).toLong()))
        assertEquals("142 MB", StudioAudioRepository.formatCacheSize(142L * 1024L * 1024L))
    }
}
