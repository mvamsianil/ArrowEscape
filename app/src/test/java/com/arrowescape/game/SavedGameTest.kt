package com.arrowescape.game

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class SavedGameTest {

    private fun cells(b: Board) = b.arrows().map { listOf(it.id, it.x, it.y, it.dir.ordinal) }

    @Test
    fun roundTripKeepsAHalfPlayedLevel() {
        for (level in listOf(1, 61, 161, 281, 401)) {
            val board = LevelGenerator.generate(level)
            val difficulty = board.analyze()!!
            repeat(3) { board.remove(board.freeArrows().first()) }
            val hint = board.freeArrows().firstOrNull()?.id ?: -1

            val saved = SavedGame.decode(SavedGame(level, 2, 1, hint, difficulty, board).encode(), 3)
            assertNotNull(saved)
            saved!!
            assertEquals(level, saved.level)
            assertEquals(2, saved.hearts)
            assertEquals(1, saved.hintsLeft)
            assertEquals(hint, saved.hintId)
            assertEquals(difficulty, saved.difficulty)
            assertEquals(board.cols to board.rows, saved.board.cols to saved.board.rows)
            assertEquals(cells(board), cells(saved.board))
        }
    }

    @Test
    fun emptyBoardIsKept() {
        // The app can close while the last arrow is still flying; the win must not be lost.
        val saved = SavedGame.decode(SavedGame(1, 3, 3, -1, Difficulty(3, 3, 8), Board(4, 4)).encode(), 3)
        assertEquals(0, saved!!.board.count)
    }

    @Test
    fun badSavesAreRejected() {
        val bad = listOf(
            "", "|", "junk", "1,2,3|",
            "9,1,3,3,-1,3,3,8,4,4|",          // unknown format
            "1,1,0,3,-1,3,3,8,4,4|",          // no hearts
            "1,1,4,3,-1,3,3,8,4,4|",          // too many hearts
            "1,1,3,3,-1,3,3,8,4,4|0,9,9,0",   // off the board
            "1,1,3,3,-1,3,3,8,4,4|0,1,1,7",   // no such direction
            "1,1,3,3,-1,3,3,8,4,4|0,1,1",     // missing field
            "1,1,3,3,-1,3,3,8,4,4|0,1,1,0;1,1,1,0" // two arrows on one cell
        )
        for (s in bad) assertNull("accepted: $s", SavedGame.decode(s, 3))
    }
}
