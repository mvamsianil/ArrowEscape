package com.skedarrow.game

/** The board sizes in Zen. */
enum class ZenSize(val label: String, val tier: Tier) {
    SMALL("Small", Tier.EASY),
    MEDIUM("Medium", Tier.MEDIUM),
    LARGE("Large", Tier.HARD)
}

/**
 * The boards of Zen, Strict, Pictures and Timer. In places that take a level number, they have numbers far above the levels, so they
 * are never the board of a level.
 */
object Modes {
    /** Each Zen size and each other mode has this many numbers. */
    private const val ROOM = 1_000_000
    private val STRICT = ROOM * (ZenSize.entries.size + 1)
    private val PICTURES = STRICT + ROOM
    private val TIMER = PICTURES + ROOM
    /** Numbers per difficulty in Timer. */
    private const val TIMER_ROOM = 100_000
    /** How hard the boards are for their tier, from 0 to 1. */
    const val PROGRESS = 0.6

    fun zen(size: ZenSize, n: Int): Int = ROOM * (size.ordinal + 1) + Math.floorMod(n, ROOM)

    fun strict(n: Int): Int = STRICT + Math.floorMod(n, ROOM)

    fun isZen(level: Int) = level in ROOM until STRICT

    fun isStrict(level: Int) = level in STRICT until STRICT + ROOM

    /** The board of the picture at [index] in [Pictures.ALL]. */
    fun pictureBoard(index: Int): Int = PICTURES + index

    fun timer(tier: Tier, n: Int): Int = TIMER + TIMER_ROOM * tier.ordinal + Math.floorMod(n, TIMER_ROOM)

    fun isPicture(level: Int) = level in PICTURES until PICTURES + Pictures.ALL.size

    fun isTimer(level: Int) = level in TIMER until TIMER + TIMER_ROOM * Tier.entries.size

    fun isMode(level: Int) = isZen(level) || isStrict(level) || isPicture(level) || isTimer(level)

    /** Where the picture of [level] is in [Pictures.ALL]. */
    fun picture(level: Int): Int = level - PICTURES

    fun size(level: Int): ZenSize = ZenSize.entries[level / ROOM - 1]

    /** Pictures have no difficulty of their own. They get the hearts and hints of [Tier.HARD]. */
    fun tier(level: Int): Tier = when {
        isStrict(level) -> Tier.SUPER_HARD
        isPicture(level) -> Tier.HARD
        isTimer(level) -> Tier.entries[(level - TIMER) / TIMER_ROOM]
        else -> size(level).tier
    }

    /** Wrong moves allowed on any board. Zen and Timer don't count them. */
    fun hearts(level: Int): Int = if (isStrict(level)) 1 else Tier.of(level).hearts

    /** Hints on any board. Zen doesn't count them. */
    fun hints(level: Int): Int = if (isStrict(level)) 0 else Tier.of(level).hints
}

/**
 * Free hearts, earned with wins in Strict and used when the hearts run out in a level. The wins don't have to be in
 * a row. Someone who holds [MAX] keeps the wins, and gets the next heart as soon as one is used.
 */
class FreeHearts(held: Int = 0, wins: Int = 0, earned: Int = 0) {
    companion object {
        const val MAX = 3
        /** The first heart comes sooner, to show what the wins are for. */
        const val FIRST_WINS = 3
        const val WINS = 5
    }

    var held = held.coerceIn(0, MAX)
        private set
    /** Hearts earned in total. */
    var earned = earned.coerceAtLeast(0)
        private set
    /** Wins that count for the next heart. */
    var wins = wins.coerceIn(0, needed)
        private set

    val needed get() = if (earned == 0) FIRST_WINS else WINS
    val full get() = held == MAX

    /** Counts a win and returns true if it earned a heart. */
    fun won(): Boolean {
        if (wins < needed) wins++
        return collect()
    }

    fun use() {
        if (held == 0) return
        held--
        collect()
    }

    private fun collect(): Boolean {
        if (wins < needed || full) return false
        held++
        earned++
        wins = 0
        return true
    }
}

/** Earned with the daily puzzles of one month, whenever they were cleared. */
enum class Trophy(val label: String) {
    BRONZE("Bronze"), SILVER("Silver"), GOLD("Gold");

    /** Puzzles needed in a month with this many [days]. */
    fun needed(days: Int): Int = when (this) {
        BRONZE -> 10
        SILVER -> 20
        GOLD -> days
    }

    companion object {
        fun of(cleared: Int, days: Int): Trophy? = entries.lastOrNull { cleared >= it.needed(days) }

        /** The next trophy to earn, or null once the month has its gold. */
        fun next(cleared: Int, days: Int): Trophy? = entries.firstOrNull { cleared < it.needed(days) }

        /** For example "8 more for silver". */
        fun goal(cleared: Int, days: Int): String {
            val next = next(cleared, days) ?: return "Every day cleared"
            return "${next.needed(days) - cleared} more for ${next.label.lowercase()}"
        }
    }
}

/** How fast the player clears each difficulty: the time per piece of the last wins, in ms. [Countdown] uses it. */
object Pace {
    const val KEPT = 10

    /** Adds a win to the [stored] ones, oldest first. */
    fun add(stored: String?, time: Long, pieces: Int): String =
        (read(stored) + time / pieces.coerceAtLeast(1)).takeLast(KEPT).joinToString(",")

    fun read(stored: String?): List<Long> = stored.orEmpty().split(",").mapNotNull { it.toLongOrNull()?.takeIf { ms -> ms > 0 } }
}

/** The time for a board in Timer. It follows the player's own pace, so it gets shorter as they get faster. */
object Countdown {
    /** What a wrong tap costs, in ms. */
    const val PENALTY = 2000L
    /** With fewer wins than this at a difficulty, [standard] is used. */
    const val WINS = 3
    /** Extra time on top of the average. */
    private const val MARGIN = 1.15

    /** Time per piece in ms, for players whose pace isn't known yet. */
    private fun standard(tier: Tier): Long = when (tier) {
        Tier.EASY -> 1800
        Tier.MEDIUM -> 2000
        Tier.HARD -> 2300
        Tier.SUPER_HARD -> 2600
        Tier.EXTREME -> 3000
        Tier.SUPER_EXTREME -> 3300
    }

    /** The time for a board of [pieces] in ms, in whole seconds. [paces] are the ones [Pace] keeps. */
    fun limit(tier: Tier, paces: List<Long>, pieces: Int): Long {
        val pace = if (paces.size < WINS) standard(tier).toDouble() else paces.average()
        return (pace * pieces * MARGIN / 1000).toLong() * 1000 + 1000
    }
}
