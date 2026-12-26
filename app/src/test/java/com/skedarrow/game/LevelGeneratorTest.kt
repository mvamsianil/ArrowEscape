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
        /** Taken from version 4.0.0. */
        const val CORE_HASH = -1843423052

        /** Every level's board, built once on all processor cores. Index 0 is level 1. */
        val boards: List<Board> by lazy {
            IntStream.rangeClosed(1, LevelGenerator.TOTAL_LEVELS).parallel().mapToObj(LevelGenerator::generate).toList()
        }
    }

    private object Stats {
        /** Measured once on all processor cores, like [boards]. Null if a board can't be solved. */
        val difficulty: List<Difficulty?> by lazy { boards.parallelStream().map { java.util.Optional.ofNullable(it.analyze()) }.toList().map { it.orElse(null) } }
        val ring: List<Double> by lazy { boards.parallelStream().map { it.ringness() }.toList() }
        val peel: List<Double> by lazy { boards.parallelStream().map { it.peelMistakes() }.toList() }
    }

    private fun fingerprint(b: Board) =
        b.arrows().sortedBy { it.y * b.cols + it.x }.joinToString { "${it.x},${it.y},${it.dir},${it.steps}" }

    private val all = 1..LevelGenerator.TOTAL_LEVELS
    private fun levelsOf(t: Tier) = all.filter { Tier.of(it) == t }

    /** The levels whose tiers follow the rules of [LevelPlan.allowed]. */
    private val core = 1..LevelPlan.CORE

    /** Samples every tier, including its first and last level. */
    private val sample = (core step 9) + (all step 47) + Tier.entries.flatMap { listOf(levelsOf(it).first(), levelsOf(it).last()) }

    @Test
    fun everyLevelIsSolvable() {
        for (level in 1..LevelGenerator.TOTAL_LEVELS) {
            val d = Stats.difficulty[level - 1]
            assertNotNull("level $level is not solvable", d)
            assertTrue("level $level has too few arrows", d!!.arrows >= 8)
        }
    }

    @Test
    fun levelsAreDeterministic() {
        val again = sample.distinct().parallelStream().map { it to fingerprint(LevelGenerator.generate(it)) }.toList()
        for ((level, print) in again) assertEquals("level $level changed between runs", fingerprint(boards[level - 1]), print)
    }

    /** Tapping free arrows in any random order must always clear the board: the player can never get stuck. */
    @Test
    fun randomPlayNeverGetsStuck() {
        val rnd = Random(42)
        for (level in sample) {
            val original = boards[level - 1]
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
        assertEquals("last 5", setOf(Tier.SUPER_EXTREME), tiersIn(496..500))
        assertTrue("no Extreme in the first 75", Tier.EXTREME !in tiersIn(1..75))
        assertTrue("no Super Extreme in the first 300", Tier.SUPER_EXTREME !in tiersIn(1..300))
        assertTrue("no Easy in the last 125", Tier.EASY !in tiersIn(376..500))
        assertEquals("last 25", setOf(Tier.SUPER_HARD, Tier.EXTREME, Tier.SUPER_EXTREME), tiersIn(476..500))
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

    /** Players have stars and best times on these boards, and the daily puzzles use them, so a small update must not change them. */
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
        assertEquals(listOf(7 to 7, 9 to 10, 11 to 13, 13 to 16, 15 to 19, 17 to 22), Tier.entries.map { it.cols to it.rows })
        assertEquals(listOf(3, 3, 3, 3, 1, 1), Tier.entries.map { it.hearts })
        for (level in sample) {
            val b = boards[level - 1]
            assertEquals(Tier.of(level).cols to Tier.of(level).rows, b.cols to b.rows)
        }
    }

    /** Each tier must need longer chains than the one before, without offering a larger share of safe arrows. */
    @Test
    fun eachTierIsHarderThanTheLast() {
        fun levels(t: Tier) = levelsOf(t).map { Stats.difficulty[it - 1]!! }
        val stats = Tier.entries.map { t ->
            val d = levels(t)
            d.map { it.rounds }.average() to d.map { it.freeAtStart.toDouble() / it.arrows }.average()
        }
        stats.zipWithNext { a, b ->
            assertTrue("rounds should rise: $stats", b.first > a.first * 1.1)
            assertTrue("safe share should not rise: $stats", b.second < a.second * 1.1)
        }
    }

    @Test
    fun hardestTiersStartWithFewSafeMoves() {
        for (tier in listOf(Tier.EXTREME, Tier.SUPER_EXTREME)) {
            val d = levelsOf(tier).map { Stats.difficulty[it - 1]!! }
            println("$tier safe at the start: ${d.groupingBy { it.freeAtStart }.eachCount().toSortedMap()}")
            val share = d.map { it.freeAtStart.toDouble() / it.arrows }
            assertTrue("$tier: ${share.average()} on average", share.average() < 0.05)
            assertTrue("$tier: ${share.max()} at most", share.max() < 0.15)
            assertTrue("$tier: only ${d.minOf { it.arrows }} arrows", d.minOf { it.arrows } >= 80)
        }
    }

    /** Which arrows each tier has: single cells, then straight ones, then L shapes, then snakes. */
    @Test
    fun tiersHaveTheRightArrows() {
        val longest = mapOf(Tier.EASY to 1, Tier.MEDIUM to 3, Tier.HARD to 4, Tier.SUPER_HARD to 5, Tier.EXTREME to 12, Tier.SUPER_EXTREME to 12)
        val corners = mapOf(Tier.EASY to 0, Tier.MEDIUM to 0, Tier.HARD to 1, Tier.SUPER_HARD to 1, Tier.EXTREME to 4, Tier.SUPER_EXTREME to 5)
        for (tier in Tier.entries) {
            val arrows = levelsOf(tier).flatMap { boards[it - 1].arrows() }
            assertEquals(tier.label, longest[tier], arrows.maxOf { it.length })
            assertEquals(tier.label, corners[tier], arrows.maxOf { it.bends })
        }
    }

    /** No arrow may wait for itself, and the cell behind a head is always its neck. */
    @Test
    fun arrowsAreWellFormed() {
        for (b in boards) for (a in b.arrows()) {
            assertEquals(a.length, a.cells.toSet().size)
            assertTrue(a.steps.isEmpty() || a.steps[0] == a.dir.opposite)
            var x = a.x + a.dir.dx
            var y = a.y + a.dir.dy
            while (b.inside(x, y)) {
                assertTrue("in its own way", b[x, y] !== a)
                x += a.dir.dx
                y += a.dir.dy
            }
        }
    }

    /** Up to 3.9.1 this was 0.7 on Medium and 0.85 on Extreme, so every board could be peeled like an onion. */
    @Test
    fun boardsAreNotClearedFromTheOutsideIn() {
        for (tier in Tier.entries.drop(1)) {
            val rings = levelsOf(tier).map { Stats.ring[it - 1] }
            println("$tier ring ${rings.average()}, highest ${rings.max()}")
            assertTrue("$tier: ${rings.average()}", rings.average() < 0.25)
        }
    }

    /** Always trying the outermost arrow first should go wrong often. On the old boards it was 0.3 to 0.5 wrong taps per arrow. */
    @Test
    fun peelingIsNoStrategy() {
        for (tier in Tier.entries.drop(1)) {
            val wrong = levelsOf(tier).map { Stats.peel[it - 1] }.average()
            println("$tier wrong taps per arrow when peeling: $wrong")
            assertTrue("$tier: $wrong", wrong > 0.6)
        }
    }

    @Test
    fun neighbouringLevelsHaveDifferentLayouts() {
        for (level in all.drop(1)) assertTrue("level $level", LevelGenerator.layout(level) != LevelGenerator.layout(level - 1))
        for (tier in Tier.entries) assertEquals(LevelGenerator.Layout.entries.toSet(), levelsOf(tier).map(LevelGenerator::layout).toSet())
    }

    @Test
    fun earlyLevelsStayGentle() {
        for (level in 1..5) {
            val d = LevelGenerator.generate(level).analyze()!!
            assertTrue("level $level is too hard: ${d.rounds} rounds", d.rounds <= 6)
        }
    }

    @Test
    fun printDifficultyTable() {
        val letters = all.map { Tier.of(it).label.split(" ").joinToString("") { w -> w.take(1) }.let { s -> if (Tier.of(it) == Tier.SUPER_EXTREME) "Z" else if (Tier.of(it) == Tier.EXTREME) "X" else if (s == "SH") "S" else s } }
        letters.chunked(25).forEachIndexed { i, c -> println("plan %3d ".format(i * 25 + 1) + c.joinToString("")) }
        for (t in Tier.entries) { // for the README
            val levels = core.filter { Tier.of(it) == t }
            val d = levels.map { Stats.difficulty[it - 1]!! }
            println("average %-13s %6.1f arrows %5.1f safe %5.1f rounds".format(
                t.label, d.map { it.arrows }.average(), d.map { it.freeAtStart }.average(), d.map { it.rounds }.average()
            ))
        }
        println("level  size   arrows  rounds  freeAtStart  tier")
        for (level in (core step 20) + (all step 250)) {
            val b = boards[level - 1]
            val d = b.analyze()!!
            println(
                "%5d  %2dx%-3d %6d  %6d  %11d  %s".format(
                    level, b.cols, b.rows, d.arrows, d.rounds, d.freeAtStart, Tier.of(level).label
                )
            )
        }
    }
}
