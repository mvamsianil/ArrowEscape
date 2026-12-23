package com.skedarrow.game

/**
 * A level in progress, stored so it survives Android closing the app. The remaining arrows are
 * stored themselves, so a save still works if an update changes the level generator.
 */
class SavedGame(
    /** Level number, or minus the day for a [Daily] puzzle. */
    val level: Int,
    val hearts: Int,
    val hintsLeft: Int,
    /** Id of the arrow highlighted by a hint, or -1. */
    val hintId: Int,
    /** Playing time so far in ms, or [NO_TIME] for a level saved before there was a timer. */
    val elapsed: Long,
    val difficulty: Difficulty,
    val board: Board,
    /** True if a life was bought in this attempt, which then earns one star at most. */
    val boughtLife: Boolean = false,
    /** Ads watched for a new life in this attempt. */
    val adsWatched: Int = 0
) {
    fun encode(): String {
        val d = difficulty
        val header = listOf(
            FORMAT, level, hearts, hintsLeft, hintId, d.rounds, d.freeAtStart, d.arrows, board.cols, board.rows,
            elapsed, if (boughtLife) 1 else 0, adsWatched
        ).joinToString(",")
        val arrows = board.arrows().joinToString(";") { "${it.id},${it.x},${it.y},${it.dir.ordinal}" }
        return "$header|$arrows"
    }

    companion object {
        const val NO_TIME = -1L
        private const val FORMAT = 2
        /** Used up to v2.2.0: the same without the time. */
        private const val FORMAT_UNTIMED = 1
        private const val MAX_SIDE = 50

        /** Returns null if [s] is not a valid save. */
        fun decode(s: String, maxHearts: Int): SavedGame? = try {
            val (header, body) = s.split("|")
            val fields = header.split(",")
            val h = fields.take(10).map { it.toInt() }
            val elapsed = when (h[0]) {
                FORMAT -> fields[10].toLong()
                FORMAT_UNTIMED -> NO_TIME
                else -> return null
            }
            require(h.size == 10 && elapsed >= NO_TIME)
            require(h[1] != 0 && h[2] in 1..maxHearts && h[3] >= 0)
            require(h[8] in 1..MAX_SIDE && h[9] in 1..MAX_SIDE)
            val board = Board(h[8], h[9])
            if (body.isNotEmpty()) for (part in body.split(";")) {
                val (id, x, y, dir) = part.split(",").map { it.toInt() }
                require(board.inside(x, y) && board[x, y] == null)
                board.place(Arrow(id, x, y, Dir.entries[dir]))
            }
            SavedGame(h[1], h[2], h[3], h[4], elapsed, Difficulty(h[5], h[6], h[7]), board, fields.getOrNull(11) == "1", fields.getOrNull(12)?.toInt() ?: 0)
        } catch (_: IllegalArgumentException) { // includes NumberFormatException
            null
        } catch (_: IndexOutOfBoundsException) {
            null
        }
    }
}
