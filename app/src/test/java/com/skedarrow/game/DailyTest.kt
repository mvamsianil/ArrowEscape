package com.skedarrow.game

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class DailyTest {

    private val start = LocalDate.of(2026, 12, 21).toEpochDay() // a Monday

    private fun print(b: Board) = b.arrows().joinToString { "${it.x},${it.y},${it.dir},${it.plane}" }

    @Test
    fun everyPuzzleIsOneOfTheLevels() {
        for (day in start until start + 14) {
            val n = Daily.puzzle(day)
            assertTrue("day $day has level $n", n in 1..LevelPlan.CORE)
            assertEquals(print(LevelGenerator.generate(n)), print(LevelGenerator.generate(Daily.level(day))))
        }
    }

    @Test
    fun puzzlesFollowTheWeekAndDontRepeatFor50Weeks() {
        val lastSeen = HashMap<Int, Long>()
        for (day in start - 700 until start + 3000) {
            val n = Daily.puzzle(day)
            assertEquals("day $day", Daily.tier(day), LevelPlan.tier(n))
            lastSeen.put(n, day)?.let { assertTrue("level $n came back after ${day - it} days", day - it >= 350) }
        }
        // Each of the first levels gets its turn, apart from Super Extreme ones.
        assertEquals(LevelPlan.CORE - Tier.SUPER_EXTREME.count, lastSeen.size)
    }

    /** The puzzle of a date must never change, or players would find a different one on a cleared date. */
    @Test
    fun datesKeepTheirPuzzle() {
        assertEquals(listOf(369, 320, 94, 277, 355, 114, 129), (start until start + 7).map(Daily::puzzle))
    }

    @Test
    fun sameDayGivesTheSameBoard() {
        for (day in start until start + 7) {
            assertEquals(print(LevelGenerator.generate(Daily.level(day))), print(LevelGenerator.generate(Daily.level(day))))
        }
    }

    @Test
    fun tierFollowsTheWeekday() {
        assertEquals(
            listOf(Tier.EASY, Tier.MEDIUM, Tier.MEDIUM, Tier.HARD, Tier.HARD, Tier.SUPER_HARD, Tier.EXTREME),
            (start until start + 7).map { Tier.of(Daily.level(it)) }
        )
        assertEquals("21 Dec", Daily.date(Daily.day(Daily.level(start))))
    }

    @Test
    fun tenDailyPuzzlesBuyALife() {
        assertEquals(1, Daily.POINTS)
        assertEquals(10, Daily.LIFE_PRICE)
    }

    @Test
    fun calendarStartsWithTheMonthOfTheInstall() {
        val dec1 = LocalDate.of(2026, 12, 1).toEpochDay()
        assertEquals(dec1, Daily.firstDay(null, dec1, start))
        assertEquals(dec1, Daily.firstDay(null, start, start)) // the whole month is open
        assertEquals(dec1, Daily.firstDay(dec1, start, start)) // reinstalled, progress restored
        assertEquals(dec1, Daily.firstDay(null, start + 900, start)) // clock was ahead when installed
        assertEquals(Daily.EARLIEST, Daily.firstDay(null, 0, start)) // clock was at 1970
    }

    @Test
    fun monthsHaveTheRightDays() {
        val dec = Daily.month(start)
        assertEquals("December 2026", Daily.monthName(dec))
        assertEquals(31, Daily.days(dec).count())
        assertEquals(1, Daily.weekday(Daily.days(dec).first)) // a Tuesday
        assertEquals(29, Daily.days(java.time.YearMonth.of(2028, 2)).count())
    }

    @Test
    fun streakCountsConsecutiveDays() {
        val log = DailyLog()
        for (day in 100L..104L) log.cleared(day, 3, day)
        assertEquals(5, log.streak(104))
        assertEquals(5, log.streak(105)) // still time to continue it
        assertEquals(0, log.streak(106)) // missed a day
        log.cleared(106, 1, 106)
        assertEquals(1, log.streak(106))
        assertEquals(6, log.count)
    }

    @Test
    fun yesterdayStillCountsInAnyOrder() {
        val log = DailyLog(mapOf(100L to 3))
        log.cleared(102, 3, 102)
        assertEquals(1, log.streak(102))
        log.cleared(101, 3, 102)
        assertEquals(3, log.streak(102))
    }

    @Test
    fun catchingUpMarksTheDayButNotTheStreak() {
        val log = DailyLog(mapOf(100L to 3, 102L to 3))
        assertEquals(-2, log.cleared(101, 2, 103))
        assertTrue(log.done(101))
        assertEquals(2, log.stars(101))
        assertEquals(1, log.streak(103))
        assertFalse(log.done(103))
    }

    @Test
    fun replaysKeepTheBestStarsAndTheStreak() {
        val log = DailyLog()
        log.cleared(100, 2, 100)
        assertEquals(2, log.cleared(100, 1, 120)) // worse and late: nothing lost
        assertEquals(3, log.cleared(100, 3, 120))
        assertEquals(1, log.streak(100))
        assertEquals(1, log.count)
    }

    @Test
    fun pointsStopAtTheMaximum() {
        assertEquals(1, Daily.reward(0))
        assertEquals("the last one still counts", 1, Daily.reward(Daily.MAX_POINTS - 1))
        assertEquals(0, Daily.reward(Daily.MAX_POINTS))
        assertEquals("never takes points away", 0, Daily.reward(Daily.MAX_POINTS + 5))
    }
}
