package com.skedarrow.game

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.pow

class ThemeTest {

    private fun luminance(c: Int): Double {
        fun channel(shift: Int): Double {
            val v = (c shr shift and 0xFF) / 255.0
            return if (v <= 0.03928) v / 12.92 else ((v + 0.055) / 1.055).pow(2.4)
        }
        return 0.2126 * channel(16) + 0.7152 * channel(8) + 0.0722 * channel(0)
    }

    /** WCAG contrast ratio. */
    private fun contrast(a: Int, b: Int): Double {
        val (hi, lo) = listOf(luminance(a), luminance(b)).sortedDescending()
        return (hi + 0.05) / (lo + 0.05)
    }

    private fun check(what: String, fg: Int, bg: Int, min: Double) =
        contrast(fg, bg).let { assertTrue("$what: contrast %.2f".format(it), it >= min) }

    @Test
    fun everythingIsReadableInEveryTheme() {
        for (t in Theme.entries) for (back in listOf(t.bg, t.panel)) {
            check("${t.label} text", t.text, back, 7.0)
            check("${t.label} muted", t.muted, back, 4.5)
            check("${t.label} gold", t.goldText, back, 4.5)
            check("${t.label} accent", t.accentText, back, 4.5)
            check("${t.label} danger", t.danger, back, 4.0)
            t.tiers.forEachIndexed { i, c -> check("${t.label} ${Tier.entries[i].label}", c, back, 4.0) }
        }
    }

    @Test
    fun arrowsAndButtonLabelsStandOut() {
        for (t in Theme.entries) {
            for (dir in Dir.entries) check("${t.label} $dir", t.arrow(dir), t.panel, 3.5)
            for (dir in Dir.entries) check("${t.label} arrow on the $dir block", Theme.GLYPH, t.block(dir), 4.5)
            assertEquals(4, Dir.entries.map { t.block(it) }.toSet().size)
            check("${t.label} button", Theme.GLYPH, t.accent, 4.5)
            check("${t.label} hint button", Theme.GLYPH, t.gold, 4.5)
            assertEquals(Tier.entries.size, t.tiers.toSet().size)
            assertEquals(4, Dir.entries.map { t.arrow(it) }.toSet().size)
        }
    }

    @Test
    fun thereAreEightThemes() {
        assertEquals(8, Theme.entries.size)
        assertEquals(8, Theme.entries.map { it.label }.toSet().size)
    }

    @Test
    fun themesCycleAndFallBackToNight() {
        assertEquals(Theme.entries.toList(), generateSequence(Theme.NIGHT) { it.next() }.take(Theme.entries.size).toList())
        assertEquals(Theme.NIGHT, Theme.entries.last().next())
        assertEquals(Theme.NIGHT, Theme.named(null))
        assertEquals(Theme.LIGHT, Theme.named("LIGHT"))
    }
}
