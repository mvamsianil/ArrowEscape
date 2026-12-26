package com.skedarrow.game

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime

class ReminderTest {
    private val today = LocalDate.of(2027, 3, 24).toEpochDay()

    private fun at(h: Int, m: Int = 0, zone: String = "Asia/Kolkata", day: Long = today): ZonedDateTime =
        LocalDate.ofEpochDay(day).atTime(h, m).atZone(ZoneId.of(zone))

    /** [n] puzzles of March, cleared late so they don't make a streak, or in time. */
    private fun log(n: Int, late: Boolean = true) =
        DailyLog((0 until n).associate { LocalDate.of(2027, 3, 1).toEpochDay() + it to if (late) -3 else 3 })

    @Test
    fun theNextAlarmIsAtEight() {
        assertEquals(at(20), Reminder.next(at(9)))
        assertEquals(at(20, day = today + 1), Reminder.next(at(20)))
        assertEquals(at(20, day = today + 1), Reminder.next(at(23, 59)))
        // The clocks change in Berlin on 28 March 2027. It's still 8 PM on the wall.
        val change = LocalDate.of(2027, 3, 28).toEpochDay()
        assertEquals(20, Reminder.next(at(21, zone = "Europe/Berlin", day = change - 1)).hour)
    }

    @Test
    fun itOnlyComesWhenItHelps() {
        assertTrue(Reminder.due(at(20, 9), today, log(0), 0, today - 1))
        assertFalse("after midnight", Reminder.due(at(0, 30), today, log(0), 0, today - 1))
        assertFalse("cleared", Reminder.due(at(20), today, log(24), 0, 0))
        assertTrue(Reminder.due(at(20), today, log(0), 6, 0))
        assertFalse("ignored for a week", Reminder.due(at(20), today, log(0), 7, 0))
        assertFalse("only one a day", Reminder.due(at(21), today, log(0), 1, last = today))
    }

    @Test
    fun theTextNamesTheClosestGoal() {
        assertEquals("2 more puzzles for your silver trophy.", Reminder.text(today, log(18)))
        assertEquals("1 more puzzle for your bronze trophy.", Reminder.text(today, log(9)))
        assertEquals("Clear it to keep your 23-day streak.", Reminder.text(today, log(23, late = false)))
        assertEquals("Today's difficulty: ${Daily.tier(today).label}.", Reminder.text(today, log(2)))
        assertEquals("Today's difficulty: ${Daily.tier(today).label}.", Reminder.text(today, log(0)))
    }

    @Test
    fun theLogIsReadFromTheStoredValues() {
        val log = DailyLog.read(mapOf("daily_$today" to -2, "daily_${today - 1}" to 0, "daily_first" to 5L, "daily_game_9" to "x", "stars_3" to 3))
        assertEquals(1, log.count)
        assertEquals(2, log.stars(today))
    }
}
