package com.skedarrow.game

/** Colours of the whole game. Colours that end in "Text" are for text on [bg] or [panel]. */
enum class Theme(
    val label: String,
    val bg: Int, val panel: Int, val dot: Int,
    val text: Int, val muted: Int,
    val danger: Int, val gold: Int, val goldText: Int, val accent: Int, val accentText: Int,
    /** Paper planes pointing right, left, up and down, drawn on [panel]. */
    val right: Int, val left: Int, val up: Int, val down: Int,
    /** One per [Tier], in order. */
    val tiers: List<Int>,
    /** Blocks pointing right, left, up and down, if they need lighter colours than the planes for the arrow on them. */
    private val blocks: List<Int> = listOf(right, left, up, down)
) {
    NIGHT(
        "Night", rgb(0x141A2E), rgb(0x1E2747), rgb(0x2C3760), rgb(0xF4F1E8), rgb(0x8A93B8),
        rgb(0xFF4D5E), rgb(0xFFD166), rgb(0xFFD166), rgb(0x4ECDC4), rgb(0x4ECDC4),
        rgb(0xFF6B6B), rgb(0x4ECDC4), rgb(0xFFD166), rgb(0x9B8CFF),
        listOf(rgb(0x4ECDC4), rgb(0xFFD166), rgb(0xFF9F43), rgb(0xFF4D5E), rgb(0xE056FD), rgb(0x7FA8FF))
    ),
    LIGHT(
        "Light", rgb(0xF3F1EA), rgb(0xFFFFFF), rgb(0xCDD3E3), rgb(0x1B2238), rgb(0x59628A),
        rgb(0xCF2438), rgb(0xF5BD2E), rgb(0x8A5B00), rgb(0x3DBFB5), rgb(0x0A756D),
        rgb(0xE0443C), rgb(0x0B857C), rgb(0xB87200), rgb(0x6A54E0),
        listOf(rgb(0x0A756D), rgb(0x8A5B00), rgb(0xB84A00), rgb(0xCF2438), rgb(0x9A1FB8), rgb(0x2F55C4)),
        listOf(rgb(0xFF7B7B), rgb(0x4ECDC4), rgb(0xFFC94A), rgb(0xA598FF))
    ),
    OCEAN(
        "Ocean", rgb(0x06283D), rgb(0x0D3B54), rgb(0x1F5B7A), rgb(0xEAF6FA), rgb(0x9BC2D2),
        rgb(0xFF7D7D), rgb(0xFFE066), rgb(0xFFE066), rgb(0x5EDFFF), rgb(0x5EDFFF),
        rgb(0xFF9A6B), rgb(0x4CC9F0), rgb(0xFFE066), rgb(0x7BE495),
        listOf(rgb(0x7BE495), rgb(0xFFE066), rgb(0xFFAA5C), rgb(0xFF7D7D), rgb(0xE58CFF), rgb(0xB4C0FF))
    ),
    FOREST(
        "Forest", rgb(0x10231A), rgb(0x1A3527), rgb(0x2F5540), rgb(0xF1F6EC), rgb(0x9DBBA8),
        rgb(0xFF7A6B), rgb(0xFFD25E), rgb(0xFFD25E), rgb(0x7FD88F), rgb(0x7FD88F),
        rgb(0xFF8F6B), rgb(0x6FD6E8), rgb(0xFFD25E), rgb(0xC5A3FF),
        listOf(rgb(0x7FD88F), rgb(0xFFD25E), rgb(0xFFA65C), rgb(0xFF7A6B), rgb(0xE79BFF), rgb(0x9DBBFF))
    ),
    SUNSET(
        "Sunset", rgb(0x2A1430), rgb(0x3D1F45), rgb(0x63386C), rgb(0xFFF1E6), rgb(0xCFA6CC),
        rgb(0xFF6F7D), rgb(0xFFC65C), rgb(0xFFC65C), rgb(0xFF9E6D), rgb(0xFF9E6D),
        rgb(0xFF7F6B), rgb(0x5FD3D8), rgb(0xFFC65C), rgb(0xC9A2FF),
        listOf(rgb(0x6FDCC0), rgb(0xFFC65C), rgb(0xFF9E6D), rgb(0xFF6F7D), rgb(0xF08BFF), rgb(0x9FB8FF))
    ),
    CANDY(
        "Candy", rgb(0xFFF0F6), rgb(0xFFFFFF), rgb(0xF3C6DA), rgb(0x3A1230), rgb(0x85486F),
        rgb(0xCC1F4A), rgb(0xFFC247), rgb(0x8A5600), rgb(0xFF8FBF), rgb(0xB0246E),
        rgb(0xE0356B), rgb(0x0B82A8), rgb(0xB06F00), rgb(0x8A4FE0),
        listOf(rgb(0x0A756D), rgb(0x8A5600), rgb(0xB84A00), rgb(0xCC1F4A), rgb(0x9A1FB8), rgb(0x2F55C4)),
        listOf(rgb(0xFF86AC), rgb(0x5CCBEB), rgb(0xFFC247), rgb(0xBC9CFF))
    ),
    MIDNIGHT(
        "Midnight", rgb(0x000000), rgb(0x14161C), rgb(0x33384A), rgb(0xFFFFFF), rgb(0xA0A6B8),
        rgb(0xFF5570), rgb(0xFFD84D), rgb(0xFFD84D), rgb(0x39E6B0), rgb(0x39E6B0),
        rgb(0xFF6680), rgb(0x35D6FF), rgb(0xFFD84D), rgb(0x8CFF6B),
        listOf(rgb(0x39E6B0), rgb(0xFFD84D), rgb(0xFF9D47), rgb(0xFF5570), rgb(0xEE70FF), rgb(0x86A8FF))
    ),
    /** Arrow colours from the Okabe-Ito palette, which stay distinct with any common colour blindness. */
    COLOR_BLIND(
        "Colour-blind", rgb(0x101318), rgb(0x20252E), rgb(0x3A4250), rgb(0xFFFFFF), rgb(0xA9B2C3),
        rgb(0xFF7A45), rgb(0xF0E442), rgb(0xF0E442), rgb(0x56B4E9), rgb(0x56B4E9),
        rgb(0xE69F00), rgb(0x56B4E9), rgb(0xF0E442), rgb(0xCC79A7),
        listOf(rgb(0x56B4E9), rgb(0xF0E442), rgb(0xE69F00), rgb(0xFF7A45), rgb(0xE79AC4), rgb(0xFFFFFF))
    );

    fun arrow(dir: Dir): Int = when (dir) {
        Dir.RIGHT -> right
        Dir.LEFT -> left
        Dir.UP -> up
        Dir.DOWN -> down
    }

    fun block(dir: Dir): Int = when (dir) {
        Dir.RIGHT -> blocks[0]
        Dir.LEFT -> blocks[1]
        Dir.UP -> blocks[2]
        Dir.DOWN -> blocks[3]
    }

    fun next(): Theme = entries[(ordinal + 1) % entries.size]

    companion object {
        /** Arrows on blocks and labels on coloured buttons, in every theme. */
        const val GLYPH = 0xFF1B2238.toInt()

        fun named(name: String?): Theme = entries.firstOrNull { it.name == name } ?: NIGHT
    }
}

private fun rgb(color: Int): Int = color or (0xFF shl 24)
