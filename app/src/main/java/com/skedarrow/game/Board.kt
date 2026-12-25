package com.skedarrow.game

import kotlin.random.Random

enum class Dir(val dx: Int, val dy: Int, val angle: Float) {
    UP(0, -1, -90f),
    DOWN(0, 1, 90f),
    LEFT(-1, 0, 180f),
    RIGHT(1, 0, 0f)
}

class Arrow(val id: Int, val x: Int, val y: Int, val dir: Dir)

class Board(val cols: Int, val rows: Int) {
    private val cells = arrayOfNulls<Arrow>(cols * rows)
    var count = 0
        private set

    fun inside(x: Int, y: Int) = x in 0 until cols && y in 0 until rows

    operator fun get(x: Int, y: Int): Arrow? = if (inside(x, y)) cells[y * cols + x] else null

    fun place(a: Arrow) {
        if (cells[a.y * cols + a.x] == null) count++
        cells[a.y * cols + a.x] = a
    }

    fun remove(a: Arrow) {
        if (cells[a.y * cols + a.x] === a) {
            cells[a.y * cols + a.x] = null
            count--
        }
    }

    /** First arrow standing in [a]'s way, or null if it can fly off the board. */
    fun blocker(a: Arrow): Arrow? = blockerFrom(a.x, a.y, a.dir)

    fun blockerFrom(x: Int, y: Int, dir: Dir): Arrow? {
        var cx = x + dir.dx
        var cy = y + dir.dy
        while (inside(cx, cy)) {
            cells[cy * cols + cx]?.let { return it }
            cx += dir.dx
            cy += dir.dy
        }
        return null
    }

    fun arrows(): List<Arrow> = cells.filterNotNull()

    fun copy(): Board = Board(cols, rows).also { c -> arrows().forEach { c.place(it) } }

    fun freeArrows(): List<Arrow> = arrows().filter { blocker(it) == null }
}

/** Difficulty tiers. Each has its own board size. [LevelPlan] decides which level gets which tier. */
enum class Tier(
    val label: String,
    /** How many of the first [LevelPlan.CORE] levels are in this tier. */
    val count: Int,
    /** The board is [size] x [size] cells. */
    val size: Int,
    /** Wrong moves allowed, counting the one that ends the level. */
    val hearts: Int,
    val hints: Int
) {
    EASY("Easy", 60, 6, 3, 3),
    MEDIUM("Medium", 100, 8, 3, 3),
    HARD("Hard", 120, 10, 3, 3),
    SUPER_HARD("Super Hard", 120, 12, 3, 3),
    EXTREME("Extreme", 100, 15, 1, 1);

    companion object {
        /** [level] can also be a [Daily] puzzle. */
        fun of(level: Int): Tier = if (level < 0) Daily.tier(Daily.day(level)) else LevelPlan.tier(level)
    }
}

/**
 * The order of the tiers: a random mix that is the same for every player. The first [CORE] levels build
 * up from Easy to Extreme, and [allowed] holds their rules. After that every [BLOCK] levels hold the same
 * mix of all tiers, so the game goes on without being Extreme all the time.
 */
object LevelPlan {

    /** The levels the game had up to 3.8.0. The daily puzzles come from these, so they must never change. */
    const val CORE = 500
    private const val FIXED = 5
    private const val MAX_IN_A_ROW = 2
    /** The levels after [CORE] come in blocks of this many. */
    const val BLOCK = 25
    /** How many levels of each tier are in a block, from Easy to Extreme. */
    val BLOCK_MIX = listOf(2, 5, 6, 7, 5)
    private const val TOTAL = LevelGenerator.TOTAL_LEVELS
    /** Indexed by level; index 0 is unused. */
    private val tiers = extend(arrange())
    private val progress = DoubleArray(TOTAL + 1).also { p ->
        for (tier in Tier.entries) {
            val levels = (1..CORE).filter { tiers[it] == tier }
            levels.forEachIndexed { i, level -> p[level] = i.toDouble() / (levels.size - 1) }
        }
        // The later levels start halfway up their tier and reach the top at the very end.
        for (level in CORE + 1..TOTAL) p[level] = 0.5 + 0.5 * (level - CORE) / (TOTAL - CORE)
    }

    fun tier(level: Int): Tier = tiers[level.coerceIn(1, TOTAL)]

    /** From 0 to 1: how hard a level is for its tier. It rises over the first [CORE] levels and again after them. */
    fun progress(level: Int): Double = progress[level]

    fun allowed(level: Int, tier: Tier): Boolean = when {
        level <= FIXED -> tier == Tier.EASY
        level > CORE - FIXED -> tier == Tier.EXTREME
        level <= 75 && tier == Tier.EXTREME -> false
        level > CORE - 125 && tier == Tier.EASY -> false
        level > CORE - 25 && (tier == Tier.MEDIUM || tier == Tier.HARD) -> false
        else -> true
    }

    /** Adds the levels after [CORE] to [core], block by block. */
    private fun extend(core: Array<Tier>): List<Tier> {
        val rnd = Random(20_261_225)
        val plan = ArrayList<Tier>(TOTAL + 1)
        plan += core
        val mix = Tier.entries.flatMap { t -> List(BLOCK_MIX[t.ordinal]) { t } }
        while (plan.size <= TOTAL) {
            // Shuffle again until there is no run longer than MAX_IN_A_ROW, counting the levels just before.
            val before = plan.takeLast(MAX_IN_A_ROW)
            plan += generateSequence { mix.shuffled(rnd) }.first { block ->
                (before + block).windowed(MAX_IN_A_ROW + 1).none { it.toSet().size == 1 }
            }
        }
        return plan
    }

    /** The order of the first [CORE] levels. */
    private fun arrange(): Array<Tier> {
        val rnd = Random(20_261_222)
        val middle = FIXED + 1..CORE - FIXED
        val deck = Tier.entries.flatMap { t ->
            val fixed = if (t == Tier.EASY || t == Tier.EXTREME) FIXED else 0
            List(t.count - fixed) { t }
        }.shuffled(rnd)
        val plan = Array(CORE + 1) { level ->
            when {
                level <= FIXED -> Tier.EASY
                level in middle -> deck[level - middle.first]
                else -> Tier.EXTREME
            }
        }

        fun fits(level: Int): Boolean {
            if (!allowed(level, plan[level])) return false
            // No run longer than MAX_IN_A_ROW may include this level.
            for (start in level - MAX_IN_A_ROW..level) {
                val end = start + MAX_IN_A_ROW
                if (start >= 1 && end <= middle.last && (start..end).all { plan[it] == plan[level] }) return false
            }
            return true
        }

        // Swap each misplaced level with random others until both fit.
        var misplaced = middle.filterNot(::fits)
        while (misplaced.isNotEmpty()) {
            for (a in misplaced) {
                if (fits(a)) continue
                for (attempt in 1..1000) {
                    val b = middle.random(rnd)
                    val old = plan[a]
                    plan[a] = plan[b]
                    plan[b] = old
                    if (fits(a) && fits(b)) break
                    plan[b] = plan[a]
                    plan[a] = old
                }
            }
            misplaced = middle.filterNot(::fits)
        }
        return plan
    }
}

/** Measurements of how hard a board is to solve. */
data class Difficulty(
    /** Rounds needed if every free arrow is removed each round = longest chain of dependencies. */
    val rounds: Int,
    /** Arrows that can be tapped safely at the start. Fewer means more traps. */
    val freeAtStart: Int,
    val arrows: Int
)

/** Solves a copy of [this] by removing all free arrows each round. Returns null if it gets stuck. */
fun Board.analyze(): Difficulty? {
    val copy = copy()
    val total = copy.count
    val firstFree = copy.freeArrows().size
    var rounds = 0
    while (copy.count > 0) {
        val free = copy.freeArrows()
        if (free.isEmpty()) return null
        free.forEach { copy.remove(it) }
        rounds++
    }
    return Difficulty(rounds, firstFree, total)
}

object LevelGenerator {

    const val TOTAL_LEVELS = 5000

    /** What a level's boards are built from. */
    private class Spec(
        val size: Int,
        /** Smallest and largest share of the cells to fill. The hardest board in between is kept. */
        val minFill: Double,
        val maxFill: Double,
        /** Chance that an arrow is placed where it blocks the most free arrows, not at random. */
        val trap: Double,
        /** Boards to build. The hardest one is kept, except in the Easy tier. */
        val candidates: Int
    )

    private fun spec(level: Int): Spec {
        val tier = Tier.of(level)
        val p = LevelPlan.progress(level)
        fun ramp(from: Double, to: Double) = from + (to - from) * p
        return when (tier) {
            Tier.EASY -> ramp(0.30, 0.60).let { Spec(tier.size, it, it, ramp(0.0, 0.35), 1) }
            Tier.MEDIUM -> ramp(0.60, 0.68).let { Spec(tier.size, it, it, ramp(0.40, 0.60), 4) }
            Tier.HARD -> Spec(tier.size, 0.65, 0.75, ramp(0.65, 0.80), 6)
            Tier.SUPER_HARD -> Spec(tier.size, 0.65, 0.85, ramp(0.85, 0.93), 8)
            Tier.EXTREME -> Spec(tier.size, 0.70, 0.95, ramp(0.98, 1.0), 12)
        }
    }

    /**
     * Builds the level in reverse removal order: each new arrow only gets a direction whose
     * path is clear of the arrows already placed. Anything that later ends up in its path was
     * placed after it, so "is blocked by" always points to a newer arrow. That means there are
     * no cycles and the board is solvable from any state the player can reach.
     *
     * Several candidate boards are built and the one with the fewest safe moves is kept: few
     * free arrows at the start, and few per round after that.
     *
     * A negative [level] is a [Daily] puzzle, which is the same board as one of the first [LevelPlan.CORE] levels.
     */
    fun generate(level: Int): Board {
        if (level < 0) return generate(Daily.puzzle(Daily.day(level)))
        require(level in 1..TOTAL_LEVELS) { "No level $level" }
        val rnd = Random(level * 7919L + 104729L)
        val spec = spec(level)
        return (1..spec.candidates).map { build(spec, rnd) }.minBy { b ->
            val d = b.analyze()!!
            (d.freeAtStart + d.arrows.toDouble() / d.rounds) / d.arrows
        }
    }

    private fun build(spec: Spec, rnd: Random): Board {
        val n = spec.size
        val board = Board(n, n)
        val minCount = (n * n * spec.minFill).toInt()
        val maxCount = (n * n * spec.maxFill).toInt()
        val placed = ArrayList<Arrow>(maxCount)
        var freeCount = 0
        // Any board along the way is a valid level, so remember where the share of free arrows was lowest.
        var bestShare = Double.MAX_VALUE
        var bestCount = 0
        // Per cell: how many free arrows an arrow placed there would block...
        val blocks = IntArray(n * n)
        // ...and the longest chain of arrows that would have to wait for it.
        val chain = IntArray(n * n)
        val free = BooleanArray(n * n)
        var longest = 1

        while (placed.size < maxCount) {
            val smart = rnd.nextDouble() < spec.trap
            var bestScore = Double.NEGATIVE_INFINITY
            var bestCell = -1
            var bestDir = Dir.UP
            for (cell in 0 until n * n) {
                val x = cell % n
                val y = cell / n
                if (board[x, y] != null) continue
                for (dir in Dir.entries) {
                    if (board.blockerFrom(x, y, dir) != null) continue
                    val score = if (smart) {
                        val path = pathLength(n, x, y, dir)
                        val depth = minOf(x, y, n - 1 - x, n - 1 - y)
                        // Fill the middle first, while there's still room outside to block it. An arrow
                        // at the edge pointing out can never be blocked, so avoid those.
                        blocks[cell] * 4.0 + chain[cell] * 1.5 / longest + depth * 3.0 +
                            (if (path == 0) -6.0 else path * 0.1) + rnd.nextDouble() * 0.5
                    } else {
                        rnd.nextDouble()
                    }
                    if (score > bestScore) {
                        bestScore = score
                        bestCell = cell
                        bestDir = dir
                    }
                }
            }
            if (bestCell < 0) break // no cell has a clear path left

            val x = bestCell % n
            val y = bestCell / n
            // The nearest arrow on each side stops being free if it points here.
            for (side in Dir.entries) {
                val a = board.blockerFrom(x, y, side) ?: continue
                if (a.dir.dx != -side.dx || a.dir.dy != -side.dy || !free[a.y * n + a.x]) continue
                free[a.y * n + a.x] = false
                freeCount--
                forEachOnPath(n, a.x, a.y, a.dir) { blocks[it]-- }
            }
            val arrow = Arrow(placed.size, x, y, bestDir)
            board.place(arrow)
            placed += arrow
            free[bestCell] = true
            freeCount++
            val share = freeCount.toDouble() / placed.size
            if (placed.size >= minCount && share <= bestShare) {
                bestShare = share
                bestCount = placed.size
            }
            val height = chain[bestCell] + 1
            if (height > longest) longest = height
            forEachOnPath(n, x, y, bestDir) {
                blocks[it]++
                // Everything waiting on this cell now waits on the new arrow too.
                if (height > chain[it]) chain[it] = height
            }
        }
        if (bestCount == 0) return board // ran out of room early
        return Board(n, n).also { b -> placed.take(bestCount).forEach { b.place(it) } }
    }

    private inline fun forEachOnPath(n: Int, x: Int, y: Int, dir: Dir, action: (Int) -> Unit) {
        var cx = x + dir.dx
        var cy = y + dir.dy
        while (cx in 0 until n && cy in 0 until n) {
            action(cy * n + cx)
            cx += dir.dx
            cy += dir.dy
        }
    }

    private fun pathLength(n: Int, x: Int, y: Int, d: Dir): Int = when (d) {
        Dir.UP -> y
        Dir.DOWN -> n - 1 - y
        Dir.LEFT -> x
        Dir.RIGHT -> n - 1 - x
    }
}
