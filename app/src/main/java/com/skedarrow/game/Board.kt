package com.skedarrow.game

import java.util.BitSet
import kotlin.math.abs
import kotlin.math.sqrt
import kotlin.random.Random

enum class Dir(val dx: Int, val dy: Int, val angle: Float) {
    UP(0, -1, -90f),
    DOWN(0, 1, 90f),
    LEFT(-1, 0, 180f),
    RIGHT(1, 0, 0f);

    val opposite: Dir get() = when (this) {
        UP -> DOWN
        DOWN -> UP
        LEFT -> RIGHT
        RIGHT -> LEFT
    }
}

/** A cell of the board. */
data class Cell(val x: Int, val y: Int)

/**
 * An arrow of one or more cells. It moves like a snake: the head at ([x], [y]) flies off in direction [dir] and the
 * body follows it, so only the cells in front of the head have to be clear. [steps] leads from the head back
 * to the tail, one direction per cell. It is empty for an arrow of a single cell.
 */
class Arrow(val id: Int, val x: Int, val y: Int, val dir: Dir, val steps: List<Dir> = emptyList()) {
    /** Every cell it covers, from the head to the tail. */
    val cells: List<Cell> = ArrayList<Cell>(steps.size + 1).also { cells ->
        cells += Cell(x, y)
        for (d in steps) cells += Cell(cells.last().x + d.dx, cells.last().y + d.dy)
    }
    val length get() = steps.size + 1
    /** How many corners the body has. */
    val bends get() = steps.zipWithNext().count { (a, b) -> a != b }
}

class Board(val cols: Int, val rows: Int) {
    private val cells = arrayOfNulls<Arrow>(cols * rows)
    /** Arrows left. */
    var count = 0
        private set

    fun inside(x: Int, y: Int) = x in 0 until cols && y in 0 until rows

    operator fun get(x: Int, y: Int): Arrow? = if (inside(x, y)) cells[y * cols + x] else null

    /** Puts [a] on the board. All its cells must be on the board and empty. */
    fun place(a: Arrow) {
        require(a.cells.all { inside(it.x, it.y) && this[it.x, it.y] == null }) { "No room for arrow ${a.id}" }
        for (c in a.cells) cells[c.y * cols + c.x] = a
        count++
    }

    fun remove(a: Arrow) {
        if (this[a.x, a.y] !== a) return
        for (c in a.cells) cells[c.y * cols + c.x] = null
        count--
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

    /** Every arrow once, in the order of their heads. */
    fun arrows(): List<Arrow> = cells.filterIndexed { i, a -> a != null && a.y * cols + a.x == i }.filterNotNull()

    fun copy(): Board = Board(cols, rows).also { c -> arrows().forEach { c.place(it) } }

    fun freeArrows(): List<Arrow> = arrows().filter { blocker(it) == null }
}

/** Difficulty tiers. Each has its own board size. [LevelPlan] decides which level gets which tier. */
enum class Tier(
    val label: String,
    /** How many of the first [LevelPlan.CORE] levels are in this tier. */
    val count: Int,
    /** The board is taller than wide, like a phone, so its cells can be as big as possible. */
    val cols: Int,
    val rows: Int,
    /** Wrong moves allowed, counting the one that ends the level. */
    val hearts: Int,
    val hints: Int
) {
    EASY("Easy", 60, 7, 7, 3, 3),
    MEDIUM("Medium", 100, 9, 10, 3, 3),
    HARD("Hard", 120, 11, 13, 3, 3),
    SUPER_HARD("Super Hard", 110, 13, 16, 3, 3),
    EXTREME("Extreme", 80, 15, 19, 1, 1),
    SUPER_EXTREME("Super Extreme", 30, 17, 22, 1, 1);

    companion object {
        /** [level] can also be a [Daily] puzzle. */
        fun of(level: Int): Tier = if (level < 0) Daily.tier(Daily.day(level)) else LevelPlan.tier(level)
    }
}

/**
 * The order of the tiers: a random mix that is the same for every player. The first [CORE] levels build
 * up from Easy to Super Extreme, and [allowed] holds their rules. After that every [BLOCK] levels hold the same
 * mix of all tiers, so the game goes on without being Extreme all the time.
 */
object LevelPlan {

    /** The levels that build up. The daily puzzles come from these, so they must not change after a release. */
    const val CORE = 500
    private const val FIXED = 5
    private const val MAX_IN_A_ROW = 2
    /** The levels after [CORE] come in blocks of this many. */
    const val BLOCK = 25
    /** How many levels of each tier are in a block, from Easy to Super Extreme. */
    val BLOCK_MIX = listOf(2, 5, 5, 6, 4, 3)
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
        level > CORE - FIXED -> tier == Tier.SUPER_EXTREME
        level <= 300 && tier == Tier.SUPER_EXTREME -> false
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
            val fixed = if (t == Tier.EASY || t == Tier.SUPER_EXTREME) FIXED else 0
            List(t.count - fixed) { t }
        }.shuffled(rnd)
        val plan = Array(CORE + 1) { level ->
            when {
                level <= FIXED -> Tier.EASY
                level in middle -> deck[level - middle.first]
                else -> Tier.SUPER_EXTREME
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

/** The round in which each arrow can leave if every free arrow is removed each round, by arrow id. */
fun Board.rounds(): Map<Int, Int> {
    val copy = copy()
    val rounds = HashMap<Int, Int>()
    var n = 0
    while (copy.count > 0) {
        val free = copy.freeArrows()
        check(free.isNotEmpty()) { "This board can't be solved" }
        for (a in free) {
            rounds[a.id] = n
            copy.remove(a)
        }
        n++
    }
    return rounds
}

/**
 * How strongly a board is cleared from the outside in: the correlation between how far an arrow's head is from
 * the edge and the round in which it can leave. Near 1, peeling the board like an onion always works. Near 0,
 * the distance to the edge says nothing.
 */
fun Board.ringness(): Double {
    val rounds = rounds()
    val arrows = arrows()
    val depth = arrows.map { minOf(it.x, it.y, cols - 1 - it.x, rows - 1 - it.y).toDouble() }
    val round = arrows.map { rounds.getValue(it.id).toDouble() }
    val md = depth.average()
    val mr = round.average()
    var dr = 0.0
    var dd = 0.0
    var rr = 0.0
    for (i in depth.indices) {
        dr += (depth[i] - md) * (round[i] - mr)
        dd += (depth[i] - md) * (depth[i] - md)
        rr += (round[i] - mr) * (round[i] - mr)
    }
    return if (dd == 0.0 || rr == 0.0) 0.0 else dr / sqrt(dd * rr)
}

/**
 * Plays the board like someone who always tries the outermost arrow that isn't known to be blocked, and returns
 * the wrong taps per arrow. The higher it is, the less that habit helps.
 */
fun Board.peelMistakes(): Double {
    val copy = copy()
    val total = copy.count
    if (total == 0) return 0.0
    val left = copy.arrows().sortedBy { minOf(it.x, it.y, cols - 1 - it.x, rows - 1 - it.y) }.toMutableList()
    /** What each arrow was last seen to be blocked by. */
    val blockedBy = HashMap<Int, Arrow>()
    var mistakes = 0
    while (left.isNotEmpty()) {
        val a = left.firstOrNull { a -> blockedBy[a.id].let { it == null || copy[it.x, it.y] !== it } } ?: return 0.0
        val blocker = copy.blocker(a)
        if (blocker == null) {
            copy.remove(a)
            left.remove(a)
        } else {
            blockedBy[a.id] = blocker
            mistakes++
        }
    }
    return mistakes.toDouble() / total
}

object LevelGenerator {

    const val TOTAL_LEVELS = 5000

    /** Which parts of a board tend to be cleared last. Neighbouring levels get different ones. */
    enum class Layout {
        /** A spot away from the middle. */
        CORE,
        /** Several spots. */
        CLUSTERS,
        /** One side, in any direction. */
        SWEEP,
        /** Opposite ends of the two halves. */
        HALVES,
        /** A random landscape. */
        MIXED
    }

    /** What a level's boards are built from. */
    private class Spec(
        val cols: Int,
        val rows: Int,
        /** Share of the cells to fill, if there is room. */
        val fill: Double,
        /** Chance that an arrow is placed where it blocks free arrows, not at random. */
        val trap: Double,
        /** Boards to build. The best one is kept, except in the Easy tier. */
        val candidates: Int,
        /** Arrows that can be tapped safely at the start, if the board allows so few. 0 leaves it to chance. */
        val safe: Int,
        /** How often each length is tried, starting with one cell. */
        val lengths: List<Int>,
        /** Share of the arrows of three cells or more that are bent. */
        val bent: Double = 0.0,
        /** Most corners of a bent arrow. One makes an L, more make a snake. */
        val maxBends: Int = 0
    )

    /** Up to 12 cells. */
    private val SNAKES = listOf(14, 16, 16, 14, 10, 8, 6, 5, 4, 3, 2, 2)

    private fun spec(level: Int): Spec {
        val tier = Tier.of(level)
        val p = LevelPlan.progress(level)
        fun ramp(from: Double, to: Double) = from + (to - from) * p
        fun spec(fill: Double, trap: Double, candidates: Int, safe: Int, lengths: List<Int>, bent: Double = 0.0, maxBends: Int = 0) =
            Spec(tier.cols, tier.rows, fill, trap, candidates, safe, lengths, bent, maxBends)
        return when (tier) {
            Tier.EASY -> spec(ramp(0.45, 0.75), ramp(0.0, 0.35), 1, 0, listOf(1))
            Tier.MEDIUM -> spec(ramp(0.75, 0.85), ramp(0.40, 0.60), 3, ramp(12.0, 9.0).toInt(), listOf(30, 35, 35))
            Tier.HARD -> spec(0.88, ramp(0.65, 0.80), 3, ramp(10.0, 7.0).toInt(), listOf(25, 25, 25, 25), 0.35, 1)
            Tier.SUPER_HARD -> spec(0.90, ramp(0.85, 0.93), 3, ramp(7.0, 4.0).toInt(), listOf(22, 20, 20, 20, 18), 0.45, 1)
            Tier.EXTREME -> spec(0.93, ramp(0.98, 1.0), 5, ramp(4.0, 2.0).toInt(), SNAKES, 0.6, 4)
            Tier.SUPER_EXTREME -> spec(0.93, 1.0, 5, 2, SNAKES, 0.65, 5)
        }
    }

    /** Goes through all layouts in a random order before starting again, so no two levels in a row are alike. */
    fun layout(level: Int): Layout {
        fun round(n: Int) = Layout.entries.shuffled(Random(n * 6151L + 20_261_226L))
        val size = Layout.entries.size
        val i = level - 1
        val order = round(i / size).toMutableList()
        // Swap the first two if the round before ended with the first.
        if (i >= size && round(i / size - 1).last() == order[0]) order[0] = order[1].also { order[1] = order[0] }
        return order[i % size]
    }

    /**
     * Builds the level in two steps. [build] places arrows in reverse removal order: each new one only gets a
     * place where the path in front of its head is clear, so it can only be blocked by newer ones. [finish]
     * then adds and turns arrows anywhere, but only if nothing in their path has to wait for them. Either way
     * "has to wait for" never forms a loop, so the board is solvable from any state the player can reach.
     *
     * Several candidate boards are built. The one kept has few safe moves, at the start and per round after
     * that, and can't simply be cleared from the outside in.
     *
     * A negative [level] is a [Daily] puzzle, which is the same board as one of the first [LevelPlan.CORE] levels.
     *
     * Only use arithmetic that gives the same result on every device here, so no sin, cos or pow.
     */
    fun generate(level: Int): Board {
        if (level < 0) return generate(Daily.puzzle(Daily.day(level)))
        require(level in 1..TOTAL_LEVELS) { "No level $level" }
        val rnd = Random(level * 7919L + 104729L)
        val spec = spec(level)
        val layout = layout(level)
        if (spec.candidates == 1) return build(spec, layout, rnd)
        return (1..spec.candidates).map { build(spec, layout, rnd) }.minBy { b ->
            val d = b.analyze()!!
            (2.0 * d.freeAtStart + d.arrows.toDouble() / d.rounds) / d.arrows + RING_COST * b.ringness().coerceAtLeast(0.0)
        }
    }

    private const val RING_COST = 0.3
    /** Share of the cells that [build] fills before [finish] does the rest. */
    private const val BASE_FILL = 0.55
    /** How many places are compared for an arrow that should block others. */
    private const val TRIES = 80

    /** From 0 to 1 per cell: how late it should be cleared. */
    private fun landscape(layout: Layout, cols: Int, rows: Int, rnd: Random): DoubleArray {
        fun between(from: Double, to: Double) = from + (to - from) * rnd.nextDouble()
        fun map(value: (Double, Double) -> Double) =
            DoubleArray(cols * rows) { value((it % cols) / (cols - 1.0), (it / cols) / (rows - 1.0)) }
        fun near(x: Double, y: Double, spot: Pair<Double, Double>): Double {
            val dx = x - spot.first
            val dy = y - spot.second
            return -sqrt(dx * dx + dy * dy)
        }
        /** Close to one side or the other, never the middle. */
        fun side() = if (rnd.nextBoolean()) between(0.05, 0.25) else between(0.75, 0.95)
        val raw = when (layout) {
            Layout.CORE -> {
                val spot = if (rnd.nextBoolean()) side() to rnd.nextDouble() else rnd.nextDouble() to side()
                map { x, y -> near(x, y, spot) }
            }
            Layout.CLUSTERS -> {
                val corners = listOf(0.15 to 0.15, 0.85 to 0.15, 0.15 to 0.85, 0.85 to 0.85).shuffled(rnd)
                val spots = corners.take(2 + rnd.nextInt(3)).map { (x, y) -> x + between(-0.12, 0.12) to y + between(-0.12, 0.12) }
                map { x, y -> spots.maxOf { near(x, y, it) } }
            }
            Layout.SWEEP -> {
                val a = between(-1.0, 1.0)
                val b = if (rnd.nextBoolean()) 1.0 else -1.0
                val upright = rnd.nextBoolean()
                map { x, y -> if (upright) a * x + b * y else a * y + b * x }
            }
            Layout.HALVES -> {
                val upright = rnd.nextBoolean()
                val flip = rnd.nextBoolean()
                map { x, y ->
                    val (across, along) = if (upright) x to y else y to x
                    if ((across < 0.5) != flip) along else 1 - along
                }
            }
            Layout.MIXED -> {
                val n = 4
                val grid = DoubleArray((n + 1) * (n + 1)) { rnd.nextDouble() }
                map { x, y ->
                    val gx = minOf((x * n).toInt(), n - 1)
                    val gy = minOf((y * n).toInt(), n - 1)
                    val fx = x * n - gx
                    val fy = y * n - gy
                    fun at(i: Int, j: Int) = grid[(gy + j) * (n + 1) + gx + i]
                    (at(0, 0) * (1 - fx) + at(1, 0) * fx) * (1 - fy) + (at(0, 1) * (1 - fx) + at(1, 1) * fx) * fy
                }
            }
        }
        val low = raw.min()
        val range = raw.max() - low
        return DoubleArray(raw.size) { (raw[it] - low) / range }
    }

    /** Places the first arrows, and all of them if [Spec.safe] is 0. */
    private fun build(spec: Spec, layout: Layout, rnd: Random): Board {
        val cols = spec.cols
        val rows = spec.rows
        val board = Board(cols, rows)
        val late = landscape(layout, cols, rows, rnd)
        val goal = (cols * rows * if (spec.safe == 0) spec.fill else BASE_FILL).toInt()
        val placed = ArrayList<Arrow>()
        /** The arrows nothing is in the way of yet. */
        val free = ArrayList<Arrow>()
        var filled = 0
        // Every cell and direction a head could have, as cell * 4 + direction.
        val spots = IntArray(cols * rows * 4) { it }

        while (filled < goal) {
            val smart = rnd.nextDouble() < spec.trap
            var length = pick(spec.lengths, rnd).coerceAtMost(goal - filled)
            var bends = if (length >= 3 && rnd.nextDouble() < spec.bent) 1 + rnd.nextInt(minOf(spec.maxBends, length - 2)) else 0
            var best: Arrow? = null
            while (best == null && length > 0) {
                var bestScore = Double.NEGATIVE_INFINITY
                var tries = 0
                // Goes through the spots in a random order, shuffling only as far as needed.
                for (i in spots.indices) {
                    val j = i + rnd.nextInt(spots.size - i)
                    val spot = spots[j]
                    spots[j] = spots[i]
                    spots[i] = spot
                    val x = spot / 4 % cols
                    val y = spot / 4 / cols
                    val dir = Dir.entries[spot % 4]
                    if (board[x, y] != null || board.blockerFrom(x, y, dir) != null) continue
                    val steps = body(board, x, y, dir, length, bends, rnd) ?: continue
                    val arrow = Arrow(placed.size, x, y, dir, steps)
                    val score = if (smart) score(arrow, free, late, cols, rows) + rnd.nextDouble() * 0.5 else 0.0
                    if (score > bestScore) {
                        bestScore = score
                        best = arrow
                    }
                    if (++tries == if (smart) TRIES else 1) break
                }
                // Nothing fits: try without corners, then shorter.
                if (bends > 0) bends-- else length--
            }
            val arrow = best ?: break // no cell has a clear path left

            free.removeAll { hits(it, arrow) }
            board.place(arrow)
            placed += arrow
            free += arrow
            filled += arrow.length
        }
        return finish(cols, rows, placed, spec, rnd)
    }

    /**
     * Fills the holes that are left, then turns free arrows until only [Spec.safe] of them can be tapped at the
     * start. Here an arrow can go anywhere and point anywhere, as long as [Waits] shows that it makes no loop.
     */
    private fun finish(cols: Int, rows: Int, placed: List<Arrow>, spec: Spec, rnd: Random): Board {
        val board = Board(cols, rows)
        val waits = Waits(board)
        for (a in placed) {
            board.place(a)
            waits.set(a)
        }
        if (spec.safe == 0) return board
        var filled = placed.sumOf { it.length }
        val goal = (cols * rows * spec.fill).toInt()

        val holes = (0 until cols * rows).shuffled(rnd).toMutableList()
        while (filled < goal && holes.isNotEmpty()) {
            // While too many arrows are free, start with the cells in front of them, so that they have to wait.
            val gates = waits.free().takeIf { it.size > spec.safe }.orEmpty()
            val cell = holes.firstOrNull { i -> board[i % cols, i / cols] == null && gates.any { inPath(it, i % cols, i / cols) } } ?: holes.first()
            holes.remove(cell)
            val x = cell % cols
            val y = cell / cols
            if (board[x, y] != null) continue
            val rounds = waits.rounds()
            var length = pick(spec.lengths, rnd)
            while (length > 0) {
                val bends = if (length >= 3 && rnd.nextDouble() < spec.bent) 1 + rnd.nextInt(minOf(spec.maxBends, length - 2)) else 0
                val options = Dir.entries.mapNotNull { dir -> body(board, x, y, dir, length, bends, rnd)?.let { Arrow(waits.size, x, y, dir, it) } }
                val arrow = waits.best(options, rounds, rnd)
                if (arrow != null) {
                    board.place(arrow)
                    waits.set(arrow)
                    filled += arrow.length
                    break
                }
                length--
            }
        }

        var free = waits.free()
        while (free.size > spec.safe) {
            val rounds = waits.rounds()
            val (old, new) = free.shuffled(rnd).firstNotNullOfOrNull { a -> waits.best(turns(a), rounds, rnd)?.let { a to it } } ?: break
            board.remove(old)
            board.place(new)
            waits.set(new)
            free = waits.free()
        }
        return board
    }

    /** Which arrows of [board] wait for which. The ids of the arrows are their index. */
    private class Waits(private val board: Board) {
        private val arrows = ArrayList<Arrow>()
        /** Everything in the path of each arrow, not only the nearest one. */
        private val paths = ArrayList<BitSet>()
        /** Everything that has to leave before each arrow, directly or not. */
        private val needs = ArrayList<BitSet>()
        /** Per cell: the arrows that have it in their path. */
        private val watchers = Array(board.cols * board.rows) { BitSet() }
        val size get() = arrows.size

        fun free(): List<Arrow> = board.arrows().filter { paths[it.id].isEmpty }

        /** The same as [Board.rounds], but much faster. Indexed by arrow id. */
        fun rounds(): IntArray {
            val rounds = IntArray(size) { -1 }
            fun round(i: Int): Int {
                if (rounds[i] < 0) {
                    var last = -1
                    eachBit(paths[i]) { last = maxOf(last, round(it)) }
                    rounds[i] = last + 1
                }
                return rounds[i]
            }
            for (i in 0 until size) round(i)
            return rounds
        }

        /** Adds an arrow that is on the board, or replaces a free one with the same id by one on the same cells. */
        fun set(a: Arrow) {
            val waiting = waitingFor(a)
            if (a.id == size) {
                arrows += a
                paths += BitSet()
                needs += BitSet()
                eachBit(waiting) { paths[it].set(a.id) }
            } else {
                arrows[a.id] = a
                watchers.forEach { it.clear(a.id) }
            }
            val path = path(a)
            paths[a.id] = path
            eachInPath(a) { x, y -> watchers[y * board.cols + x].set(a.id) }
            val need = needs[a.id]
            eachBit(path) { need.set(it); need.or(needs[it]) }
            for (i in arrows.indices) if (i != a.id && (waiting[i] || needs[i].intersects(waiting))) {
                needs[i].set(a.id)
                needs[i].or(need)
            }
        }

        private inline fun eachBit(bits: BitSet, action: (Int) -> Unit) {
            var i = bits.nextSetBit(0)
            while (i >= 0) {
                action(i)
                i = bits.nextSetBit(i + 1)
            }
        }

        private inline fun eachInPath(a: Arrow, action: (Int, Int) -> Unit) {
            var x = a.x + a.dir.dx
            var y = a.y + a.dir.dy
            while (board.inside(x, y)) {
                action(x, y)
                x += a.dir.dx
                y += a.dir.dy
            }
        }

        private fun path(a: Arrow) = BitSet().also { path ->
            eachInPath(a) { x, y -> board[x, y]?.let { if (it.id != a.id) path.set(it.id) } }
        }

        /** The arrows that have [a] in their path. */
        private fun waitingFor(a: Arrow) = BitSet().also { all -> for (c in a.cells) all.or(watchers[c.y * board.cols + c.x]) }

        /** The option that has to wait the longest without making a loop, or null. The options cover the same cells or none yet. */
        fun best(options: List<Arrow>, rounds: IntArray, rnd: Random): Arrow? {
            var best: Arrow? = null
            var bestScore = Double.NEGATIVE_INFINITY
            for (o in options) {
                if (hits(o, o)) continue
                val path = path(o)
                if (path.isEmpty) continue
                val waiting = waitingFor(o)
                var loop = path.intersects(waiting)
                var round = 0
                eachBit(path) {
                    loop = loop || needs[it].intersects(waiting)
                    round = maxOf(round, rounds[it])
                }
                if (loop) continue
                val score = round + rnd.nextDouble() * 3.0
                if (score > bestScore) {
                    bestScore = score
                    best = o
                }
            }
            return best
        }
    }

    /** The other ways an arrow can point while covering the same cells. */
    private fun turns(a: Arrow): List<Arrow> {
        if (a.length == 1) return Dir.entries.filter { it != a.dir }.map { Arrow(a.id, a.x, a.y, it) }
        val tail = a.cells.last()
        return listOf(Arrow(a.id, tail.x, tail.y, a.steps.last(), a.steps.reversed().map { it.opposite }))
    }

    /** How good a trap [a] is. */
    private fun score(
        a: Arrow, free: List<Arrow>, late: DoubleArray, cols: Int, rows: Int
    ): Double {
        var blocks = 0
        var distance = 0
        for (f in free) if (hits(f, a)) {
            blocks++
            distance += abs(f.x - a.x) + abs(f.y - a.y)
        }
        val path = when (a.dir) {
            Dir.UP -> a.y
            Dir.DOWN -> rows - 1 - a.y
            Dir.LEFT -> a.x
            Dir.RIGHT -> cols - 1 - a.x
        }
        return blocks * 4.0 +
            // The arrow freed next should be somewhere else, not next to this one.
            (if (blocks > 0) distance.toDouble() / blocks / (cols + rows) * 6.0 else 0.0) +
            late[a.y * cols + a.x] * 5.0 +
            // A long path crosses the board and can be blocked in many places. At the edge pointing out it never can.
            (if (path == 0) -8.0 else path * 0.25)
    }

    /** True if [a] covers a cell in front of [f]'s head. */
    private fun hits(f: Arrow, a: Arrow): Boolean {
        for (i in 0 until a.length) if (inPath(f, a.cells[i].x, a.cells[i].y)) return true
        return false
    }

    /** True if the cell at ([x], [y]) is in front of [f]'s head. */
    private fun inPath(f: Arrow, x: Int, y: Int): Boolean =
        if (f.dir.dx == 0) x == f.x && (y - f.y) * f.dir.dy > 0 else y == f.y && (x - f.x) * f.dir.dx > 0

    /** An index of [weights] plus one, picked by weight. */
    private fun pick(weights: List<Int>, rnd: Random): Int {
        var left = rnd.nextInt(weights.sum())
        return 1 + weights.indexOfFirst { left -= it; left < 0 }
    }

    /**
     * Lays a body of [length] cells with exactly [bends] corners behind a head at ([x], [y]), and returns the
     * steps from the head to the tail. Returns null if a random try doesn't fit.
     */
    private fun body(board: Board, x: Int, y: Int, dir: Dir, length: Int, bends: Int, rnd: Random): List<Dir>? {
        if (length == 1) return emptyList()
        val steps = ArrayList<Dir>(length - 1)
        val used = ArrayList<Cell>(length)
        used += Cell(x, y)
        var step = dir.opposite
        var turnsLeft = bends
        for (i in 1 until length) {
            // The cell behind the head is always straight, and every step left may be needed for a corner.
            val stepsLeft = length - i
            if (i > 1 && turnsLeft > 0 && rnd.nextInt(stepsLeft) < turnsLeft) {
                val left = rnd.nextBoolean()
                step = Dir.entries.filter { (it.dx == 0) != (step.dx == 0) }[if (left) 0 else 1]
                turnsLeft--
            }
            val c = Cell(used.last().x + step.dx, used.last().y + step.dy)
            if (!board.inside(c.x, c.y) || board[c.x, c.y] != null || c in used) return null
            // It must not stand in its own way.
            if (if (dir.dx == 0) c.x == x && (c.y - y) * dir.dy > 0 else c.y == y && (c.x - x) * dir.dx > 0) return null
            used += c
            steps += step
        }
        return steps
    }
}
