package com.skedarrow.game

import org.junit.Assert.assertEquals
import org.junit.Test

class WinStreakTest {

    @Test
    fun winsAddUpAndGivingUpEndsTheStreak() {
        val s = WinStreak()
        repeat(3) { s.won() }
        assertEquals(3, s.current)
        s.ended()
        assertEquals(0, s.current)
        s.won()
        assertEquals(1, s.current)
        assertEquals("the best one is kept", 3, s.best)
    }

    @Test
    fun aRestoredStreakGoesOn() {
        val s = WinStreak(current = 7, best = 7)
        s.won()
        assertEquals(8, s.current)
        assertEquals(8, s.best)
    }

    @Test
    fun harderLevelsAllowTwoAds() {
        assertEquals(listOf(1, 1, 2, 2, 2), Tier.entries.map(::adLimit))
    }

    @Test
    fun badStoredValuesAreCorrected() {
        assertEquals(0, WinStreak(current = -2).current)
        assertEquals(5, WinStreak(current = 5, best = 1).best)
    }
}
