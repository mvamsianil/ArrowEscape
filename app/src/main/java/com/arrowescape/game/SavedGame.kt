package com.arrowescape.game

/**
 * A level in progress, stored so it survives Android closing the app. The remaining arrows are
 * stored themselves, so a save still works if an update changes the level generator.
 */
class SavedGame(
    val level: Int,
    val hearts: Int,
    val hintsLeft: Int,
    /** Id of the arrow highlighted by a hint, or -1. */
    val hintId: Int,
    val difficulty: Difficulty,
    val board: Board
) {
    fun encode(): String {
        val d = difficulty
        val header = listOf(
            FORMAT, level, hearts, hintsLeft, hintId, d.rounds, d.freeAtStart, d.arrows, board.cols, board.rows
        ).joinToString(",")
        val arrows = board.arrows().joinToString(";") { "${it.id},${it.x},${it.y},${it.dir.ordinal}" }
        return "$header|$arrows"
    }

    companion object {
        private const val FORMAT = 1
        private const val MAX_SIDE = 50

        /** Returns null if [s] is not a valid save. */
        fun decode(s: String, maxHearts: Int): SavedGame? = try {
            val (header, body) = s.split("|")
            val h = header.split(",").map { it.toInt() }
            require(h.size == 10 && h[0] == FORMAT)
            require(h[1] >= 1 && h[2] in 1..maxHearts && h[3] >= 0)
            require(h[8] in 1..MAX_SIDE && h[9] in 1..MAX_SIDE)
            val board = Board(h[8], h[9])
            if (body.isNotEmpty()) for (part in body.split(";")) {
                val (id, x, y, dir) = part.split(",").map { it.toInt() }
                require(board.inside(x, y) && board[x, y] == null)
                board.place(Arrow(id, x, y, Dir.entries[dir]))
            }
            SavedGame(h[1], h[2], h[3], h[4], Difficulty(h[5], h[6], h[7]), board)
        } catch (_: IllegalArgumentException) { // includes NumberFormatException
            null
        } catch (_: IndexOutOfBoundsException) {
            null
        }
    }
}
