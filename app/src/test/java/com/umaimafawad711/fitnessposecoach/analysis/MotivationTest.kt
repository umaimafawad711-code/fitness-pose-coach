package com.umaimafawad711.fitnessposecoach.analysis

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MotivationTest {

    @Test
    fun exactlyOnTarget_isAchieved() {
        val m = Motivation.forSummary("Sam", 50, 50)
        assertTrue(m.achieved)
        assertEquals("Perfect Sam! You achieved your daily target!", m.headline)
    }

    @Test
    fun aboveTarget_isAchieved() {
        assertTrue(Motivation.forSummary("Sam", 80, 50).achieved)
    }

    @Test
    fun closeToTarget_saysAlmostThere() {
        val m = Motivation.forSummary("Sam", 40, 50)
        assertFalse(m.achieved)
        assertEquals("Almost there, Sam!", m.headline)
        assertTrue(m.body.startsWith("10 more reps"))
    }

    @Test
    fun halfway_saysGoodProgress() {
        assertEquals("Good progress, Sam!", Motivation.forSummary("Sam", 25, 50).headline)
    }

    @Test
    fun justStarted_saysEveryRepCounts() {
        assertEquals("Every rep counts, Sam!", Motivation.forSummary("Sam", 5, 50).headline)
    }

    @Test
    fun oneRepLeft_usesSingular() {
        assertTrue(Motivation.forSummary("Sam", 49, 50).body.startsWith("1 more rep to"))
    }

    @Test
    fun zeroTarget_doesNotCrash() {
        assertFalse(Motivation.forSummary("Sam", 0, 0).achieved)
    }
}