package com.skedarrow.game

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.stream.IntStream
import kotlin.random.Random
import kotlin.streams.toList

class LevelGeneratorTest {

    private companion object {
        /** Taken from version 3.8.0. */
        const val CORE_HASH = -2003342088

        /** Every level's board, built once on all processor cores. Index 0 is level 1. */
        val boards: List<Board> by lazy {
            IntStream.rangeClosed(1, LevelGenerator.TOTAL_LEVELS).parallel().mapToObj(LevelGenerator::generate).toList()
        }
    }

    private fun fingerprint(b: Board) =
        b.arrows().sortedBy { it.y * b.cols + it.x }.joinToString { "${it.x},${it.y},${it.dir}" }

    private val all = 1..LevelGenerator.TOTAL_LEVELS
    private fun levelsOf(t: Tier) = all.filter { Tier.of(it) == t }

    /** The levels whose tiers follow the rules of [LevelPlan.allowed]. */
    private val core = 1..LevelPlan.CORE

    /** Samples every tier, including its first and last level. */
    private val sample = (core step 9) + (all step 47) + Tier.entries.flatMap { listOf(levelsOf(it).first(), levelsOf(it).last()) }

    @Test
    fun everyLevelIsSolvable() {
        for (level in 1..LevelGenerator.TOTAL_LEVELS) {
            val d = boards[level - 1].analyze()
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
        assertEquals(5000, LevelGenerator.TOTAL_LEVELS)
        assertEquals(500, LevelPlan.CORE)
        fun tiersIn(levels: IntRange) = levels.map { Tier.of(it) }.toSet()
        assertEquals("first 5", setOf(Tier.EASY), tiersIn(1..5))
        assertEquals("last 5", setOf(Tier.EXTREME), tiersIn(496..500))
        assertTrue("no Extreme in the first 75", Tier.EXTREME !in tiersIn(1..75))
        assertTrue("no Easy in the last 125", Tier.EASY !in tiersIn(376..500))
        assertEquals("last 25", setOf(Tier.SUPER_HARD, Tier.EXTREME), tiersIn(476..500))
        for (tier in Tier.entries) assertEquals(tier.label, tier.count, core.count { Tier.of(it) == tier })
        for (level in all) {
            if (level < 8 || level in 496..500) continue // the fixed ones at each end
            assertTrue("3 in a row at $level", (level - 2..level).map { Tier.of(it) }.toSet().size > 1)
        }
    }

    /** After the first 500, every 25 levels hold the same mix. */
    @Test
    fun laterLevelsKeepTheMix() {
        assertEquals(LevelPlan.BLOCK, LevelPlan.BLOCK_MIX.sum())
        for (block in (LevelPlan.CORE + 1..LevelGenerator.TOTAL_LEVELS).chunked(LevelPlan.BLOCK)) {
            assertEquals("from ${block.first()}", LevelPlan.BLOCK_MIX, Tier.entries.map { t -> block.count { Tier.of(it) == t } })
        }
    }

    /** Players have stars on these boards, and the daily puzzles use them, so an update must not change them. */
    @Test
    fun theFirst500LevelsNeverChange() {
        assertEquals(CORE_HASH, core.joinToString("|") { fingerprint(boards[it - 1]) }.hashCode())
    }

    @Test
    fun noTwoLevelsAreTheSame() {
        val seen = HashMap<String, Int>()
        for (level in all) seen.put(fingerprint(boards[level - 1]), level)?.let { throw AssertionError("level $level is the same as $it") }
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
        fun levels(t: Tier) = levelsOf(t).map { boards[it - 1].analyze()!! }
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
            val d = boards[level - 1].analyze()!!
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
        for (level in (core step 20) + (all step 250)) {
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
