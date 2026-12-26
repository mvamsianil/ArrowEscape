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
            b.shown()
            assertFalse(b.near)
        }
    }

    @Test
    fun withoutAnAdItStaysDue() {
        val b = AdBreak(3)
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
