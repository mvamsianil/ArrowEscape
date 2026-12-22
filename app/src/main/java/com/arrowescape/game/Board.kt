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

    fun freeArrows(): List<Arrow> = arrows().filter { blocker(it) == null }
}

object LevelGenerator {

    /**
     * Builds the level in reverse removal order: each new arrow only gets a direction whose
     * path is clear of the arrows already placed. Anything that later ends up in its path was
     * placed after it, so "is blocked by" always points to a newer arrow. That means there are
     * no cycles and the board is solvable from any state the player can reach.
     */
    fun generate(level: Int): Board {
        val rnd = Random(level * 7919L + 104729L)
        val cols = (4 + (level - 1) / 4).coerceAtMost(9)
        val rows = (cols + (level - 1) / 5).coerceAtMost(12)
        val fill = (0.5 + level * 0.025).coerceAtMost(0.9)
        val longPathBias = (0.45 + level * 0.02).coerceAtMost(0.85)

        val board = Board(cols, rows)
        val target = (cols * rows * fill).toInt().coerceAtLeast(3)
        val positions = (0 until cols * rows).shuffled(rnd)
        var id = 0

        for (p in positions) {
            if (board.count >= target) break
            val x = p % cols
            val y = p / cols
            val clear = Dir.entries.filter { board.blockerFrom(x, y, it) == null }
            if (clear.isEmpty()) continue
            val dir = if (rnd.nextDouble() < longPathBias) {
                // Longer paths leave more room for later arrows to block them, so there are more dependencies.
                val best = clear.maxOf { pathLength(board, x, y, it) }
                clear.filter { pathLength(board, x, y, it) == best }.random(rnd)
            } else {
                clear.random(rnd)
            }
            board.place(Arrow(id++, x, y, dir))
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
