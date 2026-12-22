package com.arrowescape.game

/** Stopwatch for a level. It only counts while [running]. [now] returns the current time in ms. */
class GameClock(private val now: () -> Long) {

    private var banked = 0L
    private var since = 0L

    var running = false
        set(value) {
            if (value == field) return
            if (value) since = now() else banked += now() - since
            field = value
        }

    val elapsed: Long
        get() = banked + if (running) now() - since else 0L

    /** Continues from [ms], without starting or stopping the clock. */
    fun reset(ms: Long) {
        banked = ms
        since = now()
    }
}

/** 83400 ms is "1:23", or "1:23.4" with [tenths]. Hours are only shown when needed. Never rounds up. */
fun formatTime(ms: Long, tenths: Boolean = false): String {
    val s = ms / 1000
    val h = s / 3600
    val sec = (s % 60).toString().padStart(2, '0')
    val min = s % 3600 / 60
    val base = if (h > 0) "$h:${min.toString().padStart(2, '0')}:$sec" else "$min:$sec"
    return if (tenths) "$base.${ms % 1000 / 100}" else base
}

/** The time in words for screen readers. */
fun spokenTime(ms: Long): String {
    fun part(n: Long, unit: String) = if (n == 1L) "1 $unit" else "$n ${unit}s"
    val s = ms / 1000
    val parts = listOf(s / 3600 to "hour", s % 3600 / 60 to "minute").filter { it.first > 0 }.map { part(it.first, it.second) }
    return (parts + part(s % 60, "second")).joinToString(" ")
}
