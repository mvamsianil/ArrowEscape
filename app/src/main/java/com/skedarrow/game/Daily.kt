package com.skedarrow.game

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.random.Random

/**
 * The puzzle of the day: one of the first [LevelPlan.CORE] levels, picked by the date alone, so everyone
 * gets the same one without a server. In places that take a level number, a daily puzzle is minus its day (days
 * since 1970).
 */
object Daily {
    /** No puzzles before this day, even if the phone's clock was wrong when the game was installed. */
    val EARLIEST: Long = LocalDate.of(2026, 12, 1).toEpochDay()

    private val dateFormat = DateTimeFormatter.ofPattern("d MMM", Locale.ENGLISH)
    private val monthFormat = DateTimeFormatter.ofPattern("MMMM yyyy", Locale.ENGLISH)

    /** Starts the week easy and builds up to Extreme on Sunday. Monday first. */
    private val week = listOf(
        Tier.EASY, Tier.MEDIUM, Tier.MEDIUM, Tier.HARD, Tier.HARD, Tier.SUPER_HARD, Tier.EXTREME
    )

    /** The levels of each tier in the order the daily puzzle uses them. Changing it changes every date. */
    private val order: Map<Tier, List<Int>> = week.distinct().associateWith { tier ->
        (1..LevelPlan.CORE).filter { LevelPlan.tier(it) == tier }.shuffled(Random(20_261_223 + tier.ordinal))
    }

    fun today(): Long = LocalDate.now().toEpochDay()

    fun level(day: Long): Int = -day.toInt()

    fun day(level: Int): Long = -level.toLong()

    fun tier(day: Long): Tier = week[weekday(day)]

    /** Price of a new life in points. */
    const val LIFE_PRICE = 10

    /** Points for clearing a daily puzzle for the first time, whatever its difficulty. */
    const val POINTS = 1

    /** The most points a player can hold, enough for two lives. More can be earned once some are spent. */
    const val MAX_POINTS = 20

    /** What a first clear adds to a balance of [points]. */
    fun reward(points: Int): Int = POINTS.coerceAtMost((MAX_POINTS - points).coerceAtLeast(0))

    /**
     * Which level is the puzzle of [day]. Each tier goes through all its levels before
     * starting again, so a puzzle only comes back after 50 weeks or more.
     */
    fun puzzle(day: Long): Int {
        val tier = tier(day)
        val weeks = Math.floorDiv(day - weekday(day), 7L)
        val perWeek = week.count { it == tier }
        val levels = order.getValue(tier)
        return levels[Math.floorMod(weeks * perWeek + weekday(day) - week.indexOf(tier), levels.size.toLong()).toInt()]
    }

    /**
     * The first day that can be played: the start of the month in which the game was installed, so the first month
     * can have a gold [Trophy] too. [stored] is the value kept from before, if any. It wins if it's earlier, so a
     * reinstall with restored progress keeps its calendar.
     */
    fun firstDay(stored: Long?, installed: Long, today: Long): Long =
        days(month(minOf(stored ?: installed, installed, today))).first.coerceAtLeast(EARLIEST)

    /** 0 for Monday to 6 for Sunday. */
    fun weekday(day: Long): Int = LocalDate.ofEpochDay(day).dayOfWeek.value - DayOfWeek.MONDAY.value

    fun month(day: Long): YearMonth = YearMonth.from(LocalDate.ofEpochDay(day))

    fun days(month: YearMonth): LongRange = month.atDay(1).toEpochDay()..month.atEndOfMonth().toEpochDay()

    fun dayOfMonth(day: Long): Int = LocalDate.ofEpochDay(day).dayOfMonth

    /** For example "22 Dec". */
    fun date(day: Long): String = LocalDate.ofEpochDay(day).format(dateFormat)

    /** For example "December 2026". */
    fun monthName(month: YearMonth): String = month.format(monthFormat)
}

/**
 * The daily puzzles cleared so far. Each day has its best stars, 1 to 3. They're negative if it was
 * cleared too late for the streak.
 */
class DailyLog(entries: Map<Long, Int> = emptyMap()) {
    private val entries = HashMap(entries)

    companion object {
        /** Reads the puzzles from the stored values of the game, where they are named daily_<day>. */
        fun read(values: Map<String, *>): DailyLog {
            val entries = HashMap<Long, Int>()
            for ((key, value) in values) {
                if (!key.startsWith("daily_")) continue
                val day = key.removePrefix("daily_").toLongOrNull() ?: continue
                if (value is Int && value != 0) entries[day] = value
            }
            return DailyLog(entries)
        }
    }

    val count get() = entries.size

    /** Puzzles of [month] that are cleared, whenever that was. */
    fun countIn(month: YearMonth): Int = Daily.days(month).count(::done)

    fun trophy(month: YearMonth): Trophy? = Trophy.of(countIn(month), month.lengthOfMonth())

    /** Best stars of [day], or 0 if it hasn't been cleared. */
    fun stars(day: Long): Int = Math.abs(entries[day] ?: 0)

    fun done(day: Long): Boolean = day in entries

    /**
     * Records that the puzzle of [day] was cleared on [today] and returns the entry to store. It counts
     * for the streak until the end of the next day, so playing past midnight is fine. After that it's
     * only marked as cleared.
     */
    fun cleared(day: Long, stars: Int, today: Long): Int {
        val onTime = (entries[day] ?: 0) > 0 || day >= today - 1
        val best = maxOf(stars, stars(day))
        return (if (onTime) best else -best).also { entries[day] = it }
    }

    /** Days in a row cleared in time, up to [today]. Today's puzzle may still be open. */
    fun streak(today: Long): Int {
        fun counts(day: Long) = (entries[day] ?: 0) > 0
        val last = if (counts(today)) today else today - 1
        return generateSequence(last) { it - 1 }.takeWhile(::counts).count()
    }
}
