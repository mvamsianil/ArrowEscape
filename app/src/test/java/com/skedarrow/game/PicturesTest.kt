package com.skedarrow.game

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class PicturesTest {

    private val boards = Pictures.ALL.indices.map { LevelGenerator.generate(Modes.pictureBoard(it)) }

    @Test
    fun thereAreThirtyDifferentPicturesOnFullPages() {
        assertEquals(30, Pictures.ALL.size)
        assertEquals(30, Pictures.ALL.map { it.name }.toSet().size)
        for (group in PictureGroup.entries) assertTrue("$group", Pictures.page(group).size in 7..9)
        for (p in Pictures.ALL) assertTrue("${p.name} ${p.cols}x${p.rows}", p.cols in 9..15 && p.rows in 9..17 && p.size >= 70)
    }

    @Test
    fun everyPieceIsOnAColouredPixel() {
        boards.forEachIndexed { i, board ->
            val p = Pictures.ALL[i]
            assertEquals(p.cols to p.rows, board.cols to board.rows)
            assertEquals(p.name, (p.size * 0.85).toInt(), board.count)
            for (a in board.arrows()) assertTrue(p.name, p.color(a.x, a.y) != 0)
        }
    }

    @Test
    fun picturesCanBeSolvedInAnyOrder() {
        boards.forEachIndexed { i, board ->
            repeat(20) { seed ->
                val b = board.copy()
                val rnd = Random(seed)
                while (b.count > 0) {
                    val free = b.freeArrows()
                    assertTrue("${Pictures.ALL[i].name} is stuck", free.isNotEmpty())
                    b.remove(free.random(rnd))
                }
            }
        }
    }

    @Test
    fun picturesAreNotClearedFromTheOutsideIn() {
        val rings = boards.map { it.ringness() }
        println("Picture rings ${rings.average()}, highest ${rings.max()} at ${Pictures.ALL[rings.indexOf(rings.max())].name}")
        assertTrue(rings.max() < 0.4)
        assertTrue(rings.average() < 0.25)
    }

    @Test
    fun boardsAreTheSameEveryTime() {
        fun code(b: Board) = b.arrows().joinToString { "${it.x},${it.y},${it.dir},${it.plane}" }
        assertEquals(code(boards[4]), code(LevelGenerator.generate(Modes.pictureBoard(4))))
    }

    @Test
    fun theNextPictureIsAnOpenOneFromTheSamePage() {
        assertEquals(1, Pictures.next(0) { it == 0 })
        assertEquals("wraps around on its page", 0, Pictures.next(7) { it != 0 && it < 8 })
        assertEquals("then another page", 8, Pictures.next(7) { it < 8 })
        assertEquals(-1, Pictures.next(3) { true })
    }

    @Test
    fun timerFollowsThePaceOfThePlayer() {
        assertEquals("too few wins", Countdown.limit(Tier.EASY, emptyList(), 30), Countdown.limit(Tier.EASY, listOf(500, 500), 30))
        assertEquals(58_000, Countdown.limit(Tier.HARD, listOf(500, 1000, 1500), 50))
        assertTrue(Countdown.limit(Tier.HARD, listOf(900, 900, 900), 50) < Countdown.limit(Tier.HARD, listOf(1000, 1000, 1000), 50))
    }

    @Test
    fun timerBoardsBelongToTheirDifficulty() {
        for (tier in Tier.entries) for (n in listOf(0, 7, 99_999)) {
            val level = Modes.timer(tier, n)
            assertTrue(Modes.isTimer(level) && Modes.isMode(level) && !Modes.isPicture(level) && !Modes.isStrict(level) && !Modes.isZen(level))
            assertEquals(tier, Tier.of(level))
        }
        val board = LevelGenerator.generate(Modes.timer(Tier.EXTREME, 0))
        assertEquals(Tier.EXTREME.cols to Tier.EXTREME.rows, board.cols to board.rows)
    }
}
