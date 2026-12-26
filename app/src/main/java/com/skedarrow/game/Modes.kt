package com.skedarrow.game

/** The board sizes in Zen. */
enum class ZenSize(val label: String, val tier: Tier) {
    SMALL("Small", Tier.EASY),
    MEDIUM("Medium", Tier.MEDIUM),
    LARGE("Large", Tier.HARD)
}

/**
 * The boards of Zen and Strict. In places that take a level number, they have numbers far above the levels, so they
 * are never the board of a level.
 */
object Modes {
    /** Each Zen size has this many numbers, and Strict the ones after them. */
    private const val ROOM = 1_000_000
    private val STRICT = ROOM * (ZenSize.entries.size + 1)
    /** How hard the boards are for their tier, from 0 to 1. */
    const val PROGRESS = 0.6

    fun zen(size: ZenSize, n: Int): Int = ROOM * (size.ordinal + 1) + Math.floorMod(n, ROOM)

    fun strict(n: Int): Int = STRICT + Math.floorMod(n, ROOM)

    fun isZen(level: Int) = level in ROOM until STRICT

    fun isStrict(level: Int) = level in STRICT until STRICT + ROOM

    fun isMode(level: Int) = isZen(level) || isStrict(level)

    fun size(level: Int): ZenSize = ZenSize.entries[level / ROOM - 1]

    fun tier(level: Int): Tier = if (isStrict(level)) Tier.SUPER_HARD else size(level).tier

    /** Wrong moves allowed on any board. Zen doesn't count them. */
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

/** How fast the player clears each difficulty: the time per piece of the last wins, in ms. Timer mode will use it. */
object Pace {
    const val KEPT = 10

    /** Adds a win to the [stored] ones, oldest first. */
    fun add(stored: String?, time: Long, pieces: Int): String =
        (read(stored) + time / pieces.coerceAtLeast(1)).takeLast(KEPT).joinToString(",")

    fun read(stored: String?): List<Long> = stored.orEmpty().split(",").mapNotNull { it.toLongOrNull()?.takeIf { ms -> ms > 0 } }
}
