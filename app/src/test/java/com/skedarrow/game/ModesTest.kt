package com.skedarrow.game

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.YearMonth
import kotlin.random.Random

class ModesTest {

    private val boards = ZenSize.entries.flatMap { size -> (0 until 100).map { Modes.zen(size, it) } } + (0 until 60).map(Modes::strict)

    @Test
    fun numbersBelongToOneMode() {
        assertEquals(boards.size, boards.toSet().size)
        for (level in listOf(-20_810, 1, LevelGenerator.TOTAL_LEVELS)) assertFalse("$level", Modes.isMode(level))
        for (size in ZenSize.entries) for (n in listOf(0, 999_999, 1_000_000, -1, Int.MAX_VALUE)) {
            val level = Modes.zen(size, n)
            assertTrue(Modes.isZen(level) && !Modes.isStrict(level))
            assertEquals(size, Modes.size(level))
        }
        for (n in listOf(0, 999_999, 1_000_000, Int.MAX_VALUE)) assertTrue(Modes.isStrict(Modes.strict(n)) && !Modes.isZen(Modes.strict(n)))
    }

    @Test
    fun boardsHaveTheRightSizeAndCanBeSolvedInAnyOrder() {
        for (level in boards) {
            val board = LevelGenerator.generate(level)
            val tier = Modes.tier(level)
            assertEquals("$level", tier.cols to tier.rows, board.cols to board.rows)
            val rnd = Random(level)
            while (board.count > 0) {
                val free = board.arrows().filter { board.ahead(it, it.jumps + 1).size <= it.jumps }
                assertTrue("$level is stuck", free.isNotEmpty())
                board.remove(free.random(rnd))
            }
        }
    }

    @Test
    fun boardsAreTheSameEveryTimeAndDifferFromEachOther() {
        fun code(level: Int) = LevelGenerator.generate(level).arrows().joinToString { "${it.x},${it.y},${it.dir},${it.plane}" }
        val zen = (0 until 30).map { code(Modes.zen(ZenSize.SMALL, it)) }
        assertEquals(30, zen.toSet().size)
        assertEquals(zen[3], code(Modes.zen(ZenSize.SMALL, 3)))
        assertNotEquals(code(Modes.strict(0)), code(Modes.strict(1)))
    }

    @Test
    fun strictHasOneHeartAndNoHints() {
        assertEquals(1, Modes.hearts(Modes.strict(0)))
        assertEquals(0, Modes.hints(Modes.strict(0)))
        assertEquals("levels keep theirs", 3, Modes.hearts(1))
    }

    @Test
    fun theFirstHeartTakesThreeWinsAndLaterOnesFive() {
        val f = FreeHearts()
        assertEquals(listOf(false, false, true), List(3) { f.won() })
        assertEquals(1, f.held)
        assertEquals(listOf(false, false, false, false, true), List(5) { f.won() })
        assertEquals(2, f.held)
        assertEquals(2, f.earned)
    }

    @Test
    fun withThreeHeartsTheNextOneWaits() {
        val f = FreeHearts(held = 3, wins = 4, earned = 3)
        assertFalse(f.won())
        assertFalse("wins stop at what is needed", f.won())
        assertEquals(5, f.wins)
        f.use()
        assertEquals("the waiting heart arrives", 3, f.held)
        assertEquals(0, f.wins)
        f.use()
        assertEquals(2, f.held)
    }

    @Test
    fun badStoredHeartsAreCorrected() {
        val f = FreeHearts(held = 9, wins = 99, earned = -1)
        assertEquals(3, f.held)
        assertEquals(3, f.wins)
        FreeHearts().apply { use(); assertEquals(0, held) }
    }

    @Test
    fun trophiesDependOnTheMonth() {
        assertNull(Trophy.of(9, 31))
        assertEquals(Trophy.BRONZE, Trophy.of(10, 31))
        assertEquals(Trophy.SILVER, Trophy.of(30, 31))
        assertEquals(Trophy.GOLD, Trophy.of(31, 31))
        assertEquals(Trophy.GOLD, Trophy.of(28, 28))
        assertEquals("8 more for silver", Trophy.goal(12, 31))
        assertEquals("Every day cleared", Trophy.goal(31, 31))
    }

    @Test
    fun lateClearsCountForTheTrophyOnly() {
        val dec = YearMonth.of(2026, 12)
        val first = Daily.days(dec).first
        val log = DailyLog()
        for (i in 0 until 10L) log.cleared(first + i, 3, today = first + 60)
        log.cleared(first - 1, 3, today = first + 60) // November
        assertEquals(10, log.countIn(dec))
        assertEquals(Trophy.BRONZE, log.trophy(dec))
        assertEquals(0, log.streak(first + 9))
    }

    @Test
    fun paceKeepsTheLastTenWins() {
        var stored: String? = null
        for (i in 1..12) stored = Pace.add(stored, time = i * 1000L * 50, pieces = 50)
        assertEquals((3..12).map { it * 1000L }, Pace.read(stored))
        assertEquals(emptyList<Long>(), Pace.read("x,,-5"))
    }
}
