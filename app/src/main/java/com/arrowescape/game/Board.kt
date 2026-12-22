package com.arrowescape.game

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

/** How hard a board is to solve. */
data class Difficulty(
    /** Rounds needed if every free arrow is removed each round = longest chain of dependencies. */
    val rounds: Int,
    /** Arrows that can be tapped safely at the start. Fewer means more traps. */
    val freeAtStart: Int,
    val arrows: Int
) {
    val label: String
        get() = when {
            rounds <= 3 -> "Easy"
            rounds <= 7 -> "Medium"
            rounds <= 14 -> "Hard"
            else -> "Expert"
        }
}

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

    private const val CANDIDATES = 16

    /** Rounds of moves the level should need: 3 at the start, rising by 1 every 2 levels. */
    fun targetRounds(level: Int): Int = 3 + (level - 1) / 2

    /**
     * Builds the level in reverse removal order: each new arrow only gets a direction whose
     * path is clear of the arrows already placed. Anything that later ends up in its path was
     * placed after it, so "is blocked by" always points to a newer arrow. That means there are
     * no cycles and the board is solvable from any state the player can reach.
     *
     * Several candidate boards are built and the one closest to [targetRounds] is kept. Ties
     * go to the board with the fewest arrows that are safe to tap at the start.
     */
    fun generate(level: Int): Board {
        val rnd = Random(level * 7919L + 104729L)
        val cols = (4 + (level - 1) / 4).coerceAtMost(9)
        val rows = (cols + (level - 1) / 5).coerceAtMost(12)
        val fill = (0.5 + level * 0.025).coerceAtMost(0.9)
        val chainBias = (0.1 + level * 0.035).coerceAtMost(0.85)
        val longPathBias = (0.45 + level * 0.02).coerceAtMost(0.85)
        val target = targetRounds(level)

        var best: Board? = null
        var bestScore = Double.MAX_VALUE
        repeat(CANDIDATES) {
            val b = build(cols, rows, fill, chainBias, longPathBias, rnd)
            val d = b.analyze() ?: return@repeat
            val trapScore = if (level > 2) d.freeAtStart.toDouble() / d.arrows else 0.0
            val score = kotlin.math.abs(d.rounds - target) * 10.0 + trapScore
            if (score < bestScore) {
                bestScore = score
                best = b
            }
        }
        return best ?: build(cols, rows, fill, 0.0, longPathBias, rnd)
    }

    private fun build(
        cols: Int, rows: Int, fill: Double, chainBias: Double, longPathBias: Double, rnd: Random
    ): Board {
        val board = Board(cols, rows)
        val cells = cols * rows
        val target = (cells * fill).toInt().coerceAtLeast(3)
        // cover[c] = longest chain of arrows that would have to wait for an arrow placed on cell c
        val cover = IntArray(cells)
        val dead = BooleanArray(cells)
        var id = 0

        while (board.count < target) {
            val open = (0 until cells).filter { !dead[it] && board[it % cols, it / cols] == null }
            if (open.isEmpty()) break
            val cell = if (rnd.nextDouble() < chainBias) {
                // Extend the longest chain: sit in the path of the arrow with the most waiters.
                val top = open.maxOf { cover[it] }
                open.filter { cover[it] == top }.random(rnd)
            } else {
                open.random(rnd)
            }
            val x = cell % cols
            val y = cell / cols
            val clear = Dir.entries.filter { board.blockerFrom(x, y, it) == null }
            if (clear.isEmpty()) {
                // Placing arrows only removes options, so this cell can never be used again.
                dead[cell] = true
                continue
            }
            val dir = if (rnd.nextDouble() < longPathBias) {
                // Longer paths leave more room for later arrows to block them, so there are more dependencies.
                val longest = clear.maxOf { pathLength(board, x, y, it) }
                clear.filter { pathLength(board, x, y, it) == longest }.random(rnd)
            } else {
                clear.random(rnd)
            }
            board.place(Arrow(id++, x, y, dir))

            // Everything waiting on this cell now waits on the new arrow too, so its chain is one longer.
            val height = cover[cell] + 1
            var cx = x + dir.dx
            var cy = y + dir.dy
            while (board.inside(cx, cy)) {
                val c = cy * cols + cx
                if (height > cover[c]) cover[c] = height
                cx += dir.dx
                cy += dir.dy
            }
        }
        return board
    }

    private fun pathLength(b: Board, x: Int, y: Int, d: Dir): Int = when (d) {
        Dir.UP -> y
        Dir.DOWN -> b.rows - 1 - y
        Dir.LEFT -> x
        Dir.RIGHT -> b.cols - 1 - x
    }
}
