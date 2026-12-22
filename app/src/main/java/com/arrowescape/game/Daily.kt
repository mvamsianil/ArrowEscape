package com.arrowescape.game

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * The puzzle of the day. Its board only depends on the date, so everyone gets the same one without
 * a server. In places that take a level number, a daily puzzle is minus its day (days since 1970).
 */
object Daily {
    private val dateFormat = DateTimeFormatter.ofPattern("d MMM", Locale.ENGLISH)

    fun today(): Long = LocalDate.now().toEpochDay()

    fun level(day: Long): Int = -day.toInt()

    fun day(level: Int): Long = -level.toLong()

    /** Starts the week easy and gets harder towards the weekend. */
    fun tier(day: Long): Tier = when (LocalDate.ofEpochDay(day).dayOfWeek!!) {
        DayOfWeek.MONDAY -> Tier.EASY
        DayOfWeek.TUESDAY, DayOfWeek.WEDNESDAY -> Tier.MEDIUM
        DayOfWeek.THURSDAY, DayOfWeek.FRIDAY -> Tier.HARD
        DayOfWeek.SATURDAY, DayOfWeek.SUNDAY -> Tier.SUPER_HARD
    }

    /** For example "22 Dec". */
    fun date(day: Long): String = LocalDate.ofEpochDay(day).format(dateFormat)
}

/** Daily puzzles cleared on consecutive days. [last] is the day of the newest one, or 0. */
data class Streak(val last: Long, val count: Int) {

    /** The streak to show on [today]. It ends once a whole day has been missed. */
    fun current(today: Long): Int = if (last >= today - 1) count else 0

    fun done(today: Long): Boolean = last >= today

    /**
     * After clearing the puzzle of [day] on [today]. Replays don't count, and neither do puzzles older
     * than yesterday's, which can still be open. Yesterday's counts so playing past midnight is fine.
     */
    fun cleared(day: Long, today: Long): Streak = when {
        day <= last || day < today - 1 -> this
        day == last + 1 -> Streak(day, count + 1)
        else -> Streak(day, 1)
    }
}
