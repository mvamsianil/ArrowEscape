package com.skedarrow.game

/**
 * A level in progress, stored so it survives Android closing the app. The remaining arrows are
 * stored themselves, so a save still works if an update changes the level generator.
 *
 * Each arrow is its id, column, row and direction. One of several cells also has its [Arrow.steps], a digit each.
 */
class SavedGame(
    /** Level number, or minus the day for a [Daily] puzzle. */
    val level: Int,
    val hearts: Int,
    val hintsLeft: Int,
    /** Id of the arrow highlighted by a hint, or -1. */
    val hintId: Int,
    /** Playing time so far in ms, or [NO_TIME] if it can't set a personal best. */
    val elapsed: Long,
    val difficulty: Difficulty,
    val board: Board,
    /** True if a life was bought in this attempt, which then earns one star at most. */
    val boughtLife: Boolean = false
) {
    fun encode(): String {
        val d = difficulty
        val header = listOf(
            FORMAT, level, hearts, hintsLeft, hintId, d.rounds, d.freeAtStart, d.arrows, board.cols, board.rows,
            elapsed, if (boughtLife) 1 else 0
        ).joinToString(",")
        val arrows = board.arrows().joinToString(";") { a ->
            "${a.id},${a.x},${a.y},${a.dir.ordinal}" + if (a.steps.isEmpty()) "" else a.steps.joinToString("", ",") { "${it.ordinal}" }
        }
        return "$header|$arrows"
    }

    companion object {
        const val NO_TIME = -1L
        private const val FORMAT = 3
        /** Used up to v3.9.1, when all arrows had one cell. A time on those boards can't be compared with the new ones. */
        private const val FORMAT_SMALL = 2
        /** Used up to v2.2.0: the same without the time. */
        private const val FORMAT_UNTIMED = 1
        private const val MAX_SIDE = 50

        /** Returns null if [s] is not a valid save. */
        fun decode(s: String, maxHearts: Int): SavedGame? = try {
            val (header, body) = s.split("|")
            val fields = header.split(",")
            val h = fields.take(10).map { it.toInt() }
            val elapsed = when (h[0]) {
                FORMAT, FORMAT_SMALL -> fields[10].toLong()
                FORMAT_UNTIMED -> NO_TIME
                else -> return null
            }
            require(h.size == 10 && elapsed >= NO_TIME)
            require(h[1] != 0 && h[2] in 1..maxHearts && h[3] >= 0)
            require(h[8] in 1..MAX_SIDE && h[9] in 1..MAX_SIDE)
            val board = Board(h[8], h[9])
            if (body.isNotEmpty()) for (part in body.split(";")) {
                val values = part.split(",")
                val (id, x, y, dir) = values.take(4).map { it.toInt() }
                val steps = values.getOrNull(4).orEmpty().map { Dir.entries[it.digitToInt()] }
                val arrow = Arrow(id, x, y, Dir.entries[dir], steps)
                require(arrow.cells.toSet().size == arrow.length)
                board.place(arrow) // checks that there is room
                require(board.blocker(arrow) !== arrow)
            }
            // Saves from 3.8.0 end with one more field, the number of ads watched. It's no longer needed.
            SavedGame(h[1], h[2], h[3], h[4], if (h[0] == FORMAT) elapsed else NO_TIME, Difficulty(h[5], h[6], h[7]), board, fields.getOrNull(11) == "1")
        } catch (_: IllegalArgumentException) { // includes NumberFormatException
            null
        } catch (_: IndexOutOfBoundsException) {
            null
        }
    }
}
