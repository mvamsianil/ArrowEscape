package com.arrowescape.game

/** Colours of the whole game. Colours that end in "Text" are for text on [bg] or [panel]. */
enum class Theme(
    val label: String,
    val bg: Int, val panel: Int, val dot: Int,
    val text: Int, val muted: Int,
    val danger: Int, val gold: Int, val goldText: Int, val accent: Int, val accentText: Int,
    /** Tiles pointing right, left, up and down. */
    val right: Int, val left: Int, val up: Int, val down: Int,
    /** One per [Tier], in order. */
    val tiers: List<Int>
) {
    NIGHT(
        "Night", rgb(0x141A2E), rgb(0x1E2747), rgb(0x2C3760), rgb(0xF4F1E8), rgb(0x8A93B8),
        rgb(0xFF4D5E), rgb(0xFFD166), rgb(0xFFD166), rgb(0x4ECDC4), rgb(0x4ECDC4),
        rgb(0xFF6B6B), rgb(0x4ECDC4), rgb(0xFFD166), rgb(0x9B8CFF),
        listOf(rgb(0x4ECDC4), rgb(0xFFD166), rgb(0xFF9F43), rgb(0xFF4D5E), rgb(0xE056FD))
    ),
    LIGHT(
        "Light", rgb(0xF3F1EA), rgb(0xFFFFFF), rgb(0xCDD3E3), rgb(0x1B2238), rgb(0x59628A),
        rgb(0xCF2438), rgb(0xF5BD2E), rgb(0x8A5B00), rgb(0x3DBFB5), rgb(0x0A756D),
        rgb(0xFF7B7B), rgb(0x4ECDC4), rgb(0xFFC94A), rgb(0xA598FF),
        listOf(rgb(0x0A756D), rgb(0x8A5B00), rgb(0xB84A00), rgb(0xCF2438), rgb(0x9A1FB8))
    ),
    OCEAN(
        "Ocean", rgb(0x06283D), rgb(0x0D3B54), rgb(0x1F5B7A), rgb(0xEAF6FA), rgb(0x9BC2D2),
        rgb(0xFF7D7D), rgb(0xFFE066), rgb(0xFFE066), rgb(0x5EDFFF), rgb(0x5EDFFF),
        rgb(0xFF9A6B), rgb(0x4CC9F0), rgb(0xFFE066), rgb(0x7BE495),
        listOf(rgb(0x7BE495), rgb(0xFFE066), rgb(0xFFAA5C), rgb(0xFF7D7D), rgb(0xE58CFF))
    ),
    /** Tile colours from the Okabe-Ito palette, which stay distinct with any common colour blindness. */
    COLOR_BLIND(
        "Colour-blind", rgb(0x101318), rgb(0x20252E), rgb(0x3A4250), rgb(0xFFFFFF), rgb(0xA9B2C3),
        rgb(0xFF7A45), rgb(0xF0E442), rgb(0xF0E442), rgb(0x56B4E9), rgb(0x56B4E9),
        rgb(0xE69F00), rgb(0x56B4E9), rgb(0xF0E442), rgb(0xCC79A7),
        listOf(rgb(0x56B4E9), rgb(0xF0E442), rgb(0xE69F00), rgb(0xFF7A45), rgb(0xE79AC4))
    );

    fun tile(dir: Dir): Int = when (dir) {
        Dir.RIGHT -> right
        Dir.LEFT -> left
        Dir.UP -> up
        Dir.DOWN -> down
    }

    fun next(): Theme = entries[(ordinal + 1) % entries.size]

    companion object {
        /** Arrows on tiles and labels on coloured buttons, in every theme. */
        const val GLYPH = 0xFF1B2238.toInt()

        fun named(name: String?): Theme = entries.firstOrNull { it.name == name } ?: NIGHT
    }
}

private fun rgb(color: Int): Int = color or (0xFF shl 24)
