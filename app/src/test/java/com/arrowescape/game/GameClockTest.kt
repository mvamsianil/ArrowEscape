package com.arrowescape.game

import org.junit.Assert.assertEquals
import org.junit.Test

class GameClockTest {

    @Test
    fun onlyCountsWhileRunning() {
        var now = 1_000L
        val clock = GameClock { now }
        now += 500
        assertEquals(0, clock.elapsed)
        clock.running = true
        now += 2_000
        assertEquals(2_000, clock.elapsed)
        clock.running = true // no effect
        now += 1_000
        clock.running = false
        now += 60_000 // paused
        assertEquals(3_000, clock.elapsed)
        clock.running = true
        now += 250
        assertEquals(3_250, clock.elapsed)
    }

    @Test
    fun resetContinuesFromASavedTime() {
        var now = 0L
        val clock = GameClock { now }
        clock.running = true
        now += 9_000
        clock.reset(42_000)
        assertEquals(42_000, clock.elapsed)
        now += 1_000
        assertEquals(43_000, clock.elapsed)
    }

    @Test
    fun formatsTimes() {
        assertEquals("0:00", formatTime(999))
        assertEquals("0:09.9", formatTime(9_999, tenths = true))
        assertEquals("1:23.4", formatTime(83_456, tenths = true))
        assertEquals("59:59", formatTime(3_599_999))
        assertEquals("1:00:05", formatTime(3_605_000))
        assertEquals("1 minute 1 second", spokenTime(61_000))
        assertEquals("1 hour 2 minutes 0 seconds", spokenTime(3_720_000))
    }
}
