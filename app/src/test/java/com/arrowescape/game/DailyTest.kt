package com.arrowescape.game

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class DailyTest {

    private val start = LocalDate.of(2026, 12, 21).toEpochDay() // a Monday

    private fun print(b: Board) = b.arrows().joinToString { "${it.x},${it.y},${it.dir}" }

    @Test
    fun aYearOfPuzzlesIsSolvableAndDifferent() {
        val boards = (start until start + 366).map { day ->
            val b = LevelGenerator.generate(Daily.level(day))
            assertTrue("day $day is not solvable", b.analyze() != null)
            assertEquals(Daily.tier(day).size, b.cols)
            print(b)
        }
        assertEquals(boards.size, boards.toSet().size)
    }

    @Test
    fun sameDayGivesTheSameBoard() {
        for (day in start until start + 7) {
            assertEquals(print(LevelGenerator.generate(Daily.level(day))), print(LevelGenerator.generate(Daily.level(day))))
        }
        assertNotEquals(print(LevelGenerator.generate(Daily.level(start))), print(LevelGenerator.generate(1)))
    }

    @Test
    fun tierFollowsTheWeekday() {
        assertEquals(
            listOf(Tier.EASY, Tier.MEDIUM, Tier.MEDIUM, Tier.HARD, Tier.HARD, Tier.SUPER_HARD, Tier.SUPER_HARD),
            (start until start + 7).map { Tier.of(Daily.level(it)) }
        )
        assertEquals("21 Dec", Daily.date(Daily.day(Daily.level(start))))
    }

    @Test
    fun streakCountsConsecutiveDays() {
        var s = Streak(0, 0)
        for (day in 100L..104L) s = s.cleared(day, day)
        assertEquals(Streak(104, 5), s)
        assertEquals(s, s.cleared(104, 104)) // replay
        assertTrue(s.done(104))
        assertFalse(s.done(105))
        assertEquals(5, s.current(105)) // still time to continue it
        assertEquals(0, s.current(106)) // missed a day
        assertEquals(Streak(106, 1), s.cleared(106, 106))
    }

    @Test
    fun puzzleFinishedAfterMidnightStillCounts() {
        val s = Streak(100, 3)
        assertEquals(Streak(101, 4), s.cleared(101, 102))
        assertEquals(s, s.cleared(101, 103)) // too late
    }
}
