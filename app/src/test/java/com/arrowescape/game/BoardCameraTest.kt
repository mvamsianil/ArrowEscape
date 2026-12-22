package com.arrowescape.game

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BoardCameraTest {

    private fun camera() = BoardCamera().apply { layout(0f, 100f, 1000f, 1900f, 20f, 15, 15) }

    @Test
    fun wholeBoardIsCentredAtFirst() {
        val c = camera()
        assertEquals(64f, c.cell, 0.01f)
        assertEquals(20f, c.left, 0.01f)
        assertEquals(520f, c.top, 0.01f)
        c.pan(300f, -300f) // nothing to pan to
        assertEquals(20f, c.left, 0.01f)
        assertEquals(520f, c.top, 0.01f)
    }

    @Test
    fun zoomKeepsTheSpotUnderTheFingers() {
        val c = camera()
        c.zoomBy(2.5f, 500f, 1000f)
        val col = (400f - c.left) / c.cell
        val row = (900f - c.top) / c.cell
        c.zoomBy(1.1f, 400f, 900f)
        assertEquals(col, (400f - c.left) / c.cell, 0.01f)
        assertEquals(row, (900f - c.top) / c.cell, 0.01f)
    }

    @Test
    fun zoomAndPanStayInBounds() {
        val c = camera()
        c.zoomBy(100f, 500f, 1000f)
        assertEquals(BoardCamera.MAX_ZOOM, c.zoom, 0.001f)
        c.pan(1e6f, 1e6f)
        assertEquals(20f, c.left, 0.01f)
        assertEquals(120f, c.top, 0.01f)
        c.pan(-1e6f, -1e6f)
        assertEquals(980f, c.left + c.cell * 15, 0.1f)
        assertEquals(1880f, c.top + c.cell * 15, 0.1f)
        c.zoomBy(0.001f, 0f, 0f)
        assertEquals(1f, c.zoom, 0.001f)
        assertEquals(20f, c.left, 0.01f)
    }

    @Test
    fun everyCellCanBeBroughtIntoView() {
        val c = camera()
        c.zoomBy(3f, 500f, 1000f)
        for (col in 0 until 15) for (row in 0 until 15) {
            c.centerOn(col, row)
            val x = c.left + c.cell * col
            val y = c.top + c.cell * row
            assertTrue(x >= 0f && x + c.cell <= 1000f && y >= 100f && y + c.cell <= 1900f)
        }
    }
}
