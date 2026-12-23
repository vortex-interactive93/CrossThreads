package com.crossthreads.bible.ui.reader

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ThreadRelationshipTest {

    @Test
    fun isOldTestament_handlesAliasBookIdsAndNewTestament() {
        assertTrue(isOldTestament("GEN"))
        assertTrue(isOldTestament("eze"))
        assertTrue(isOldTestament("EZK"))
        assertTrue(isOldTestament("jnh"))
        assertTrue(isOldTestament("JON"))
        assertFalse(isOldTestament("MAT"))
        assertFalse(isOldTestament("JHN"))
        assertFalse(isOldTestament("REV"))
    }

    @Test
    fun getThreadRelationshipBadge_labelsDirectionAndKeyThreshold() {
        assertEquals(Pair("NT Fulfillment", false), getThreadRelationshipBadge("ISA", "MAT", 40))
        assertEquals(Pair("NT Fulfillment · Key Thread", true), getThreadRelationshipBadge("GEN", "ROM", 100))
        assertEquals(Pair("OT Shadow · Key Thread", true), getThreadRelationshipBadge("JHN", "NUM", 150))
        assertEquals(Pair("OT Parallel", false), getThreadRelationshipBadge("PSA", "PRO", 20))
        assertEquals(Pair("NT Parallel", false), getThreadRelationshipBadge("ROM", "GAL", 99))
    }
}
