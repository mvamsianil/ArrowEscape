package com.arrowescape.game

import kotlin.math.min

/** Where the board is on screen: fitted to the play area, or zoomed in and moved around by the player. */
class BoardCamera {
    /** 1 when the whole board is visible. */
    var zoom = 1f
        private set
    /** Side of a board cell in pixels. */
    var cell = 0f
        private set
    var left = 0f
        private set
    var top = 0f
        private set

    private var areaLeft = 0f
    private var areaTop = 0f
    private var areaRight = 0f
    private var areaBottom = 0f
    private var margin = 0f
    private var cols = 1
    private var rows = 1
    /** The spot of the board in the middle of the play area, as a share of the board's size. */
    private var centerX = 0.5f
    private var centerY = 0.5f

    /** Fits a board into the given area. Keeps the zoom and the spot the player is looking at. */
    fun layout(left: Float, top: Float, right: Float, bottom: Float, margin: Float, cols: Int, rows: Int) {
        areaLeft = left
        areaTop = top
        areaRight = right
        areaBottom = bottom
        this.margin = margin
        this.cols = cols
        this.rows = rows
        place()
    }

    /** Shows the whole board again. */
    fun reset() {
        zoom = 1f
        centerX = 0.5f
        centerY = 0.5f
        place()
    }

    /** Zooms by [factor], keeping the spot of the board at ([x], [y]) where it is. */
    fun zoomBy(factor: Float, x: Float, y: Float) {
        val old = zoom
        zoom = (zoom * factor).coerceIn(1f, MAX_ZOOM)
        val f = zoom / old
        moveTo(x - (x - left) * f, y - (y - top) * f)
    }

    fun pan(dx: Float, dy: Float) = moveTo(left + dx, top + dy)

    /** Brings a cell as close to the middle as the edges of the board allow. */
    fun centerOn(col: Int, row: Int) {
        centerX = (col + 0.5f) / cols
        centerY = (row + 0.5f) / rows
        place()
    }

    private fun moveTo(newLeft: Float, newTop: Float) {
        val size = fit() * zoom
        centerX = ((areaLeft + areaRight) / 2f - newLeft) / (size * cols)
        centerY = ((areaTop + areaBottom) / 2f - newTop) / (size * rows)
        place()
    }

    private fun fit() = min(
        (areaRight - areaLeft - 2 * margin) / cols,
        (areaBottom - areaTop - 2 * margin) / rows
    ).coerceAtLeast(1f)

    private fun place() {
        cell = fit() * zoom
        left = start(areaLeft, areaRight, cell * cols, centerX)
        top = start(areaTop, areaBottom, cell * rows, centerY)
        centerX = ((areaLeft + areaRight) / 2f - left) / (cell * cols)
        centerY = ((areaTop + areaBottom) / 2f - top) / (cell * rows)
    }

    /** Centred while it fits, otherwise never dragged further than its own edge. */
    private fun start(from: Float, to: Float, size: Float, center: Float): Float {
        val middle = (from + to) / 2f
        if (size + 2 * margin <= to - from + 0.5f) return middle - size / 2f
        return (middle - center * size).coerceIn(to - margin - size, from + margin)
    }

    companion object {
        const val MAX_ZOOM = 3f
    }
}
