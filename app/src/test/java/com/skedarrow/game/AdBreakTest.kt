package com.skedarrow.game

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AdBreakTest {

    @Test
    fun anAdIsDueAfterEveryFiveGames() {
        val b = AdBreak()
        repeat(3) { round ->
            repeat(4) { b.gameFinished() }
            assertFalse("round $round", b.due)
            assertTrue("loaded during the fifth game", b.near)
            b.gameFinished()
            assertTrue("round $round", b.due)
            b.shown()
            assertFalse(b.near)
        }
    }

    @Test
    fun withoutAnAdItStaysDue() {
        val b = AdBreak(5)
        b.gameFinished()
        assertTrue(b.due)
        b.shown()
        assertEquals("missed ads don't pile up", 0, b.games)
    }

    @Test
    fun badStoredValuesAreCorrected() {
        assertEquals(0, AdBreak(-3).games)
    }
}
