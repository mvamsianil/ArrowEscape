package com.skedarrow.game

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class SavedGameTest {

    @Test
    fun dailyPuzzleSurvivesSaving() {
        val level = Daily.level(20_809)
        val board = LevelGenerator.generate(level)
        val saved = SavedGame.decode(SavedGame(level, 2, 1, -1, 5_000, board.analyze()!!, board).encode(), 3)!!
        assertEquals(level, saved.level)
        assertEquals(board.count, saved.board.count)
    }

    @Test
    fun boughtLifeIsRemembered() {
        val board = LevelGenerator.generate(1)
        fun roundTrip(bought: Boolean) =
            SavedGame.decode(SavedGame(1, 1, 0, -1, 5_000, board.analyze()!!, board, bought).encode(), 3)!!.boughtLife
        assertEquals(true, roundTrip(true))
        assertEquals(false, roundTrip(false))
        // Saved by 3.8.0, which also stored the number of ads watched
        assertEquals(true, SavedGame.decode("2,1,1,3,-1,3,3,8,4,4,500,1,2|", 3)!!.boughtLife)
        // Saves from before lives could be bought
        assertEquals(false, SavedGame.decode("2,1,3,3,-1,3,3,8,4,4,500|", 3)!!.boughtLife)
    }

    private fun cells(b: Board) = b.arrows().map { listOf(it.id, it.x, it.y, it.dir.ordinal, it.plane) }

    @Test
    fun roundTripKeepsAHalfPlayedLevel() {
        for (level in Tier.entries.map { t -> (1..500).first { Tier.of(it) == t } }) {
            val board = LevelGenerator.generate(level)
            val difficulty = board.analyze()!!
            repeat(3) { board.remove(board.freeArrows().first()) }
            val hint = board.freeArrows().firstOrNull()?.id ?: -1

            val saved = SavedGame.decode(SavedGame(level, 2, 1, hint, 83_456, difficulty, board).encode(), 3)
            assertNotNull(saved)
            saved!!
            assertEquals(level, saved.level)
            assertEquals(2, saved.hearts)
            assertEquals(1, saved.hintsLeft)
            assertEquals(hint, saved.hintId)
            assertEquals(83_456, saved.elapsed)
            assertEquals(difficulty, saved.difficulty)
            assertEquals(board.cols to board.rows, saved.board.cols to saved.board.rows)
            assertEquals(cells(board), cells(saved.board))
        }
    }

    @Test
    fun emptyBoardIsKept() {
        // The app can close while the last arrow is still flying; the win must not be lost.
        val saved = SavedGame.decode(SavedGame(1, 3, 3, -1, 5_000, Difficulty(3, 3, 8), Board(4, 4)).encode(), 3)
        assertEquals(0, saved!!.board.count)
    }

    @Test
    fun savesFromBeforeTheTimerStillLoad() {
        val saved = SavedGame.decode("1,13,3,3,-1,10,19,48,7,9|35,0,0,0;43,1,0,0", 3)!!
        assertEquals(SavedGame.NO_TIME, saved.elapsed)
        assertEquals(2, saved.board.count)
        // It must stay untimed when saved again.
        assertEquals(SavedGame.NO_TIME, SavedGame.decode(saved.encode(), 3)!!.elapsed)
    }

    /** From 3.9.1 or earlier. The board is kept, but its time doesn't count for the new boards. */
    @Test
    fun savesWithSmallArrowsStillLoad() {
        val saved = SavedGame.decode("2,13,2,3,-1,10,19,48,7,9,5000,0|35,0,0,0;43,1,0,0", 3)!!
        assertEquals(2, saved.board.count)
        assertEquals(SavedGame.NO_TIME, saved.elapsed)
    }

    /** From 4.0.0 to 4.1.3. Boards without long arrows still load. */
    @Test
    fun savesWithLongArrowsAreDropped() {
        assertNull(SavedGame.decode("3,13,2,3,-1,1,1,1,6,6,5000,0|0,3,2,3,220", 3))
        val saved = SavedGame.decode("3,13,2,3,-1,1,1,1,6,6,5000,0|0,3,2,3", 3)!!
        assertEquals(1, saved.board.count)
        assertEquals(SavedGame.NO_TIME, saved.elapsed)
    }

    @Test
    fun planesSurviveSaving() {
        val board = Board(6, 6)
        board.place(Arrow(0, 3, 2, Dir.RIGHT, plane = true))
        board.place(Arrow(1, 4, 2, Dir.LEFT))
        val saved = SavedGame.decode(SavedGame(1, 3, 3, -1, 5_000, Difficulty(1, 1, 1), board).encode(), 3)!!
        assertEquals(cells(board), cells(saved.board))
        assertEquals(5_000, saved.elapsed)
    }

    @Test
    fun badSavesAreRejected() {
        val bad = listOf(
            "", "|", "junk", "1,2,3|",
            "9,1,3,3,-1,3,3,8,4,4|",          // unknown format
            "2,1,3,3,-1,3,3,8,4,4|",          // no time
            "2,1,3,3,-1,3,3,8,4,4,-5|",       // negative time
            "1,1,0,3,-1,3,3,8,4,4|",          // no hearts
            "1,1,4,3,-1,3,3,8,4,4|",          // too many hearts
            "1,1,3,3,-1,3,3,8,4,4|0,9,9,0",   // off the board
            "1,1,3,3,-1,3,3,8,4,4|0,1,1,7",   // no such direction
            "1,1,3,3,-1,3,3,8,4,4|0,1,1",     // missing field
            "4,1,3,3,-1,3,3,8,4,4,5|0,1,1,3,2",   // no such kind of piece
            "4,1,3,3,-1,3,3,8,4,4,5|0,1,1,3,1,1", // too many fields
            "1,1,3,3,-1,3,3,8,4,4|0,1,1,0;1,1,1,0" // two arrows on one cell
        )
        for (s in bad) assertNull("accepted: $s", SavedGame.decode(s, 3))
    }
}
