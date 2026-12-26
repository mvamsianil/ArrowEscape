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
}

/**
 * A piece of one cell that flies off in direction [dir]: a block with an arrow on it, or a paper [plane]. A block
 * needs a clear path. A plane can jump over one piece in its path, but not over two.
 */
class Arrow(val id: Int, val x: Int, val y: Int, val dir: Dir, val plane: Boolean = false) {
    /** How many pieces in its path don't stop it. */
    val jumps get() = if (plane) 1 else 0
}

class Board(val cols: Int, val rows: Int) {
    private val cells = arrayOfNulls<Arrow>(cols * rows)
    /** Pieces left. */
    var count = 0
        private set

    fun inside(x: Int, y: Int) = x in 0 until cols && y in 0 until rows

    operator fun get(x: Int, y: Int): Arrow? = if (inside(x, y)) cells[y * cols + x] else null

    /** Puts [a] on the board. Its cell must be on the board and empty. */
    fun place(a: Arrow) {
        require(inside(a.x, a.y) && this[a.x, a.y] == null) { "No room for arrow ${a.id}" }
        cells[a.y * cols + a.x] = a
        count++
    }

    fun remove(a: Arrow) {
        if (this[a.x, a.y] !== a) return
        cells[a.y * cols + a.x] = null
        count--
    }

    /** The first [max] pieces in [a]'s path, nearest first. */
    fun ahead(a: Arrow, max: Int = Int.MAX_VALUE): List<Arrow> {
        val found = ArrayList<Arrow>()
        var x = a.x + a.dir.dx
        var y = a.y + a.dir.dy
        while (found.size < max && inside(x, y)) {
            cells[y * cols + x]?.let { found += it }
            x += a.dir.dx
            y += a.dir.dy
        }
        return found
    }

    /** The piece that stops [a], or null if it can fly off the board. For a plane that is the second one in its path. */
    fun blocker(a: Arrow): Arrow? = ahead(a, a.jumps + 1).getOrNull(a.jumps)

    /** True if nothing is between the cell at ([x], [y]) and the edge. */
    fun clearFrom(x: Int, y: Int, dir: Dir): Boolean {
        var cx = x + dir.dx
        var cy = y + dir.dy
        while (inside(cx, cy)) {
            if (cells[cy * cols + cx] != null) return false
            cx += dir.dx
            cy += dir.dy
        }
        return true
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
    /** The board is taller than wide, like a phone, so its cells can be as big as possible. */
    val cols: Int,
    val rows: Int,
    /** Wrong moves allowed, counting the one that ends the level. */
    val hearts: Int,
    val hints: Int
) {
    EASY("Easy", 60, 7, 7, 3, 3),
    MEDIUM("Medium", 100, 8, 9, 3, 3),
    HARD("Hard", 120, 10, 11, 3, 3),
    SUPER_HARD("Super Hard", 110, 12, 14, 3, 3),
    EXTREME("Extreme", 80, 14, 17, 1, 1),
    SUPER_EXTREME("Super Extreme", 30, 15, 19, 1, 1);

    companion object {
        /** [level] can also be a [Daily] puzzle or a board of the [Modes]. */
        fun of(level: Int): Tier = when {
            level < 0 -> Daily.tier(Daily.day(level))
            Modes.isMode(level) -> Modes.tier(level)
            else -> LevelPlan.tier(level)
        }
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

/** Solves the board by removing all free arrows each round. Returns null if it gets stuck. */
fun Board.analyze(): Difficulty? {
    val solver = Solver(this)
    return if (solver.solve()) Difficulty(solver.rounds, solver.freeAtStart, count) else null
}

/**
 * The round in which each arrow can leave if every free arrow is removed each round, by arrow id. Null if the
 * board gets stuck.
 */
fun Board.rounds(): Map<Int, Int>? {
    val solver = Solver(this)
    return if (solver.solve()) arrows().associate { it.id to solver.round[it.y * cols + it.x] } else null
}

/**
 * Finds out how a board is cleared if every free arrow is removed each round. Removing an arrow never puts a new
 * one in a path, so if this order works, every order does. The generator solves a board hundreds of times, so this
 * only uses arrays that are kept between runs.
 */
private class Solver(board: Board) {
    private val cols = board.cols
    private val rows = board.rows
    /** Per cell: the direction of its arrow, or -1 if it's empty. */
    private val dirs = IntArray(cols * rows) { -1 }
    /** Per cell: how many arrows in its path don't stop the one there. */
    private val jumps = IntArray(cols * rows)
    /** Per cell: how many arrows are still in the path of the one there. */
    private val left = IntArray(cols * rows)
    private val queue = IntArray(cols * rows)
    private val dx = IntArray(4) { Dir.entries[it].dx }
    private val dy = IntArray(4) { Dir.entries[it].dy }

    /** Per cell: the round in which its arrow leaves, or -1. */
    val round = IntArray(cols * rows)
    var rounds = 0
        private set
    var freeAtStart = 0
        private set

    init {
        board.arrows().forEach(::set)
    }

    /** Puts [a] on its cell, in place of what was there. */
    fun set(a: Arrow) {
        val cell = a.y * cols + a.x
        dirs[cell] = a.dir.ordinal
        jumps[cell] = a.jumps
    }

    /** Returns false if the board gets stuck. */
    fun solve(): Boolean {
        round.fill(-1)
        var count = 0
        var end = 0
        for (cell in dirs.indices) {
            val d = dirs[cell]
            if (d < 0) continue
            count++
            var n = 0
            var x = cell % cols + dx[d]
            var y = cell / cols + dy[d]
            while (x in 0 until cols && y in 0 until rows) {
                if (dirs[y * cols + x] >= 0) n++
                x += dx[d]
                y += dy[d]
            }
            left[cell] = n
            if (n <= jumps[cell]) {
                round[cell] = 0
                queue[end++] = cell
            }
        }
        freeAtStart = end
        var start = 0
        while (start < end) {
            val gone = queue[start++]
            // Every arrow that points at this cell has one less in its path.
            for (d in 0..3) {
                var x = gone % cols - dx[d]
                var y = gone / cols - dy[d]
                while (x in 0 until cols && y in 0 until rows) {
                    val cell = y * cols + x
                    if (dirs[cell] == d && round[cell] < 0 && --left[cell] == jumps[cell]) {
                        round[cell] = round[gone] + 1
                        queue[end++] = cell
                    }
                    x -= dx[d]
                    y -= dy[d]
                }
            }
        }
        rounds = if (end == 0) 0 else round[queue[end - 1]] + 1
        return end == count
    }
}

/**
 * How strongly a board is cleared from the outside in: the correlation between how far an arrow is from
 * the edge and the round in which it can leave. Near 1, peeling the board like an onion always works. Near 0,
 * the distance to the edge says nothing.
 */
fun Board.ringness(): Double {
    val rounds = checkNotNull(rounds()) { "This board can't be solved" }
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
    /** What was in the way of each arrow when it was last tried. */
    val seen = HashMap<Int, List<Arrow>>()
    var mistakes = 0
    while (left.isNotEmpty()) {
        val a = left.firstOrNull { a -> seen[a.id].let { it == null || it.any { b -> copy[b.x, b.y] !== b } } } ?: return 0.0
        val ahead = copy.ahead(a, a.jumps + 1)
        if (ahead.size <= a.jumps) {
            copy.remove(a)
            left.remove(a)
        } else {
            seen[a.id] = ahead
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
        /** Share of the arrows that are paper planes. */
        val planes: Double
    )

    /** The first level with paper planes. The ones before teach the basic rule. */
    const val PLANES_FROM = 3

    private fun spec(level: Int): Spec {
        val tier = Tier.of(level)
        val p = if (Modes.isMode(level)) Modes.PROGRESS else LevelPlan.progress(level)
        fun ramp(from: Double, to: Double) = from + (to - from) * p
        fun spec(fill: Double, trap: Double, candidates: Int, safe: Int, planes: Double) =
            Spec(tier.cols, tier.rows, fill, trap, candidates, safe, if (level < PLANES_FROM) 0.0 else planes)
        return when (tier) {
            Tier.EASY -> spec(ramp(0.45, 0.75), ramp(0.0, 0.35), 1, 0, 0.12)
            Tier.MEDIUM -> spec(ramp(0.68, 0.76), ramp(0.40, 0.60), 3, ramp(10.0, 8.0).toInt(), 0.14)
            Tier.HARD -> spec(ramp(0.70, 0.76), ramp(0.65, 0.80), 3, ramp(9.0, 7.0).toInt(), 0.15)
            Tier.SUPER_HARD -> spec(ramp(0.70, 0.76), ramp(0.85, 0.93), 3, ramp(7.0, 5.0).toInt(), 0.16)
            Tier.EXTREME -> spec(ramp(0.72, 0.78), ramp(0.98, 1.0), 5, ramp(5.0, 3.0).toInt(), 0.17)
            Tier.SUPER_EXTREME -> spec(0.80, 1.0, 5, 3, 0.18)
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
     * Builds the level in three steps. [build] places arrows in reverse removal order: each new one only gets a
     * place where the path in front of it is clear, so it can only be blocked by newer ones. [finish]
     * then adds and turns arrows anywhere, but only if nothing in their path has to wait for them. Either way
     * "has to wait for" never forms a loop, so the board is solvable from any state the player can reach.
     * [addPlanes] then turns some blocks into paper planes, and solves the board after each one.
     *
     * Several candidate boards are built. The one kept has few safe moves, at the start and per round after
     * that, and can't simply be cleared from the outside in.
     *
     * A negative [level] is a [Daily] puzzle, which is the same board as one of the first [LevelPlan.CORE] levels. The boards of
     * the [Modes] have numbers above [TOTAL_LEVELS].
     *
     * Only use arithmetic that gives the same result on every device here, so no sin, cos or pow.
     */
    fun generate(level: Int): Board {
        if (level < 0) return generate(Daily.puzzle(Daily.day(level)))
        if (Modes.isPicture(level)) return Pictures.board(Modes.picture(level))
        require(level in 1..TOTAL_LEVELS || Modes.isMode(level)) { "No level $level" }
        val rnd = Random(level * 7919L + 104729L)
        val spec = spec(level)
        val layout = layout(level)
        val board = if (spec.candidates == 1) build(spec, layout, rnd) else (1..spec.candidates).map { build(spec, layout, rnd) }.minBy { b ->
            val d = b.analyze()!!
            (2.0 * d.freeAtStart + d.arrows.toDouble() / d.rounds) / d.arrows + RING_COST * b.ringness().coerceAtLeast(0.0)
        }
        addPlanes(board, spec, rnd)
        return board
    }

    private const val RING_COST = 0.3
    /** Share of the cells that [build] fills before [finish] does the rest. */
    private const val BASE_FILL = 0.55
    /** How many places are compared for an arrow that should block others. */
    private const val TRIES = 80
    /** How many places are compared for a paper plane. */
    private const val PLANE_TRIES = 12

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
        // Every cell and direction an arrow could have, as cell * 4 + direction.
        val spots = IntArray(cols * rows * 4) { it }

        while (placed.size < goal) {
            val smart = rnd.nextDouble() < spec.trap
            var best: Arrow? = null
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
                if (board[x, y] != null || !board.clearFrom(x, y, dir)) continue
                val arrow = Arrow(placed.size, x, y, dir)
                val score = if (smart) score(arrow, free, late, cols, rows) + rnd.nextDouble() * 0.5 else 0.0
                if (score > bestScore) {
                    bestScore = score
                    best = arrow
                }
                if (++tries == if (smart) TRIES else 1) break
            }
            val arrow = best ?: break // no cell has a clear path left

            free.removeAll { inPath(it, arrow.x, arrow.y) }
            board.place(arrow)
            placed += arrow
            free += arrow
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
        val goal = (cols * rows * spec.fill).toInt()

        val holes = (0 until cols * rows).shuffled(rnd).toMutableList()
        while (board.count < goal && holes.isNotEmpty()) {
            // While too many arrows are free, start with the cells in front of them, so that they have to wait.
            val gates = waits.free().takeIf { it.size > spec.safe }.orEmpty()
            val cell = holes.firstOrNull { i -> board[i % cols, i / cols] == null && gates.any { inPath(it, i % cols, i / cols) } } ?: holes.first()
            holes.remove(cell)
            val x = cell % cols
            val y = cell / cols
            if (board[x, y] != null) continue
            val rounds = waits.rounds()
            val arrow = waits.best(Dir.entries.map { Arrow(waits.size, x, y, it) }, rounds, rnd) ?: continue
            board.place(arrow)
            waits.set(arrow)
        }

        var free = waits.free()
        while (free.size > spec.safe) {
            val rounds = waits.rounds()
            val (old, new) = free.shuffled(rnd).firstNotNullOfOrNull { a -> waits.best(Dir.entries.filter { it != a.dir }.map { Arrow(a.id, a.x, a.y, it) }, rounds, rnd)?.let { a to it } } ?: break
            board.remove(old)
            board.place(new)
            waits.set(new)
            free = waits.free()
        }
        return board
    }

    /**
     * Turns some blocks into paper planes, pointing where there is something to jump over. Two pieces that point
     * at each other are fine now, as long as one of them is a plane. The places that keep the board hardest win.
     */
    private fun addPlanes(board: Board, spec: Spec, rnd: Random) {
        val goal = (board.count * spec.planes).toInt()
        val solver = Solver(board)
        /** More free arrows than this make the board too easy. Without a target it doesn't matter. */
        val mostFree = if (spec.safe == 0) Int.MAX_VALUE else spec.safe + goal / 8
        repeat(goal) {
            var best: Pair<Arrow, Arrow>? = null
            var bestScore = Double.NEGATIVE_INFINITY
            val blocks = board.arrows().filter { !it.plane }
            repeat(PLANE_TRIES) {
                val old = blocks.random(rnd)
                val new = Arrow(old.id, old.x, old.y, Dir.entries.random(rnd), plane = true)
                val first = board.ahead(new, 1).firstOrNull() ?: return@repeat
                solver.set(new)
                val solvable = solver.solve()
                solver.set(old)
                if (!solvable) return@repeat
                val facing = first.dir.dx == -new.dir.dx && first.dir.dy == -new.dir.dy
                val score = solver.rounds * 0.5 - 3.0 * (solver.freeAtStart - mostFree).coerceAtLeast(0) + (if (facing) 3.0 else 0.0) + rnd.nextDouble() * 2.0
                if (score > bestScore) {
                    bestScore = score
                    best = old to new
                }
            }
            val (old, new) = best ?: return@repeat
            board.remove(old)
            board.place(new)
            solver.set(new)
        }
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

        /** Adds an arrow that is on the board, or replaces a free one with the same id by one on the same cell. */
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
        private fun waitingFor(a: Arrow) = watchers[a.y * board.cols + a.x].clone() as BitSet

        /** The option that has to wait the longest without making a loop, or null. The options are all on the same cell. */
        fun best(options: List<Arrow>, rounds: IntArray, rnd: Random): Arrow? {
            var best: Arrow? = null
            var bestScore = Double.NEGATIVE_INFINITY
            for (o in options) {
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

    /** How good a trap [a] is. */
    private fun score(
        a: Arrow, free: List<Arrow>, late: DoubleArray, cols: Int, rows: Int
    ): Double {
        var blocks = 0
        var distance = 0
        for (f in free) if (inPath(f, a.x, a.y)) {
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

    /** True if the cell at ([x], [y]) is in front of [f]. */
    private fun inPath(f: Arrow, x: Int, y: Int): Boolean =
        if (f.dir.dx == 0) x == f.x && (y - f.y) * f.dir.dy > 0 else y == f.y && (x - f.x) * f.dir.dx > 0
}
