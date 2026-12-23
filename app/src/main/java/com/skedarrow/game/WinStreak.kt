package com.skedarrow.game

/**
 * How many new levels the player has cleared in a row, with any number of hearts left. Carrying on with a
 * new life keeps it going. Giving up on a level ends it. Replays and daily puzzles don't count.
 */
class WinStreak(current: Int = 0, best: Int = 0) {
    var current = current.coerceAtLeast(0)
        private set
    var best = maxOf(best, this.current)
        private set

    fun won() {
        current++
        best = maxOf(best, current)
    }

    fun ended() {
        current = 0
    }
}
