package com.crossthreads.bible

import com.crossthreads.bible.data.repository.ThreadConnectionClassifier
import com.crossthreads.bible.data.repository.ThreadConnectionType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ThreadConnectionClassifierTest {

    @Test
    fun explicitQuote_worksBidirectionally() {
        val ntToOt = ThreadConnectionClassifier.classify("MAT 4:4", "DEU 8:3", votes = 50)
        assertEquals(ThreadConnectionType.DIRECT_QUOTE, ntToOt.type)
        assertEquals("Direct OT Quote", ntToOt.label)
        assertTrue(ntToOt.isProminent)

        val otToNt = ThreadConnectionClassifier.classify("ISA 53:5", "1PE 2:24", votes = 50)
        assertEquals(ThreadConnectionType.DIRECT_QUOTE, otToNt.type)
        assertEquals("Quoted in NT", otToNt.label)
        assertTrue(otToNt.isProminent)
    }

    @Test
    fun verbatimFiveWordOverlap_detectsUnlistedCrossTestamentQuote() {
        val otText = "The LORD has anointed me to proclaim good news to the poor and bind up the brokenhearted."
        val ntText = "Jesus read aloud: He has anointed me to proclaim good news to the poor today."
        val result = ThreadConnectionClassifier.classify(
            originCanonicalKey = "LUK 9:99",
            targetCanonicalKey = "ISA 99:1",
            votes = 5,
            originText = ntText,
            targetText = otText
        )
        assertEquals(ThreadConnectionType.DIRECT_QUOTE, result.type)
        assertEquals("Direct OT Quote", result.label)
    }

    @Test
    fun crossTestamentHighVotes_classifiesAsAllusionOrEcho() {
        val ntToOt = ThreadConnectionClassifier.classify("JHN 1:1", "GEN 1:1", votes = 150)
        assertEquals(ThreadConnectionType.ALLUSION_ECHO, ntToOt.type)
        assertEquals("OT Allusion", ntToOt.label)
        assertTrue(ntToOt.isProminent)

        val otToNt = ThreadConnectionClassifier.classify("GEN 1:1", "JHN 1:1", votes = 150)
        assertEquals(ThreadConnectionType.ALLUSION_ECHO, otToNt.type)
        assertEquals("NT Echo", otToNt.label)
    }

    @Test
    fun gospelParallel_andLowVoteThematicLink() {
        val gospel = ThreadConnectionClassifier.classify("MAT 14:19", "MRK 6:41", votes = 60)
        assertEquals(ThreadConnectionType.GOSPEL_PARALLEL, gospel.type)
        assertEquals("Gospel Parallel", gospel.label)
        assertTrue(gospel.isProminent)

        val thematic = ThreadConnectionClassifier.classify("ROM 8:28", "EPH 1:11", votes = 12)
        assertEquals(ThreadConnectionType.THEMATIC, thematic.type)
        assertEquals("Thematic Link", thematic.label)
        assertFalse(thematic.isProminent)
    }

    @Test
    fun aliasBookIds_normalizeCorrectly() {
        val otParallel = ThreadConnectionClassifier.classify("EZE 36:26", "JER 31:33", votes = 80)
        assertEquals(ThreadConnectionType.TESTAMENT_PARALLEL, otParallel.type)
        assertEquals("OT Parallel", otParallel.label)
    }
}
