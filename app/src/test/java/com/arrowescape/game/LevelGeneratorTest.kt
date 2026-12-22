package com.arrowescape.game

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class LevelGeneratorTest {

    private fun fingerprint(b: Board) =
        b.arrows().sortedBy { it.y * b.cols + it.x }.joinToString { "${it.x},${it.y},${it.dir}" }

    @Test
    fun everyLevelIsSolvable() {
        for (level in 1..300) {
            val d = LevelGenerator.generate(level).analyze()
            assertNotNull("level $level is not solvable", d)
            assertTrue("level $level has too few arrows", d!!.arrows >= 3)
        }
    }

    @Test
    fun levelsAreDeterministic() {
        for (level in 1..50) {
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
        for (level in 1..120) {
            repeat(5) {
                val b = LevelGenerator.generate(level)
                while (b.count > 0) {
                    val free = b.freeArrows()
                    assertTrue("level $level got stuck with ${b.count} arrows left", free.isNotEmpty())
                    b.remove(free.random(rnd))
                }
            }
        }
    }

    @Test
    fun difficultyRisesWithLevel() {
        fun avgRounds(range: IntRange) = range.map { LevelGenerator.generate(it).analyze()!!.rounds }.average()
        val early = avgRounds(1..5)
        val mid = avgRounds(16..20)
        val late = avgRounds(36..40)
        assertTrue("early $early should be easier than mid $mid", early < mid)
        assertTrue("mid $mid should be easier than late $late", mid < late)
    }

    @Test
    fun earlyLevelsStayGentle() {
        for (level in 1..2) {
            val d = LevelGenerator.generate(level).analyze()!!
            assertTrue("level $level is too hard: ${d.rounds} rounds", d.rounds <= 4)
        }
    }

    @Test
    fun printDifficultyTable() {
        println("level  size   arrows  rounds(target)  freeAtStart  label")
        for (level in listOf(1, 2, 3, 4, 5, 6, 8, 10, 12, 15, 20, 25, 30, 40, 50, 75, 100)) {
            val b = LevelGenerator.generate(level)
            val d = b.analyze()!!
            println(
                "%5d  %2dx%-3d %6d  %6d(%d)  %11d  %s".format(
                    level, b.cols, b.rows, d.arrows, d.rounds, LevelGenerator.targetRounds(level), d.freeAtStart, d.label
                )
            )
        }
    }
}
