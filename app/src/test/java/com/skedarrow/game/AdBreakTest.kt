package com.skedarrow.game

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AdBreakTest {

    @Test
    fun anAdIsDueAfterEveryThreeGames() {
        val b = AdBreak()
        repeat(3) { round ->
            repeat(2) { b.gameFinished() }
            assertFalse("round $round", b.due)
            assertTrue("loaded during the third game", b.near)
            b.gameFinished()
            assertTrue("round $round", b.due)
            b.shown(0)
            assertFalse(b.near)
        }
    }

    @Test
    fun withoutAnAdItStaysDue() {
        val b = AdBreak(3)
        b.gameFinished()
        assertTrue(b.due)
        b.shown(0)
        assertEquals("missed ads don't pile up", 0, b.games)
    }

    @Test
    fun badStoredValuesAreCorrected() {
        assertEquals(0, AdBreak(-3).games)
    }

    @Test
    fun zenAlsoWaitsFiveMinutesAfterTheLastAd() {
        val b = AdBreak(3, lastShown = 1_000_000)
        assertFalse(b.dueInZen(1_000_000 + AdBreak.ZEN_GAP_MS - 1))
        assertTrue(b.dueInZen(1_000_000 + AdBreak.ZEN_GAP_MS))
        assertTrue("the clock was set back", b.dueInZen(5))
        assertTrue("no ad yet", AdBreak(3).dueInZen(1_800_000_000_000))
        assertFalse("too few games", AdBreak(2).dueInZen(1_800_000_000_000))
    }
}
