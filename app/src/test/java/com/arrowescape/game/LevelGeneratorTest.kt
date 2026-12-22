package com.arrowescape.game

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class LevelGeneratorTest {

    private fun fingerprint(b: Board) =
        b.arrows().sortedBy { it.y * b.cols + it.x }.joinToString { "${it.x},${it.y},${it.dir}" }

    private val all = 1..LevelGenerator.TOTAL_LEVELS
    private fun levelsOf(t: Tier) = all.filter { Tier.of(it) == t }

    /** Samples every tier, including its first and last level. */
    private val sample = (all step 9) + Tier.entries.flatMap { listOf(levelsOf(it).first(), levelsOf(it).last()) }

    @Test
    fun everyLevelIsSolvable() {
        for (level in 1..LevelGenerator.TOTAL_LEVELS) {
            val d = LevelGenerator.generate(level).analyze()
            assertNotNull("level $level is not solvable", d)
            assertTrue("level $level has too few arrows", d!!.arrows >= 8)
        }
    }

    @Test
    fun levelsAreDeterministic() {
        for (level in sample) {
            assertEquals(
                "level $level changed between runs",
                fingerprint(LevelGenerator.generate(level)),
                fingerprint(LevelGenerator.generate(level))
            )
        }
    }

    /** Tapping free arrows in any random order must always clear the board: the player can never get stuck. */
    @Test
    fun randomPlayNeverGetsStuck() {
        val rnd = Random(42)
        for (level in sample) {
            val original = LevelGenerator.generate(level)
            repeat(5) {
                val b = original.copy()
                while (b.count > 0) {
                    val free = b.freeArrows()
                    assertTrue("level $level got stuck with ${b.count} arrows left", free.isNotEmpty())
                    b.remove(free.random(rnd))
                }
            }
        }
    }

    @Test
    fun levelPlanFollowsTheRules() {
        assertEquals(500, LevelGenerator.TOTAL_LEVELS)
        fun tiersIn(levels: IntRange) = levels.map { Tier.of(it) }.toSet()
        assertEquals("first 5", setOf(Tier.EASY), tiersIn(1..5))
        assertEquals("last 5", setOf(Tier.EXTREME), tiersIn(496..500))
        assertTrue("no Extreme in the first 75", Tier.EXTREME !in tiersIn(1..75))
        assertTrue("no Easy in the last 125", Tier.EASY !in tiersIn(376..500))
        assertEquals("last 25", setOf(Tier.SUPER_HARD, Tier.EXTREME), tiersIn(476..500))
        for (tier in Tier.entries) assertEquals(tier.label, tier.count, levelsOf(tier).size)
        for (level in 6..495) {
            assertTrue("3 in a row at $level", (level - 2..level).map { Tier.of(it) }.toSet().size > 1)
        }
    }

    @Test
    fun tiersHaveTheRightSizeAndHearts() {
        assertEquals(listOf(6, 8, 10, 12, 15), Tier.entries.map { it.size })
        assertEquals(listOf(3, 3, 3, 3, 1), Tier.entries.map { it.hearts })
        for (level in sample) {
            val b = LevelGenerator.generate(level)
            assertEquals(Tier.of(level).size to Tier.of(level).size, b.cols to b.rows)
        }
    }

    /** Each tier must need longer chains and offer a smaller share of safe arrows than the one before. */
    @Test
    fun eachTierIsHarderThanTheLast() {
        fun levels(t: Tier) = levelsOf(t).map { LevelGenerator.generate(it).analyze()!! }
        val stats = Tier.entries.map { t ->
            val d = levels(t)
            d.map { it.rounds }.average() to d.map { it.freeAtStart.toDouble() / it.arrows }.average()
        }
        stats.zipWithNext { a, b ->
            assertTrue("rounds should rise: $stats", b.first > a.first * 1.3)
            assertTrue("safe share should fall: $stats", b.second < a.second * 0.8)
        }
    }

    @Test
    fun extremeStartsWithAlmostNoSafeMoves() {
        for (level in levelsOf(Tier.EXTREME)) {
            val d = LevelGenerator.generate(level).analyze()!!
            assertTrue("level $level has ${d.freeAtStart} safe arrows", d.freeAtStart <= 6)
            assertTrue("level $level has only ${d.arrows} arrows", d.arrows >= 150)
        }
    }

    @Test
    fun earlyLevelsStayGentle() {
        for (level in 1..5) {
            val d = LevelGenerator.generate(level).analyze()!!
            assertTrue("level $level is too hard: ${d.rounds} rounds", d.rounds <= 4)
        }
    }

    @Test
    fun printDifficultyTable() {
        val letters = all.map { Tier.of(it).label.split(" ").joinToString("") { w -> w.take(1) }.let { s -> if (Tier.of(it) == Tier.EXTREME) "X" else if (s == "SH") "S" else s } }
        letters.chunked(25).forEachIndexed { i, c -> println("plan %3d ".format(i * 25 + 1) + c.joinToString("")) }
        println("level  size   arrows  rounds  freeAtStart  tier")
        for (level in all step 20) {
            val b = LevelGenerator.generate(level)
            val d = b.analyze()!!
            println(
                "%5d  %2dx%-3d %6d  %6d  %11d  %s".format(
                    level, b.cols, b.rows, d.arrows, d.rounds, d.freeAtStart, Tier.of(level).label
                )
            )
        }
    }
}
