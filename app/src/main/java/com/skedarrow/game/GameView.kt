package com.skedarrow.game

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PointF
import android.graphics.PorterDuff
import android.graphics.PorterDuffColorFilter
import android.graphics.RectF
import android.graphics.Typeface
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.util.LruCache
import android.view.HapticFeedbackConstants
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import android.view.WindowInsets
import android.view.accessibility.AccessibilityNodeProvider
import java.time.Instant
import java.time.YearMonth
import java.time.ZoneId
import java.util.concurrent.Executors
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

class GameView(context: Context) : View(context) {

    /** An explanation in a bubble. */
    private enum class Tip { WINS, POINTS }

    private enum class State { MENU, LEVELS, DAILY, MODES, TROPHIES, ALBUM, PLAYING, WON, LOST }

    /** The modes that ask something before they start. */
    private enum class Setup { ZEN, TIMER, STRICT }

    /** Actions that interrupt the current attempt, so they ask first. */
    private enum class Confirm(val title: String, val line1: String, val line2: String, val action: String) {
        RESTART("RESTART LEVEL?", "Your progress on this level", "will be lost.", "Restart"),
        SKIP("SKIP LEVEL?", "You can come back to it", "from the level list.", "Skip level"),
        /** Leaving after the hearts have run out. Only asked if there is a win streak to lose. */
        GIVE_UP("LEAVE LEVEL?", "", "", "Main menu")
    }

    private companion object {
        const val MAX_HEARTS = 3
        const val TOTAL = LevelGenerator.TOTAL_LEVELS
        /** The level on screen when the app was left. */
        const val SAVED_GAME = "game"
        /** A level left for the main menu is stored under this plus its number. */
        const val SAVED_LEVEL = "level_game_"
        /** A daily puzzle in progress is stored under this plus its day. */
        const val SAVED_DAILY = "daily_game_"
        /** The daily puzzle on screen when the app went to the background. */
        const val OPEN_DAILY = "daily_open"
        /** Levels that can be skipped at a time. Clearing a skipped one gives the skip back. */
        const val MAX_SKIPS = 3
        // The level list shows one page of PAGE_COLS x PAGE_ROWS levels at a time.
        const val PAGE_COLS = 5
        const val PAGE_ROWS = 10
        const val PAGE = PAGE_COLS * PAGE_ROWS
        const val PAGES = (TOTAL + PAGE - 1) / PAGE
        /** Pages the double arrows turn at once, which is 500 levels. */
        const val PAGE_JUMP = 10

        // Screen-reader ids. Arrows use ARROW_ID + arrow.id.
        const val STATUS_ID = 1
        const val MENU_ID = 2
        const val HINT_ID = 3
        const val RESTART_ID = 4
        const val PLAY_ID = 5
        const val PREV_ID = 6
        const val NEXT_ID = 7
        const val VERSION_ID = 8
        const val MUTE_ID = 9
        const val PAUSE_ID = 10
        const val CLOSE_MENU_ID = 12
        const val OVERLAY_ID = 13
        const val OVERLAY_MENU_ID = 14
        const val VIBRATION_ID = 15
        const val MAIN_MENU_ID = 16
        const val ZOOM_ID = 17
        const val SKIP_ID = 18
        const val LEVELS_ID = 19
        const val PREV_PAGE_ID = 20
        const val NEXT_PAGE_ID = 21
        const val DAILY_ID = 22
        const val THEME_ID = 23
        const val PRIVACY_ID = 24
        const val TODAY_ID = 25
        const val LIFE_ID = 26
        const val POINTS_ID = 27
        const val HELP_ID = 28
        const val TIP_ID = 29
        const val AD_ID = 30
        const val WINS_ID = 31
        const val PAUSE_BUTTON_ID = 32
        const val JUMP_BACK_ID = 33
        const val JUMP_AHEAD_ID = 34
        const val MODES_ID = 35
        const val REMINDER_ID = 36
        const val ZEN_ID = 37
        const val STRICT_ID = 38
        const val TROPHIES_ID = 39
        const val HEART_ID = 40
        const val NEW_BOARD_ID = 41
        const val ALBUM_ID = 42
        const val TIMER_ID = 43
        const val SIZE_ID = 50 // + position in ZenSize
        const val MONTH_ID = 60 // + month, 1 to 12
        const val TIER_ID = 80 // + position in Tier
        const val PICTURE_ID = 100 // + place in the album
        /** The timer turns red with this much time left. */
        const val HURRY_MS = 10_000L
        /** Holding an arrow this long shows its path instead of tapping it. */
        const val HOLD_MS = 350L
        /** How long a [Tip] stays on screen, unless it's tapped away. */
        const val TIP_MS = 4000L
        /** Height of an item in the menu. */
        const val MENU_ROW_DP = 44f
        /** Height of the version line at the bottom of the menu. */
        const val VERSION_ROW_DP = 30f
        /** Height of the tip for new players, between the board and the buttons. */
        const val TIP_DP = 52f
        /** Goes up when the boards change so much that old times can't be compared any more. */
        const val BOARDS = 5
        val FIRST_TIP = "Tap an arrow to send it off the board." to "If another arrow is in its way, you lose a heart."
        val PLANE_TIP = "Paper planes can jump over one piece in their way." to "Two in the way still block them."
        const val ARROW_ID = 1000
        const val DAY_ID = 3000 // + day of the month
        const val LEVEL_ID = 10_000 // + level number

        /** Corners of a gear tooth: degrees from its middle, and whether they are on the outer circle. */
        val GEAR_TOOTH = listOf(-14f to false, -8.5f to true, 8.5f to true, 14f to false)
        val WEEKDAYS = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")

        /** Middle of the title on the home screen, as a share of the height. */
        const val TITLE_Y = 0.3f

        /** Bronze, silver and gold. */
        val TROPHY_COLORS = intArrayOf(0xFFC77B3B.toInt(), 0xFFA9B4C2.toInt(), 0xFFF2B632.toInt())
        val MONTHS = listOf("Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec")

        const val ZEN_DETAIL = "No hearts, no timer, no hurry."
        const val STRICT_DETAIL = "Super Hard. One wrong tap ends the board."
        const val TIMER_DETAIL = "Beat the clock. A wrong tap costs 2 seconds."
    }

    /** Mixes [c] with white. */
    private fun lighten(c: Int, f: Float): Int {
        fun up(v: Int) = (v + (255 - v) * f).toInt()
        return Color.rgb(up(Color.red(c)), up(Color.green(c)), up(Color.blue(c)))
    }

    private fun shade(c: Int, f: Float) =
        Color.rgb((Color.red(c) * f).toInt(), (Color.green(c) * f).toInt(), (Color.blue(c) * f).toInt())

    // ---- persistent progress ----
    private val prefs = context.getSharedPreferences("skedarrow", Context.MODE_PRIVATE)
    var theme = Theme.named(prefs.getString("theme", null))
        private set
    private var unlocked = prefs.getInt("unlocked", 1).coerceIn(1, TOTAL)
    /** Best stars per level, 0 if it hasn't been cleared. Index 0 is unused. */
    private val stars = IntArray(TOTAL + 1) { prefs.getInt("stars_$it", 0) }
    private val dailyLog = loadDailyLog()

    init {
        // Up to 3.8.0 the levels ended at 500, so clearing the last one unlocked nothing.
        if (unlocked < TOTAL && stars[unlocked] > 0) {
            unlocked++
            prefs.edit().putInt("unlocked", unlocked).apply()
        }
    }

    /** Earned with daily puzzles, spent on new lives. Puzzles cleared before there were points count too. */
    private var points = prefs.getInt("points", -1).takeIf { it >= 0 } ?: (dailyLog.count * Daily.POINTS).coerceAtMost(Daily.MAX_POINTS)
        set(value) {
            field = value
            prefs.edit().putInt("points", value).apply()
        }
    private val adBreak = AdBreak(prefs.getInt("ad_games", 0), prefs.getLong("ad_shown", 0L))
    private val winStreak = WinStreak(prefs.getInt("win_streak", 0), prefs.getInt("win_best", 0))
    private val freeHearts =
        FreeHearts(prefs.getInt("free_hearts", 0), prefs.getInt("strict_wins", 0), prefs.getInt("free_hearts_earned", 0))
    private var zenSize = ZenSize.entries.getOrElse(prefs.getInt("zen_size", 0)) { ZenSize.SMALL }
    private var timerTier = Tier.entries.getOrElse(prefs.getInt("timer_tier", 0)) { Tier.EASY }
    /** Best stars per picture, 0 if it hasn't been cleared. */
    private val pictureStars = IntArray(Pictures.ALL.size) { prefs.getInt("picture_$it", 0) }
    private var selectedLevel = unlocked
        set(value) {
            field = value
            loadLevel(value)
        }

    // ---- level loading ----
    /** A generated level. [board] is never played on directly; each attempt uses a copy. */
    private class LoadedLevel(val number: Int, val board: Board, val difficulty: Difficulty?)

    private val main = Handler(Looper.getMainLooper())
    private val worker = Executors.newSingleThreadExecutor()
    private val levels = LruCache<Int, LoadedLevel>(24)
    private val loading = HashSet<Int>()
    /** Level to start as soon as it has been generated, or 0. */
    @Volatile private var pendingLevel = 0
    /** The level asked for last. Older requests still waiting are skipped. */
    @Volatile private var wantedLevel = 0
    private var released = false

    /** Closes the app. */
    var onExit: (() -> Unit)? = null

    /** The ad for a new life. */
    var lifeAd: LifeAd? = null
        set(value) {
            field = value
            prepareAd() // a level on its last heart may have been restored already
        }

    /** The ad between games. */
    var breakAd: BreakAd? = null
        set(value) {
            field = value
            prepareBreak()
        }

    /** Shows how to play. */
    var onHelp: (() -> Unit)? = null

    /** Shows the privacy policy. */
    var onPrivacy: (() -> Unit)? = null

    /** Turns the reminder on, after Android's own question. The answer comes back in [setReminder]. */
    var onRemind: (() -> Unit)? = null

    private val packageInfo = context.packageManager.getPackageInfo(context.packageName, 0)
    private val versionName = packageInfo.versionName

    // ---- game state ----
    private var state = State.MENU
        set(value) {
            field = value
            syncClock()
        }
    /** The level being played, a negative number for a [Daily] puzzle, or the number of a board in the [Modes]. */
    private var level = 1
    private val isDaily get() = level < 0
    private val isZen get() = Modes.isZen(level)
    private val isStrict get() = Modes.isStrict(level)
    private val isPicture get() = Modes.isPicture(level)
    private val isTimer get() = Modes.isTimer(level)
    private val isMode get() = Modes.isMode(level)
    /** True on a level, which is the only kind of board with a personal best, a win streak and a next one to unlock. */
    private val isLevel get() = !isDaily && !isMode
    private var board: Board? = null
    private var difficulty: Difficulty? = null
    private var hearts = MAX_HEARTS
    private var mistakes = 0
    private var hintsLeft = 0
    private var earnedStars = 0
    /** Points earned by the last win. */
    private var earnedPoints = 0
    /** True if the last win would have earned points, but the player already had the most. */
    private var pointsWereFull = false
    /** True after a new life in this attempt, from points or an ad. */
    private var boughtLife = false
    /** From the moment an ad is asked to show until it has closed. */
    private var watchingAd = false
    /** True if the last win added to the win streak. */
    private var streakGrew = false
    /** The trophy that the last win brought, if any. */
    private var newTrophy: Trophy? = null
    /** True if the last win in Strict earned a free heart. */
    private var heartEarned = false
    /** The open popup of a mode, if any. */
    private var setup: Setup? = null
    /** True if the last win added a picture to the album. */
    private var pictureAdded = false
    /** Time allowed for the board in Timer, and what wrong taps have cost so far, in ms. */
    private var timerLimit = 0L
    private var timerPenalty = 0L
    /** The question about the reminder, shown once after a daily puzzle. */
    private var askingReminder = false
    private var reminderOn = false
    /** The date tapped in the calendar, whose popup is open. */
    private var chosenDay: Long? = null
    private var levelStart = 0L
    private var stateChangedAt = 0L
    /** The explanation on screen, if any. */
    private var tip: Tip? = null
    private val hideTip = Runnable {
        tip = null
        invalidate()
    }
    private var menuOpen = false
    private var paused = false
        set(value) {
            field = value
            syncClock()
        }
    private var confirm: Confirm? = null
        set(value) {
            field = value
            syncClock()
        }

    // ---- timer ----
    private val clock = GameClock { SystemClock.uptimeMillis() }
    /** False for a level saved before there was a timer, or on a board from before 5.0.0. It can't set a best. */
    private var timed = true
    private var newBest = false
    private val tick = Runnable { invalidate() }

    /** Personal best of a difficulty in ms, or null if none of its levels has been cleared yet. */
    private fun best(tier: Tier): Long? = prefs.getLong("best_${tier.name}", 0L).takeIf { it > 0 }

    /** The clock runs while the board can be played, and stops with the last arrow, not its animation. */
    private fun syncClock() {
        clock.running = (isLevel || isTimer) && state == State.PLAYING && !paused && confirm == null && (board?.count ?: 0) > 0
    }

    /** Time left in Timer, in ms. */
    private fun remaining() = (timerLimit - timerPenalty - clock.elapsed).coerceAtLeast(0L)

    /** Time left, rounded up, so it only shows 0:00 when it's over. */
    private fun remainingText() = formatTime((remaining() + 999) / 1000 * 1000)

    private fun timeText(tenths: Boolean = false) = if (timed) formatTime(clock.elapsed, tenths) else "--:--"

    private fun bestText(tier: Tier) = "PB " + (best(tier)?.let { formatTime(it, tenths = true) } ?: "--:--")

    // ---- sound ----
    private val sfx = Sfx(context).also { it.muted = prefs.getBoolean("muted", false) }
    private val haptics = Haptics(context).also { it.enabled = prefs.getBoolean("vibration", true) }

    // ---- animation state ----
    private class Flyer(val arrow: Arrow, val start: Long, val jumps: Boolean)
    private class Particle(
        var x: Float, var y: Float, var vx: Float, var vy: Float,
        val color: Int, val born: Long, val life: Long, val size: Float
    )
    private class Deco(var x: Float, var y: Float, val dir: Dir, val plane: Boolean, val speed: Float, val size: Float)

    private val flyers = ArrayList<Flyer>()
    private val particles = ArrayList<Particle>()
    private val decos = ArrayList<Deco>()
    private var shakeId = -1
    private var shakeStart = 0L
    /** The pieces that stopped the last one tapped. */
    private var flashIds = emptySet<Int>()
    private var flashStart = 0L
    private var hintId = -1
    private var hintStart = 0L
    private var lastFrame = 0L
    private val fx = Random(SystemClock.uptimeMillis())

    // ---- layout ----
    /** Pixels per dp, scaled down for small windows (split screen) and up for tablets. */
    private var dpScale = resources.displayMetrics.density
    private fun dp(v: Float) = v * dpScale
    private var safeTop = 0f
    private var safeBottom = 0f
    private val camera = BoardCamera()
    private val cell get() = camera.cell
    private val boardLeft get() = camera.left
    private val boardTop get() = camera.top
    /** The part of the screen the board can use. */
    private val playArea = RectF()
    private val boardRect = RectF()
    private val menuBtn = RectF()
    private val hintBtn = RectF()
    private val restartBtn = RectF()
    private val pauseBtn = RectF()
    private val playBtn = RectF()
    private val prevBtn = RectF()
    private val nextBtn = RectF()
    private val overlayBtn = RectF()
    private val overlayMenuBtn = RectF()
    private val dropdown = RectF()
    /** On the home screen the menu only has the switches, the theme, the help and the privacy policy. */
    private val homeDropdown = RectF()
    private val muteItem = RectF()
    private val vibrationItem = RectF()
    private val themeItem = RectF()
    private val pauseItem = RectF()
    private val mainMenuItem = RectF()
    private val skipItem = RectF()
    private val zoomBtn = RectF()
    private val levelsBtn = RectF()
    private val modesBtn = RectF()
    /** The rows of the modes screen: Pictures, Zen, Timer, Strict and Trophies. */
    private val modeRows = List(5) { RectF() }
    private val zenSizes = List(ZenSize.entries.size) { RectF() }
    private val timerTiers = List(Tier.entries.size) { RectF() }
    /** The months on the trophy screen. */
    private val shelf = RectF()
    private val reminderItem = RectF()
    /** The offer to use a free heart, above the ad. */
    private val heartBtn = RectF()
    private val dailyBtn = RectF()
    private val helpItem = RectF()
    private val homeHelpItem = RectF()
    /** Where new players see how to play, on the levels with a [levelTip]. */
    private val tipRect = RectF()
    private val privacyItem = RectF()
    private val homePrivacyItem = RectF()
    private val prevPageBtn = RectF()
    private val nextPageBtn = RectF()
    private val jumpBackBtn = RectF()
    private val jumpAheadBtn = RectF()
    private val pageArea = RectF()
    /** Popup with three choices: these two replace [overlayMenuBtn]. */
    private val overlaySkipBtn = RectF()
    private val overlayMenuHalf = RectF()

    // ---- level list ----
    private var page = 0

    // ---- daily calendar ----
    /** The month on show. */
    private var month = Daily.month(Daily.today())
    private val calendarArea = RectF()
    /** The screen that Back in the calendar goes to. */
    private var calendarFrom = State.MENU
    private var trophyYear = month.year
    private var albumPage = PictureGroup.FRUIT
    private val prevMonthBtn = RectF()
    private val nextMonthBtn = RectF()
    private val todayBtn = RectF()

    private val lifeBtn = RectF()
    /** Balance on the home screen, and in the corner of the calendar. */
    private val homePoints = RectF()
    private val homeWins = RectF()
    /** The win streak during a level, below the hearts. */
    private val gameWins = RectF()
    private val adBtn = RectF()
    private val calendarPoints = RectF()

    // ---- paints & paths ----
    private val fill = Paint(Paint.ANTI_ALIAS_FLAG)
    private val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
    private val glyph = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL_AND_STROKE
        strokeJoin = Paint.Join.ROUND
        strokeWidth = 5f
    }
    private val text = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
        typeface = Typeface.create("sans-serif", Typeface.BOLD)
        color = theme.text
    }
    private val tmpRect = RectF()
    /** Keeps the edges of the pixels sharp when a picture is drawn larger. */
    private val pixels = Paint().apply { isFilterBitmap = false }
    /** The pictures with one pixel per piece, made when they're first needed. */
    private val pictures = arrayOfNulls<Bitmap>(Pictures.ALL.size)
    private val tmpPath = Path()

    /** Right-pointing arrow in a 100×100 box centred on the origin. */
    private val arrowPath = Path().apply {
        moveTo(-26f, -7f); lineTo(4f, -7f); lineTo(4f, -20f); lineTo(27f, 0f)
        lineTo(4f, 20f); lineTo(4f, 7f); lineTo(-26f, 7f); close()
    }

    /** A right-pointing paper plane seen from above, in the same box: its shape, its two wings and the fold between them. */
    private val planePath = polygon(42f, 0f, -36f, -36f, -24f, 0f, -36f, 36f)
    private val leftWing = polygon(42f, 0f, -36f, -36f, -24f, -5f)
    private val rightWing = polygon(42f, 0f, -36f, 36f, -24f, 5f)
    private val planeFold = polygon(36f, 0f, -25f, -4f, -36f, 0f, -25f, 4f)

    private fun polygon(vararg p: Float) = Path().apply {
        moveTo(p[0], p[1])
        for (i in 2 until p.size step 2) lineTo(p[i], p[i + 1])
        close()
    }

    private val a11y = GameAccessibility(this, ::a11yItems, ::handleTap)

    init {
        isFocusable = true
        resetOldBests()
        loadLevel(selectedLevel)
        restoreGame()
    }

    // =====================================================================
    // Lifecycle / layout
    // =====================================================================

    override fun onApplyWindowInsets(insets: WindowInsets): WindowInsets {
        if (Build.VERSION.SDK_INT >= 30) {
            // System bars count too: they can't be hidden in split screen or a desktop window.
            val safe = insets.getInsets(WindowInsets.Type.systemBars() or WindowInsets.Type.displayCutout())
            safeTop = safe.top.toFloat()
            safeBottom = safe.bottom.toFloat()
            doLayout()
            invalidate()
        } else if (Build.VERSION.SDK_INT >= 28) {
            insets.displayCutout?.let {
                safeTop = it.safeInsetTop.toFloat()
                safeBottom = it.safeInsetBottom.toFloat()
            }
            doLayout()
        }
        return super.onApplyWindowInsets(insets)
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        dpScale = resources.displayMetrics.density * uiScale(w, h)
        flyers.clear() // their paths belong to the old layout
        doLayout()
        seedDecos()
        a11y.contentChanged()
    }

    /** 1 on phones, less in windows too small for the menus, more on tablets. */
    private fun uiScale(w: Int, h: Int): Float {
        val density = resources.displayMetrics.density
        val wDp = w / density
        val hDp = h / density
        val fit = min(wDp / 320f, hDp / 640f)
        return if (fit < 1f) fit.coerceAtLeast(0.3f) else min(wDp / 480f, hDp / 900f).coerceIn(1f, 2f)
    }

    /** What new players see on the levels that bring something new, until they clear them. */
    private fun levelTip(): Pair<String, String>? = when {
        !isLevel || stars[level] > 0 -> null
        level == 1 -> FIRST_TIP
        level == LevelGenerator.PLANES_FROM -> PLANE_TIP
        else -> null
    }

    private fun showsTip() = levelTip() != null

    private fun doLayout() {
        val w = width.toFloat()
        val h = height.toFloat()
        if (w <= 0f || h <= 0f) return

        val hudBottom = safeTop + dp(112f) // buttons, then the timer row
        val btnH = dp(56f)
        val btnY = h - safeBottom - dp(28f) - btnH
        val areaTop = hudBottom
        val tipHeight = if (showsTip()) dp(TIP_DP) else 0f
        val areaBottom = btnY - dp(16f) - tipHeight
        tipRect.set(dp(16f), areaBottom, w - dp(16f), areaBottom + tipHeight)
        // Big boards get slimmer margins, so their tiles stay easier to tap.
        val pad = if ((board?.cols ?: 0) >= 12) dp(4f) else dp(14f)

        board?.let { b ->
            camera.layout(0f, areaTop, w, areaBottom, pad + dp(8f), b.cols, b.rows)
        }
        playArea.set(0f, areaTop, w, areaBottom)

        menuBtn.set(dp(16f), safeTop + dp(20f), dp(16f) + dp(48f), safeTop + dp(68f))
        val rowH = dp(MENU_ROW_DP)
        val ddTop = menuBtn.bottom + dp(8f)
        dropdown.set(menuBtn.left, ddTop, menuBtn.left + dp(212f), ddTop + rowH * 8 + dp(6f) + dp(VERSION_ROW_DP))
        muteItem.set(dropdown.left, ddTop + dp(6f), dropdown.right, ddTop + dp(6f) + rowH)
        vibrationItem.set(dropdown.left, muteItem.bottom, dropdown.right, muteItem.bottom + rowH)
        themeItem.set(dropdown.left, vibrationItem.bottom, dropdown.right, vibrationItem.bottom + rowH)
        reminderItem.set(dropdown.left, themeItem.bottom, dropdown.right, themeItem.bottom + rowH)
        homeHelpItem.set(dropdown.left, reminderItem.bottom, dropdown.right, reminderItem.bottom + rowH)
        homePrivacyItem.set(dropdown.left, homeHelpItem.bottom, dropdown.right, homeHelpItem.bottom + rowH)
        homeDropdown.set(dropdown.left, ddTop, dropdown.right, homePrivacyItem.bottom + dp(VERSION_ROW_DP))
        pauseItem.set(dropdown.left, themeItem.bottom, dropdown.right, themeItem.bottom + rowH)
        skipItem.set(dropdown.left, pauseItem.bottom, dropdown.right, pauseItem.bottom + rowH)
        mainMenuItem.set(dropdown.left, skipItem.bottom, dropdown.right, skipItem.bottom + rowH)
        helpItem.set(dropdown.left, mainMenuItem.bottom, dropdown.right, mainMenuItem.bottom + rowH)
        privacyItem.set(dropdown.left, helpItem.bottom, dropdown.right, helpItem.bottom + rowH)

        val bw = min(dp(140f), (w - dp(32f + 20f)) / 3f)
        pauseBtn.set(w / 2f - bw / 2f, btnY, w / 2f + bw / 2f, btnY + btnH)
        hintBtn.set(pauseBtn.left - dp(10f) - bw, btnY, pauseBtn.left - dp(10f), btnY + btnH)
        restartBtn.set(pauseBtn.right + dp(10f), btnY, pauseBtn.right + dp(10f) + bw, btnY + btnH)

        homePoints.set(w - dp(16f + 76f), menuBtn.centerY() - dp(16f), w - dp(16f), menuBtn.centerY() + dp(16f))
        homeWins.set(homePoints.left - dp(8f + 66f), homePoints.top, homePoints.left - dp(8f), homePoints.bottom)
        gameWins.set(w - dp(84f), menuBtn.bottom + dp(4f), w, menuBtn.bottom + dp(44f))
        calendarPoints.set(w - dp(16f + 68f), menuBtn.centerY() - dp(16f), w - dp(16f), menuBtn.centerY() + dp(16f))
        zoomBtn.set(menuBtn.left, menuBtn.bottom + dp(5f), menuBtn.right, menuBtn.bottom + dp(43f))

        // On short screens the menu moves up, so that all buttons fit.
        val playY = min(h * 0.66f, h - safeBottom - dp(28f + 52f + 8f + 52f + 14f + 68f))
        playBtn.set(w / 2f - dp(120f), playY, w / 2f + dp(120f), playY + dp(68f))
        dailyBtn.set(w / 2f - dp(154f), playBtn.bottom + dp(14f), w / 2f - dp(4f), playBtn.bottom + dp(66f))
        levelsBtn.set(w / 2f + dp(4f), dailyBtn.top, w / 2f + dp(154f), dailyBtn.bottom)
        modesBtn.set(dailyBtn.left, dailyBtn.bottom + dp(8f), levelsBtn.right, dailyBtn.bottom + dp(60f))
        val selY = min(h * 0.54f, playY - dp(84f))
        prevBtn.set(w / 2f - dp(140f), selY - dp(30f), w / 2f - dp(80f), selY + dp(30f))
        nextBtn.set(w / 2f + dp(80f), selY - dp(30f), w / 2f + dp(140f), selY + dp(30f))

        jumpBackBtn.set(w / 2f - dp(156f), btnY, w / 2f - dp(108f), btnY + btnH)
        prevPageBtn.set(jumpBackBtn.right, btnY, w / 2f - dp(60f), btnY + btnH)
        nextPageBtn.set(w / 2f + dp(60f), btnY, w / 2f + dp(108f), btnY + btnH)
        jumpAheadBtn.set(nextPageBtn.right, btnY, w / 2f + dp(156f), btnY + btnH)
        val pageWidth = min(w - dp(24f), dp(440f))
        pageArea.set((w - pageWidth) / 2f, menuBtn.bottom + dp(12f), (w + pageWidth) / 2f, btnY - dp(12f))

        prevMonthBtn.set(w / 2f - dp(150f), menuBtn.bottom + dp(16f), w / 2f - dp(90f), menuBtn.bottom + dp(64f))
        nextMonthBtn.set(w / 2f + dp(90f), prevMonthBtn.top, w / 2f + dp(150f), prevMonthBtn.bottom)
        todayBtn.set(w / 2f - dp(120f), btnY, w / 2f + dp(120f), btnY + btnH)
        // Six weeks, with cells no taller than they need to be on long screens.
        val calendarTop = prevMonthBtn.bottom + dp(28f)
        val calendarHeight = min(pageArea.bottom - calendarTop, pageWidth / 7f * 1.15f * 6f)
        calendarArea.set(pageArea.left, calendarTop, pageArea.right, calendarTop + calendarHeight)

        modeRows.forEachIndexed { i, r ->
            val top = pageArea.top + dp(4f + 88f * i)
            r.set(pageArea.left, top, pageArea.right, top + dp(78f))
        }
        val chip = dp(262f / 3f)
        fun chipRect(r: RectF, i: Int, top: Float, height: Float) {
            val left = w / 2f - dp(139f) + (chip + dp(8f)) * (i % 3)
            r.set(left, h / 2f + dp(top), left + chip, h / 2f + dp(top + height))
        }
        zenSizes.forEachIndexed { i, r -> chipRect(r, i, -36f, 52f) }
        timerTiers.forEachIndexed { i, r -> chipRect(r, i, if (i < 3) -54f else -8f, 40f) }
        val shelfTop = prevMonthBtn.bottom + dp(16f)
        shelf.set(pageArea.left, shelfTop, pageArea.right, min(h - safeBottom - dp(24f), shelfTop + dp(4f * 132f)))

        overlayBtn.set(w / 2f - dp(110f), h / 2f + dp(70f), w / 2f + dp(110f), h / 2f + dp(128f))
        overlayMenuBtn.set(w / 2f - dp(110f), h / 2f + dp(140f), w / 2f + dp(110f), h / 2f + dp(184f))
        lifeBtn.set(w / 2f - dp(110f), h / 2f - dp(2f), w / 2f + dp(110f), h / 2f + dp(52f))
        adBtn.set(lifeBtn.left, h / 2f - dp(66f), lifeBtn.right, h / 2f - dp(12f))
        heartBtn.set(lifeBtn.left, h / 2f - dp(130f), lifeBtn.right, h / 2f - dp(76f))
        overlaySkipBtn.set(w / 2f - dp(134f), overlayMenuBtn.top, w / 2f - dp(4f), overlayMenuBtn.bottom)
        overlayMenuHalf.set(w / 2f + dp(4f), overlayMenuBtn.top, w / 2f + dp(134f), overlayMenuBtn.bottom)
    }

    private fun seedDecos() {
        decos.clear()
        if (width == 0) return
        repeat(16) {
            decos += Deco(
                fx.nextFloat() * width, fx.nextFloat() * height,
                Dir.entries.random(fx), it % 3 == 0, dp(14f + fx.nextFloat() * 26f), dp(34f + fx.nextFloat() * 30f)
            )
        }
    }

    // =====================================================================
    // Game flow
    // =====================================================================

    /** Generates level [n] on the worker thread unless it's already there or on its way. */
    private fun loadLevel(n: Int) {
        if (released || n == 0 || (n > TOTAL && !Modes.isMode(n)) || levels.get(n) != null) return
        wantedLevel = n
        if (!loading.add(n)) return
        worker.execute {
            if (n != wantedLevel && n != pendingLevel && !Modes.isMode(n)) {
                main.post {
                    loading.remove(n)
                    if (n == selectedLevel || n == pendingLevel) loadLevel(n)
                }
                return@execute
            }
            val b = LevelGenerator.generate(n)
            val loaded = LoadedLevel(n, b, b.analyze())
            main.post {
                if (released) return@post
                loading.remove(n)
                levels.put(n, loaded)
                if (pendingLevel == n) begin(loaded)
                a11y.contentChanged()
                invalidate()
            }
        }
    }

    /** Starts level [n] now, or as soon as it's generated. The current screen stays up until then. */
    private fun startLevel(n: Int) {
        if (n > 0) prefs.edit().remove(SAVED_LEVEL + n).apply()
        pendingLevel = n
        val loaded = levels.get(n)
        if (loaded != null) begin(loaded) else loadLevel(n)
    }

    private fun begin(loaded: LoadedLevel) {
        pendingLevel = 0
        setup = null
        level = loaded.number
        board = loaded.board.copy()
        difficulty = loaded.difficulty
        hearts = Modes.hearts(level)
        mistakes = 0
        hintsLeft = Modes.hints(level)
        flyers.clear()
        particles.clear()
        shakeId = -1; flashIds = emptySet(); hintId = -1
        state = State.PLAYING
        menuOpen = false
        paused = false
        confirm = null
        chosenDay = null
        boughtLife = false
        clock.reset(0)
        timed = isLevel || isTimer
        if (isTimer) startCountdown()
        newBest = false
        levelStart = SystemClock.uptimeMillis()
        doLayout()
        camera.reset()
        invalidate()
        announce(statusLabel())
        prepareAd() // Extreme and Super Extreme levels only have one heart
        prepareBreak()
    }

    /** Continues level [n] if it was left halfway, or starts it. */
    private fun openLevel(n: Int) {
        val saved = prefs.getString(SAVED_LEVEL + n, null)?.let { SavedGame.decode(it, MAX_HEARTS) }
        if (saved == null || saved.level != n) { startLevel(n); return }
        resume(saved, paused = false)
        announce(statusLabel())
    }

    private fun inProgress(n: Int) = prefs.contains(SAVED_LEVEL + n)

    /**
     * Stores the level in progress, or clears the stored one if no level is being played. When [leaving]
     * for the main menu, the level is kept for later instead of being on screen at the next launch.
     */
    private fun saveGame(leaving: Boolean = false) {
        val b = board
        val d = difficulty
        val e = prefs.edit()
        e.remove(SAVED_GAME).remove(OPEN_DAILY)
        if (isDaily && (state == State.PLAYING || state == State.LOST)) {
            e.remove(SAVED_DAILY + Daily.day(level))
            if (state == State.PLAYING) e.putLong(OPEN_DAILY, Daily.day(level))
        }
        if (!isDaily && (state == State.PLAYING || state == State.LOST)) e.remove(SAVED_LEVEL + level)
        if (state == State.PLAYING && b != null && d != null && !isReplay()) {
            val started = b.count < d.arrows || mistakes > 0 || boughtLife || hintsLeft < Modes.hints(level)
            val time = if (timed) clock.elapsed else SavedGame.NO_TIME
            val saved = SavedGame(level, hearts, hintsLeft, hintId, time, d, b, boughtLife).encode()
            if (!isDaily && !leaving) e.putString(SAVED_GAME, saved)
            else if (started) e.putString(if (isDaily) SAVED_DAILY + Daily.day(level) else SAVED_LEVEL + level, saved)
        }
        e.apply()
    }

    /** A daily puzzle that was cleared before. It isn't stored, since the calendar only offers to replay it. */
    private fun isReplay() = isDaily && dailyLog.done(Daily.day(level))

    /** The stored attempt at the daily puzzle of [day], or null if it hasn't been started. */
    private fun savedDaily(day: Long): SavedGame? =
        if (dailyLog.done(day)) null
        else prefs.getString(SAVED_DAILY + day, null)?.let { SavedGame.decode(it, MAX_HEARTS) }

    /** Goes back to the calendar. The puzzle can be continued from there. */
    private fun leaveDaily() {
        saveGame()
        openCalendar(Daily.day(level))
    }

    /** Goes back to the calendar after a win, where the game asks once whether it should remind the player. */
    private fun finishDaily() {
        val won = state == State.WON
        openCalendar(Daily.day(level))
        if (!won || reminderOn || prefs.getBoolean("reminder_asked", false)) return
        prefs.edit().putBoolean("reminder_asked", true).apply()
        askingReminder = true
        announce(reminderQuestion.toList().joinToString(" "))
    }

    /** Shows the calendar when the reminder was tapped. A level in progress is kept for later. */
    fun openToday() {
        if (watchingAd || state == State.WON || state == State.LOST) return
        if (state == State.PLAYING) {
            if ((board?.count ?: 0) == 0) return // about to be cleared
            saveGame(leaving = true)
            if (isLevel) selectedLevel = level
        }
        calendarFrom = State.MENU
        openCalendar(Daily.today())
        saveGame()
        invalidate()
        a11y.contentChanged()
    }

    fun refreshReminder() {
        reminderOn = Reminder.isOn(context)
        invalidate()
        a11y.contentChanged()
    }

    fun setReminder(on: Boolean) {
        Reminder.turn(context, on)
        prefs.edit().putBoolean("reminder_asked", true).apply()
        refreshReminder()
        announce("Reminder ${if (reminderOn) "on" else "off"}")
    }

    private fun toggleReminder() {
        if (reminderOn) setReminder(false) else onRemind?.invoke()
    }

    // ---- modes ----

    /** The board to play next in a mode. The number goes up with each board that's done. */
    private fun zenBoard(size: ZenSize = zenSize, ahead: Int = 0) = Modes.zen(size, prefs.getInt("zen_${size.name}", 0) + ahead)
    private fun strictBoard() = Modes.strict(prefs.getInt("strict", 0))

    private fun timerBoard(tier: Tier = timerTier) = Modes.timer(tier, prefs.getInt("timer_${tier.name}", 0))

    private fun paces(tier: Tier) = Pace.read(prefs.getString("pace_${tier.name}", null))

    private fun runKey() = "timer_run_${Tier.of(level).name}"

    private fun storeCountdown() = prefs.edit().putString(runKey(), "$timerLimit,$timerPenalty").apply()

    /** Sets the time for a new try, from the player's pace of this moment. */
    private fun startCountdown() {
        timerLimit = Countdown.limit(Tier.of(level), paces(Tier.of(level)), board?.count ?: 0)
        timerPenalty = 0
        storeCountdown()
    }

    /** Takes the time of a board in progress from storage, because the pace may have changed since. */
    private fun resumeCountdown() {
        val stored = prefs.getString(runKey(), null)?.split(",")?.mapNotNull { it.toLongOrNull() }
        timerLimit = stored?.getOrNull(0) ?: Countdown.limit(Tier.of(level), paces(Tier.of(level)), difficulty?.arrows ?: 0)
        timerPenalty = stored?.getOrNull(1) ?: 0
    }

    private fun timeUp(now: Long) {
        sfx.lose()
        haptics.wrong()
        state = State.LOST
        stateChangedAt = now
        saveGame()
        announce(overlayLabel())
        post { a11y.contentChanged() } // this runs while drawing
    }

    private fun chooseTier(tier: Tier) {
        timerTier = tier
        prefs.edit().putInt("timer_tier", tier.ordinal).apply()
        loadLevel(timerBoard())
        announce("${tier.label} boards")
    }

    private fun openSetup(s: Setup) {
        setup = s
        loadLevel(setupBoard(s))
        announce("${setupTitle(s)}. ${setupDetail(s)}")
    }

    /** The board that the popup starts. */
    private fun setupBoard(s: Setup) = when (s) {
        Setup.ZEN -> zenBoard()
        Setup.TIMER -> timerBoard()
        Setup.STRICT -> strictBoard()
    }

    private fun setupTitle(s: Setup) = when (s) {
        Setup.ZEN -> "ZEN"
        Setup.TIMER -> "TIMER"
        Setup.STRICT -> "STRICT"
    }

    private fun setupDetail(s: Setup) = when (s) {
        Setup.ZEN -> ZEN_DETAIL
        Setup.TIMER -> TIMER_DETAIL
        Setup.STRICT -> STRICT_DETAIL
    }

    /** The time for the chosen difficulty, once its board is there to count the pieces. */
    private fun timerDetail(): String {
        if (inProgress(timerBoard())) return "Carry on where you left off"
        val pieces = levels.get(timerBoard())?.board?.count ?: return "…"
        val limit = formatTime(Countdown.limit(timerTier, paces(timerTier), pieces))
        return "$limit for $pieces pieces" + if (paces(timerTier).size < Countdown.WINS) "" else "  ·  your pace"
    }

    /** Opens the album, on the page of the picture that was played. */
    private fun openAlbum() {
        if (isPicture) albumPage = picture().group
        setup = null
        state = State.ALBUM
    }

    private fun picture() = Pictures.ALL[Modes.picture(level)]

    private fun turnAlbum(by: Int) {
        albumPage = PictureGroup.entries.getOrNull(albumPage.ordinal + by) ?: return
        sfx.click()
        announce(albumPage.label)
    }

    /** Where the picture at place [i] of an album page is. */
    private fun albumRect(i: Int): RectF {
        val w = shelf.width() / 3f
        val h = min(shelf.height() / 3f, w * 1.3f)
        val x = shelf.left + w * (i % 3)
        val y = shelf.top + h * (i / 3)
        return RectF(x + dp(4f), y + dp(4f), x + w - dp(4f), y + h - dp(4f))
    }

    private fun albumLabel() = "${pictureStars.count { it > 0 }} of ${Pictures.ALL.size} pictures"

    private fun openModes() {
        setup = null
        state = State.MODES
        loadLevel(strictBoard())
        loadLevel(zenBoard())
    }

    private fun chooseSize(size: ZenSize) {
        zenSize = size
        prefs.edit().putInt("zen_size", size.ordinal).apply()
        loadLevel(zenBoard())
        announce("${size.label} boards")
    }

    /** Marks the Zen board on screen as done, so [zenBoard] is another one. */
    private fun zenBoardDone() {
        val key = "zen_${Modes.size(level).name}"
        prefs.edit().putInt(key, prefs.getInt(key, 0) + 1).remove(SAVED_LEVEL + level).apply()
    }

    /** Swaps the Zen board for another one of the same size. */
    private fun newBoard() {
        if ((board?.count ?: 0) == 0) return // about to be cleared
        zenBoardDone()
        startLevel(zenBoard(Modes.size(level)))
        loadLevel(zenBoard(Modes.size(level), ahead = 1))
    }

    private fun openTrophies() {
        trophyYear = Daily.month(Daily.today()).year
        state = State.TROPHIES
    }

    private fun canShowYear(year: Int) = openDays().let { year in Daily.month(it.first).year..Daily.month(it.last).year }

    private fun turnYear(by: Int) {
        if (!canShowYear(trophyYear + by)) return
        trophyYear += by
        sfx.click()
        announce("$trophyYear")
    }

    /** Where [m], from 1 to 12, is on the trophy screen. */
    private fun shelfRect(m: Int): RectF {
        val w = shelf.width() / 3f
        val h = shelf.height() / 4f
        val x = shelf.left + w * ((m - 1) % 3)
        val y = shelf.top + h * ((m - 1) / 3)
        return RectF(x + dp(4f), y + dp(4f), x + w - dp(4f), y + h - dp(4f))
    }

    private fun storeHearts() {
        prefs.edit().putInt("free_hearts", freeHearts.held).putInt("strict_wins", freeHearts.wins)
            .putInt("free_hearts_earned", freeHearts.earned).apply()
    }

    /** True if this attempt can go on with a new life. In Zen, Strict and Timer it can't. */
    private fun canRevive() = !isMode || isPicture

    private fun canUseHeart() = (isLevel || isPicture) && freeHearts.held > 0

    /** Carries on with all hearts, as if there had been no mistake. */
    private fun useFreeHeart() {
        if (!canUseHeart()) return
        freeHearts.use()
        storeHearts()
        carryOn(free = true)
        announce("Free heart used. ${heartsLabel()}. ${freeHearts.held} left.")
    }

    /** Opens the puzzle of [day], or its popup if it was started or cleared before. */
    private fun chooseDay(day: Long) {
        if (dailyLog.done(day) || savedDaily(day) != null) {
            chosenDay = day
            announce(chosenLabel(day))
        } else {
            startLevel(Daily.level(day))
        }
    }

    private fun continueDaily(day: Long) {
        val saved = savedDaily(day)
        if (saved == null) startLevel(Daily.level(day)) else resume(saved, paused = false)
    }

    /** Spends points to carry on from the same board with one heart. */
    private fun buyLife() {
        if (points < Daily.LIFE_PRICE) return
        points -= Daily.LIFE_PRICE
        carryOn()
        announce("New life. ${heartsLabel()}. ${pointsLabel()} left.")
    }

    /** Continues from the same board with one heart, or with all of them after a [free] heart. The win streak goes on. */
    private fun carryOn(free: Boolean = false) {
        boughtLife = !free
        hearts = if (free) Modes.hearts(level) else 1
        if (free) mistakes = 0
        state = State.PLAYING
        if (countsForStreak()) storeStreak()
        saveGame()
        prepareAd()
    }

    /** Gets the ad ready once the next mistake would be the last. */
    private fun prepareAd() {
        if (canRevive() && hearts <= 1 && board != null && (state == State.PLAYING || state == State.LOST)) lifeAd?.prepare()
    }

    private fun watchAd() {
        val ad = lifeAd ?: return
        when (ad.status) {
            LifeAd.Status.LOADING -> return
            LifeAd.Status.UNAVAILABLE -> { ad.prepare(); return }
            LifeAd.Status.READY -> Unit
        }
        watchingAd = true
        ad.show { earned ->
            watchingAd = false
            if (state == State.LOST) {
                if (earned) {
                    carryOn()
                    announce("New life. ${heartsLabel()}.")
                } else {
                    prepareAd()
                }
            }
            onAdChanged()
        }
    }

    /** Gets the ad between games ready during the game before it. */
    private fun prepareBreak() {
        if (adBreak.near) breakAd?.prepareBreak()
    }

    private fun gameFinished() {
        adBreak.gameFinished()
        prefs.edit().putInt("ad_games", adBreak.games).apply()
    }

    /** Leaves the result of a game and does what comes [next], after an ad if one is due. */
    private fun leaveResult(next: () -> Unit) {
        // A lost game only ends here, because a new life would have continued it.
        if (state == State.LOST) gameFinished()
        val ad = breakAd
        val due = if (isZen) adBreak.dueInZen(System.currentTimeMillis()) else adBreak.due
        if (!due || ad == null || !ad.breakReady) { next(); return }
        val from = state
        watchingAd = true
        ad.showBreak { shown ->
            watchingAd = false
            if (shown) {
                adBreak.shown(System.currentTimeMillis())
                prefs.edit().putInt("ad_games", adBreak.games).putLong("ad_shown", adBreak.lastShown).apply()
            }
            if (state == from) next()
            invalidate()
            a11y.contentChanged()
        }
    }

    fun onAdChanged() {
        invalidate()
        a11y.contentChanged()
    }

    /** Only the first clear of a level adds to the win streak, so it can't be raised by replaying easy ones. */
    private fun countsForStreak() = isLevel && stars[level] == 0

    private fun storeStreak() {
        prefs.edit().putInt("win_streak", winStreak.current).putInt("win_best", winStreak.best).apply()
    }

    /** True if leaving this attempt now would end the win streak: after losing a heart, or by skipping the level. */
    private fun streakAtRisk(skipping: Boolean = false) =
        winStreak.current > 0 && countsForStreak() && (skipping || mistakes > 0 || boughtLife || state == State.LOST)

    private fun giveUp(skipping: Boolean = false) {
        if (!streakAtRisk(skipping)) return
        winStreak.ended()
        storeStreak()
    }

    /** Picks up a level that was in progress when the app was closed, paused. */
    private fun restoreGame() {
        val saved = prefs.getString(SAVED_GAME, null)?.let { SavedGame.decode(it, MAX_HEARTS) }
        if (saved != null && saved.level < 0) { // up to 3.5.0 daily puzzles were stored like levels
            val day = Daily.day(saved.level)
            prefs.edit().remove(SAVED_GAME).putString(SAVED_DAILY + day, saved.encode()).apply()
            openCalendar(day)
        } else if (saved != null && (saved.level <= TOTAL || Modes.isMode(saved.level))) {
            resume(saved, paused = true)
        } else if (prefs.contains(OPEN_DAILY)) {
            openCalendar(prefs.getLong(OPEN_DAILY, Daily.today()))
        }
    }

    private fun resume(saved: SavedGame, paused: Boolean) {
        pendingLevel = 0
        chosenDay = null
        setup = null
        confirm = null
        menuOpen = false
        newBest = false
        flyers.clear()
        particles.clear()
        shakeId = -1; flashIds = emptySet()
        level = saved.level
        board = saved.board
        difficulty = saved.difficulty
        hearts = saved.hearts.coerceAtMost(Modes.hearts(level))
        mistakes = Modes.hearts(level) - hearts
        hintsLeft = saved.hintsLeft
        boughtLife = saved.boughtLife
        timed = (isLevel || isTimer) && saved.elapsed != SavedGame.NO_TIME
        clock.reset(saved.elapsed.coerceAtLeast(0))
        if (isTimer) resumeCountdown()
        hintId = saved.hintId
        hintStart = SystemClock.uptimeMillis()
        levelStart = hintStart
        state = State.PLAYING
        this.paused = paused
        prepareAd()
        prepareBreak()
        loadLevel(level) // so Restart is instant
        doLayout()
        camera.reset()
    }

    private fun win(now: Long) {
        gameFinished()
        earnedStars = if (boughtLife) 1 else (MAX_HEARTS - mistakes).coerceIn(1, 3)
        earnedPoints = 0
        pointsWereFull = false
        streakGrew = countsForStreak()
        newTrophy = null
        heartEarned = false
        pictureAdded = false
        if (streakGrew) {
            winStreak.won()
            storeStreak()
        }
        val e = prefs.edit()
        if (isDaily) {
            val day = Daily.day(level)
            val trophy = dailyLog.trophy(Daily.month(day))
            if (!dailyLog.done(day)) {
                earnedPoints = Daily.reward(points)
                pointsWereFull = earnedPoints == 0
                points += earnedPoints
            }
            e.remove(SAVED_DAILY + day).remove(OPEN_DAILY)
            e.putInt("daily_$day", dailyLog.cleared(day, earnedStars, Daily.today()))
            newTrophy = dailyLog.trophy(Daily.month(day)).takeIf { it != trophy }
        } else if (isZen) {
            zenBoardDone()
        } else if (isTimer) {
            val key = "timer_${Tier.of(level).name}"
            e.putInt(key, prefs.getInt(key, 0) + 1).remove(runKey())
        } else if (isPicture) {
            val i = Modes.picture(level)
            pictureAdded = pictureStars[i] == 0
            if (earnedStars > pictureStars[i]) {
                pictureStars[i] = earnedStars
                e.putInt("picture_$i", earnedStars)
            }
        } else if (isStrict) {
            heartEarned = freeHearts.won()
            storeHearts()
            e.putInt("strict", prefs.getInt("strict", 0) + 1)
        } else {
            if (level < TOTAL && level + 1 > unlocked) {
                unlocked = level + 1
                e.putInt("unlocked", unlocked)
            }
            if (earnedStars > stars[level]) {
                stars[level] = earnedStars
                e.putInt("stars_$level", earnedStars)
            }
        }
        val tier = Tier.of(level)
        val time = clock.elapsed
        newBest = isLevel && timed && time > 0 && time < (best(tier) ?: Long.MAX_VALUE)
        if (newBest) e.putLong("best_${tier.name}", time)
        if (timed && time > 0) e.putString("pace_${tier.name}", Pace.add(prefs.getString("pace_${tier.name}", null), time, difficulty?.arrows ?: 1))
        e.remove(SAVED_GAME).remove(SAVED_LEVEL + level)
        e.apply()
        if (isLevel) {
            loadLevel(level + 1)
            selectedLevel = unlocked
        } else if (isMode && nextBoard() > 0) {
            loadLevel(nextBoard())
        }
        sfx.win()
        haptics.win()
        state = State.WON
        stateChangedAt = now
        // celebratory confetti
        val w = width.toFloat()
        repeat(70) {
            val c = theme.arrow(Dir.entries.random(fx))
            particles += Particle(
                w / 2f, height * 0.35f,
                (fx.nextFloat() - 0.5f) * dp(900f), -dp(200f) - fx.nextFloat() * dp(700f),
                c, now, 1400L + fx.nextLong(800L), dp(4f + fx.nextFloat() * 4f)
            )
        }
        announce(overlayLabel())
        // win() runs while drawing, so tell the screen reader afterwards.
        post { a11y.contentChanged() }
    }

    /** The board after the one that was cleared, or 0 if the album is full. */
    private fun nextBoard() = when {
        isZen -> zenBoard(Modes.size(level))
        isStrict -> strictBoard()
        isTimer -> timerBoard(Tier.of(level))
        isPicture -> Pictures.next(Modes.picture(level)) { pictureStars[it] > 0 }.let { if (it < 0) 0 else Modes.pictureBoard(it) }
        else -> min(TOTAL, level + 1)
    }

    private fun skipsLeft() = (MAX_SKIPS - (1 until unlocked).count { stars[it] == 0 }).coerceAtLeast(0)

    /** Only the newest level can be skipped. The others don't block anything. */
    private fun canSkip() = level == unlocked && level < TOTAL && skipsLeft() > 0

    private fun skipLevel() {
        if (!canSkip()) return
        giveUp(skipping = true)
        unlocked = level + 1
        prefs.edit().putInt("unlocked", unlocked).remove(SAVED_LEVEL + level).apply()
        selectedLevel = unlocked
        startLevel(unlocked)
    }

    private fun openLevels() {
        page = (selectedLevel - 1) / PAGE
        state = State.LEVELS
    }

    private fun turnPage(by: Int) {
        val to = (page + by).coerceIn(0, PAGES - 1)
        if (to == page) return
        page = to
        sfx.click()
        announce("Levels ${pageLevels().first} to ${pageLevels().last}")
    }

    private fun pageLevels() = page * PAGE + 1..min(TOTAL, (page + 1) * PAGE)

    /** Where [n] is in the level list. */
    private fun levelRect(n: Int): RectF {
        val i = (n - 1) % PAGE
        val w = pageArea.width() / PAGE_COLS
        val h = pageArea.height() / PAGE_ROWS
        val x = pageArea.left + w * (i % PAGE_COLS)
        val y = pageArea.top + h * (i / PAGE_COLS)
        return RectF(x + dp(3f), y + dp(3f), x + w - dp(3f), y + h - dp(3f))
    }

    /**
     * Personal bests from before 5.0.0 were set on other boards, so they start again. Levels in progress with
     * long arrows can't be continued.
     */
    private fun resetOldBests() {
        if (prefs.getInt("boards", 0) >= BOARDS) return
        val e = prefs.edit().putInt("boards", BOARDS)
        Tier.entries.forEach { e.remove("best_${it.name}").remove("pace_${it.name}") }
        for ((key, value) in prefs.all) {
            val isSave = key == SAVED_GAME || key.startsWith(SAVED_LEVEL) || (key.startsWith(SAVED_DAILY) && value is String)
            if (isSave && value is String && SavedGame.decode(value, MAX_HEARTS) == null) e.remove(key)
        }
        e.apply()
    }

    /** Reads the cleared daily puzzles, stored as daily_<day>. */
    private fun loadDailyLog(): DailyLog {
        // Up to 3.4.0 only the streak was stored. Its days were cleared, so with at least one star.
        val last = prefs.getLong("daily_last", 0L)
        if (last > 0) {
            val e = prefs.edit().remove("daily_last").remove("daily_streak")
            for (day in last - prefs.getInt("daily_streak", 0) + 1..last) {
                if (!prefs.contains("daily_$day")) e.putInt("daily_$day", 1)
            }
            e.apply()
        }
        return DailyLog.read(prefs.all)
    }

    /** The first day in the calendar. Older daily puzzles can't be played. */
    private fun firstDay(today: Long): Long {
        val stored = prefs.getLong("daily_first", -1L).takeIf { it >= 0 }
        val installed = Instant.ofEpochMilli(packageInfo.firstInstallTime).atZone(ZoneId.systemDefault()).toLocalDate().toEpochDay()
        val first = Daily.firstDay(stored, installed, today)
        if (first != stored) prefs.edit().putLong("daily_first", first).apply()
        return first.coerceAtMost(today)
    }

    /** The daily puzzles that can be played: from the month of the install to today. */
    private fun openDays(): LongRange = Daily.today().let { firstDay(it)..it }

    /** Shows the month of [day]. */
    private fun openCalendar(day: Long) {
        month = Daily.month(day)
        chosenDay = null
        askingReminder = false
        confirm = null
        paused = false
        menuOpen = false
        state = State.DAILY
        loadLevel(Daily.level(Daily.today()))
    }

    private fun canShow(m: YearMonth) = openDays().let { m >= Daily.month(it.first) && m <= Daily.month(it.last) }

    private fun turnMonth(by: Long) {
        val to = month.plusMonths(by)
        if (!canShow(to)) return
        month = to
        sfx.click()
        announce(Daily.monthName(to))
    }

    /** Where [day] is in the calendar. */
    private fun dayRect(day: Long): RectF {
        val first = Daily.days(month).first
        val i = (day - first).toInt() + Daily.weekday(first)
        val w = calendarArea.width() / 7f
        val h = calendarArea.height() / 6f
        val x = calendarArea.left + w * (i % 7)
        val y = calendarArea.top + h * (i / 7)
        return RectF(x + dp(3f), y + dp(3f), x + w - dp(3f), y + h - dp(3f))
    }

    private fun toggleZoom() {
        if (camera.zoom > 1f) camera.reset() else camera.zoomBy(2f, playArea.centerX(), playArea.centerY())
        announce(if (camera.zoom > 1f) "Zoomed in" else "Whole board")
    }

    /** Boards with small tiles always show the zoom button. */
    private fun showZoom() = camera.zoom > 1f || (board?.cols ?: 0) >= 10

    private fun arrowAt(x: Float, y: Float): Arrow? =
        board?.get(floor((x - boardLeft) / cell).toInt(), floor((y - boardTop) / cell).toInt())

    private fun tapBoard(x: Float, y: Float, now: Long) {
        val b = board ?: return
        val a = arrowAt(x, y) ?: return
        if (flyers.any { it.arrow === a }) return

        val ahead = b.ahead(a, a.jumps + 1)
        if (ahead.size <= a.jumps) {
            b.remove(a)
            syncClock()
            flyers += Flyer(a, now, jumps = ahead.isNotEmpty())
            burst(boardLeft + cell * (a.x + 0.5f), boardTop + cell * (a.y + 0.5f), pixel(a) ?: theme.arrow(a.dir), now, 10)
            if (hintId == a.id) hintId = -1
            if (shakeId == a.id) shakeId = -1
            if (haptics.enabled) performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
            if (a.plane) sfx.whoosh() else sfx.pop()
            if (b.count > 0) announce("${if (ahead.isEmpty()) "Escaped" else "Jumped and escaped"}. ${arrowsLeft(b)}")
        } else {
            shakeId = a.id; shakeStart = now
            flashIds = ahead.map { it.id }.toSet(); flashStart = now
            if (isZen) { // nothing is lost, so no alarm either
                sfx.click()
                announce("Blocked by ${ahead.joinToString(" and ") { "row ${it.y + 1}, column ${it.x + 1}" }}")
                return
            }
            if (isTimer) {
                timerPenalty += Countdown.PENALTY
                storeCountdown()
                haptics.wrong()
                sfx.blocked()
                announce("Blocked. 2 seconds lost, ${spokenTime(remaining())} left.")
                return
            }
            hearts--
            mistakes++
            haptics.wrong()
            if (hearts > 0) sfx.blocked()
            if (hearts <= 0) {
                sfx.lose()
                state = State.LOST
                stateChangedAt = now
                saveGame()
                // Stored as ended until the player carries on, so closing the app here doesn't save it.
                if (countsForStreak()) prefs.edit().putInt("win_streak", 0).apply()
            }
            prepareAd()
            announce(
                "Blocked by ${ahead.joinToString(" and ") { "row ${it.y + 1}, column ${it.x + 1}" }}. " +
                    if (hearts > 0) heartsLabel() else overlayLabel()
            )
        }
    }

    private fun useHint(now: Long) {
        val b = board ?: return
        if ((hintsLeft <= 0 && !isZen) || hintId >= 0) return
        val free = b.freeArrows().filter { a -> flyers.none { it.arrow === a } }
        if (free.isEmpty()) return
        val hint = free.random(fx)
        hintId = hint.id
        hintStart = now
        if (!isZen) hintsLeft--
        if (camera.zoom > 1f) camera.centerOn(hint.x, hint.y)
        announce("Hint: ${arrowLabel(hint)}")
    }

    private fun burst(cx: Float, cy: Float, color: Int, now: Long, n: Int) {
        repeat(n) {
            val ang = fx.nextFloat() * 2f * PI.toFloat()
            val sp = dp(80f + fx.nextFloat() * 220f)
            particles += Particle(cx, cy, cos(ang) * sp, sin(ang) * sp, color, now, 450L + fx.nextLong(250L), dp(2.5f + fx.nextFloat() * 3f))
        }
    }

    /** Goes one step back. On the home screen that closes the app. */
    fun onBack() {
        pendingLevel = 0
        closeTip()
        when {
            menuOpen -> menuOpen = false
            state == State.MENU -> { onExit?.invoke(); return }
            askingReminder -> askingReminder = false
            chosenDay != null -> chosenDay = null
            state == State.DAILY -> state = calendarFrom
            setup != null -> setup = null
            state == State.TROPHIES || state == State.ALBUM -> openModes()
            state == State.LEVELS || state == State.MODES -> state = State.MENU
            confirm != null -> confirm = null
            paused -> paused = false
            // With no arrows left, the last one is flying off and the level is about to be cleared.
            state == State.PLAYING -> if ((board?.count ?: 0) > 0) { paused = true; announce(overlayLabel()) }
            isDaily -> leaveResult { finishDaily() }
            isPicture -> leaveResult { openAlbum() }
            isMode -> leaveResult { openModes() }
            state == State.LOST && streakAtRisk() -> ask(Confirm.GIVE_UP)
            else -> leaveResult {
                selectedLevel = if (state == State.WON) unlocked else level
                state = State.MENU
            }
        }
        invalidate()
        a11y.contentChanged()
    }

    /**
     * Called when the app goes to the background: pause and store a level in progress. When the app
     * is [closing] it only stores the level, so the pause popup doesn't flash up on the way out.
     */
    fun onHostPause(closing: Boolean) {
        pendingLevel = 0
        if (closing) { saveGame(); return }
        hideGuide()
        confirm = null
        if (state == State.PLAYING && !paused) {
            paused = true
            menuOpen = false
            invalidate()
            a11y.contentChanged()
        }
        saveGame()
    }

    fun release() {
        released = true
        worker.shutdownNow()
        sfx.release()
    }

    private fun toggleMute() {
        sfx.muted = !sfx.muted
        prefs.edit().putBoolean("muted", sfx.muted).apply()
        sfx.click()
    }

    private fun toggleVibration() {
        haptics.enabled = !haptics.enabled
        prefs.edit().putBoolean("vibration", haptics.enabled).apply()
        sfx.click()
        haptics.tick()
    }

    private fun changeTheme() {
        theme = theme.next()
        prefs.edit().putString("theme", theme.name).apply()
        announce("Theme: ${theme.label}")
    }

    private fun ask(c: Confirm) {
        confirm = c
        announce(overlayLabel())
    }

    /**
     * Goes to the main menu, to the calendar from a daily puzzle, or to the modes. The level can be continued from there,
     * except for the replay of a daily puzzle, which starts again.
     */
    private fun leaveLevel() {
        when {
            (board?.count ?: 0) == 0 -> return // the last arrow is flying off, so the level is about to be cleared
            isDaily -> { leaveDaily(); return }
        }
        saveGame(leaving = true)
        confirm = null
        if (isPicture) openAlbum() else if (isMode) openModes() else { selectedLevel = level; state = State.MENU }
        menuOpen = false
        paused = false
    }

    // =====================================================================
    // Input
    // =====================================================================

    private enum class Gesture { NONE, BOARD, PAGES }

    private var gesture = Gesture.NONE
    /** Where each finger went down, by pointer id. */
    private val downs = HashMap<Int, PointF>()
    /** True once this touch is a drag or a pinch, so lifting a finger no longer taps. */
    private var dragging = false
    private var focusX = 0f
    private var focusY = 0f
    /** Average distance of the fingers from their middle, 0 for a single finger. */
    private var span = 0f
    private val touchSlop = ViewConfiguration.get(context).scaledTouchSlop

    /** The arrow being held down, whose path is shown. */
    private var guide: Arrow? = null
    private val showGuide = Runnable {
        val at = downs.values.singleOrNull()
        if (at == null || dragging || gesture != Gesture.BOARD || !boardActive()) return@Runnable
        guide = arrowAt(at.x, at.y) ?: return@Runnable
        haptics.tick()
        invalidate()
    }

    /** True on the small display [r], or just next to it. */
    private fun onDisplay(r: RectF, x: Float, y: Float) =
        x >= r.left - dp(4f) && x < r.right + dp(4f) && y >= r.top - dp(8f) && y <= r.bottom + dp(8f)

    private fun hideGuide() {
        removeCallbacks(showGuide)
        if (guide == null) return
        guide = null
        invalidate()
    }

    private fun boardActive() =
        pendingLevel == 0 && state == State.PLAYING && !paused && confirm == null && !menuOpen

    /**
     * Buttons react as soon as they're touched. On the board and the level list a tap counts when the
     * finger is lifted, because it could also be the start of a drag or a pinch.
     */
    override fun onTouchEvent(e: MotionEvent): Boolean {
        val i = e.actionIndex
        when (e.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                gesture = when {
                    boardActive() && playArea.contains(e.x, e.y) -> Gesture.BOARD
                    pendingLevel == 0 && chosenDay == null && !askingReminder &&
                        (state == State.LEVELS || state == State.DAILY || state == State.TROPHIES || state == State.ALBUM) -> Gesture.PAGES
                    else -> Gesture.NONE
                }
                dragging = false
                downs.clear()
                downs[e.getPointerId(i)] = PointF(e.x, e.y)
                if (gesture == Gesture.NONE) handleTap(e.x, e.y)
                hideGuide()
                if (gesture == Gesture.BOARD) postDelayed(showGuide, HOLD_MS)
            }
            MotionEvent.ACTION_POINTER_DOWN -> {
                removeCallbacks(showGuide)
                downs[e.getPointerId(i)] = PointF(e.getX(i), e.getY(i))
                trackFingers(e)
            }
            MotionEvent.ACTION_MOVE -> {
                if (gesture == Gesture.BOARD && guide == null) dragBoard(e)
            }
            MotionEvent.ACTION_POINTER_UP -> {
                liftFinger(e.getPointerId(i))
                trackFingers(e, lifted = i)
            }
            MotionEvent.ACTION_UP -> {
                performClick()
                if (gesture == Gesture.PAGES && abs(e.x - downX(e)) > dp(48f)) {
                    closeTip()
                    val by = if (e.x < downX(e)) 1 else -1
                    when (state) {
                        State.DAILY -> turnMonth(by.toLong())
                        State.TROPHIES -> turnYear(by)
                        State.ALBUM -> turnAlbum(by)
                        else -> turnPage(by)
                    }
                    invalidate()
                    a11y.contentChanged()
                } else {
                    liftFinger(e.getPointerId(i))
                }
                if (dragging) a11y.contentChanged()
                gesture = Gesture.NONE
            }
            MotionEvent.ACTION_CANCEL -> {
                gesture = Gesture.NONE
                hideGuide()
            }
        }
        return true
    }

    private fun downX(e: MotionEvent) = downs[e.getPointerId(0)]?.x ?: e.x

    private fun liftFinger(id: Int) {
        val at = downs.remove(id) ?: return
        removeCallbacks(showGuide)
        if (guide != null) { // it was held to look, not tapped
            if (downs.isEmpty()) hideGuide()
            return
        }
        val active = if (gesture == Gesture.BOARD) boardActive() && playArea.contains(at.x, at.y) else gesture == Gesture.PAGES
        if (active && !dragging) handleTap(at.x, at.y)
    }

    private fun trackFingers(e: MotionEvent, lifted: Int = -1) {
        val fingers = (0 until e.pointerCount).filter { it != lifted }
        focusX = fingers.map { e.getX(it) }.average().toFloat()
        focusY = fingers.map { e.getY(it) }.average().toFloat()
        span = if (fingers.size < 2) 0f
        else fingers.map { hypot(e.getX(it) - focusX, e.getY(it) - focusY) }.average().toFloat()
    }

    private fun dragBoard(e: MotionEvent) {
        if (!boardActive()) return
        if (!dragging) {
            dragging = (0 until e.pointerCount).any {
                val from = downs[e.getPointerId(it)] ?: return@any false
                val dx = e.getX(it) - from.x
                val dy = e.getY(it) - from.y
                // With the whole board in view there's nothing to drag, so a tap may slide within its tile.
                val limit = if (e.pointerCount == 1 && camera.zoom == 1f) max(touchSlop.toFloat(), cell * 0.6f) else touchSlop.toFloat()
                hypot(dx, dy) > limit
            }
            trackFingers(e)
            return
        }
        val oldX = focusX
        val oldY = focusY
        val oldSpan = span
        trackFingers(e)
        camera.pan(focusX - oldX, focusY - oldY)
        if (oldSpan > 0f && span > 0f) camera.zoomBy(span / oldSpan, focusX, focusY)
        invalidate()
    }

    private fun handleTap(x: Float, y: Float) {
        if (pendingLevel != 0) return // a level is about to start
        val now = SystemClock.uptimeMillis()
        val openTip = tip // tapping it again only closes it
        closeTip()

        when (state) {
            State.MENU -> when {
                menuOpen -> {
                    menuOpen = false
                    when {
                        muteItem.contains(x, y) -> toggleMute()
                        vibrationItem.contains(x, y) -> toggleVibration()
                        // Stays open, to try one theme after another.
                        themeItem.contains(x, y) -> { sfx.click(); changeTheme(); menuOpen = true }
                        reminderItem.contains(x, y) -> { sfx.click(); toggleReminder() }
                        homeHelpItem.contains(x, y) -> { sfx.click(); onHelp?.invoke() }
                        homePrivacyItem.contains(x, y) -> { sfx.click(); onPrivacy?.invoke() }
                    }
                }
                menuBtn.contains(x, y) -> { sfx.click(); menuOpen = true }
                playBtn.contains(x, y) -> { sfx.click(); openLevel(selectedLevel) }
                prevBtn.contains(x, y) && selectedLevel > 1 -> { sfx.click(); selectedLevel-- }
                nextBtn.contains(x, y) && selectedLevel < unlocked -> { sfx.click(); selectedLevel++ }
                dailyBtn.contains(x, y) -> { sfx.click(); calendarFrom = State.MENU; openCalendar(Daily.today()) }
                modesBtn.contains(x, y) -> { sfx.click(); openModes() }
                levelsBtn.contains(x, y) -> { sfx.click(); openLevels() }
                onDisplay(homeWins, x, y) -> toggleTip(Tip.WINS, openTip)
                onDisplay(homePoints, x, y) -> toggleTip(Tip.POINTS, openTip)
            }
            State.LEVELS -> when {
                menuBtn.contains(x, y) -> { sfx.click(); state = State.MENU }
                prevPageBtn.contains(x, y) -> turnPage(-1)
                nextPageBtn.contains(x, y) -> turnPage(1)
                jumpBackBtn.contains(x, y) -> turnPage(-PAGE_JUMP)
                jumpAheadBtn.contains(x, y) -> turnPage(PAGE_JUMP)
                else -> pageLevels().firstOrNull { it <= unlocked && levelRect(it).contains(x, y) }?.let {
                    sfx.click()
                    selectedLevel = it
                    openLevel(it)
                }
            }
            State.MODES -> when {
                setup != null -> setup!!.let { s ->
                    when {
                        overlayBtn.contains(x, y) -> { sfx.click(); openLevel(setupBoard(s)) }
                        overlayMenuBtn.contains(x, y) || !popupRect().contains(x, y) -> { sfx.click(); setup = null }
                        s == Setup.ZEN -> ZenSize.entries.firstOrNull { zenSizes[it.ordinal].contains(x, y) }?.let { sfx.click(); chooseSize(it) }
                        s == Setup.TIMER -> Tier.entries.firstOrNull { timerTiers[it.ordinal].contains(x, y) }?.let { sfx.click(); chooseTier(it) }
                    }
                }
                menuBtn.contains(x, y) -> { sfx.click(); onBack() }
                modeRows[0].contains(x, y) -> { sfx.click(); openAlbum() }
                modeRows[1].contains(x, y) -> { sfx.click(); openSetup(Setup.ZEN) }
                modeRows[2].contains(x, y) -> { sfx.click(); openSetup(Setup.TIMER) }
                modeRows[3].contains(x, y) -> { sfx.click(); openSetup(Setup.STRICT) }
                modeRows[4].contains(x, y) -> { sfx.click(); openTrophies() }
            }
            State.ALBUM -> when {
                menuBtn.contains(x, y) -> { sfx.click(); onBack() }
                prevMonthBtn.contains(x, y) -> turnAlbum(-1)
                nextMonthBtn.contains(x, y) -> turnAlbum(1)
                else -> Pictures.page(albumPage).withIndex().firstOrNull { albumRect(it.index).contains(x, y) }?.let {
                    sfx.click()
                    openLevel(Modes.pictureBoard(it.value))
                }
            }
            State.TROPHIES -> when {
                menuBtn.contains(x, y) -> { sfx.click(); onBack() }
                prevMonthBtn.contains(x, y) -> turnYear(-1)
                nextMonthBtn.contains(x, y) -> turnYear(1)
                else -> (1..12).firstOrNull { shelfRect(it).contains(x, y) && canShow(YearMonth.of(trophyYear, it)) }?.let {
                    sfx.click()
                    calendarFrom = State.TROPHIES
                    openCalendar(YearMonth.of(trophyYear, it).atDay(1).toEpochDay())
                }
            }
            State.DAILY -> when {
                askingReminder -> when {
                    overlayBtn.contains(x, y) -> { sfx.click(); askingReminder = false; onRemind?.invoke() }
                    overlayMenuBtn.contains(x, y) || !popupRect().contains(x, y) -> { sfx.click(); askingReminder = false }
                }
                chosenDay != null -> chosenDay!!.let { day ->
                    val done = dailyLog.done(day)
                    when {
                        overlayBtn.contains(x, y) -> { sfx.click(); if (done) startLevel(Daily.level(day)) else continueDaily(day) }
                        overlayMenuBtn.contains(x, y) -> { sfx.click(); if (done) chosenDay = null else startLevel(Daily.level(day)) }
                        !popupRect().contains(x, y) -> chosenDay = null
                    }
                }
                menuBtn.contains(x, y) -> { sfx.click(); state = calendarFrom }
                onDisplay(calendarPoints, x, y) -> toggleTip(Tip.POINTS, openTip)
                prevMonthBtn.contains(x, y) -> turnMonth(-1)
                nextMonthBtn.contains(x, y) -> turnMonth(1)
                todayBtn.contains(x, y) -> { sfx.click(); chooseDay(Daily.today()) }
                else -> {
                    val open = openDays()
                    Daily.days(month).firstOrNull { it in open && dayRect(it).contains(x, y) }?.let {
                        sfx.click()
                        chooseDay(it)
                    }
                }
            }
            State.PLAYING -> when {
                confirm != null -> when {
                    overlayBtn.contains(x, y) -> { sfx.click(); confirm = null; paused = false }
                    overlayMenuBtn.contains(x, y) -> {
                        sfx.click()
                        when (confirm) {
                            Confirm.RESTART -> { giveUp(); startLevel(level) }
                            else -> skipLevel()
                        }
                    }
                }
                paused -> when {
                    overlayBtn.contains(x, y) -> { sfx.click(); paused = false }
                    overlayMenuBtn.contains(x, y) -> { sfx.click(); leaveLevel() }
                }
                menuOpen -> {
                    menuOpen = false
                    when {
                        muteItem.contains(x, y) -> toggleMute()
                        vibrationItem.contains(x, y) -> toggleVibration()
                        // Stays open, to try one theme after another.
                        themeItem.contains(x, y) -> { sfx.click(); changeTheme(); menuOpen = true }
                        pauseItem.contains(x, y) -> { sfx.click(); paused = true }
                        skipItem.contains(x, y) && canSkip() -> { sfx.click(); ask(Confirm.SKIP) }
                        mainMenuItem.contains(x, y) -> { sfx.click(); leaveLevel() }
                        // Paused, so the timer doesn't run while reading.
                        helpItem.contains(x, y) -> { sfx.click(); paused = true; onHelp?.invoke() }
                        privacyItem.contains(x, y) -> { sfx.click(); paused = true; onPrivacy?.invoke() }
                    }
                }
                menuBtn.contains(x, y) -> { sfx.click(); menuOpen = true }
                showZoom() && zoomBtn.contains(x, y) -> { sfx.click(); toggleZoom() }
                hintBtn.contains(x, y) -> { sfx.click(); useHint(now) }
                pauseBtn.contains(x, y) -> { sfx.click(); if (isZen) newBoard() else paused = true }
                restartBtn.contains(x, y) -> { sfx.click(); ask(Confirm.RESTART) }
                showsGameWins() && gameWins.contains(x, y) -> toggleTip(Tip.WINS, openTip)
                playArea.contains(x, y) -> tapBoard(x, y, now)
            }
            State.WON, State.LOST -> if (now - stateChangedAt > 450 && !watchingAd) {
                when {
                    confirm != null -> when {
                        overlayBtn.contains(x, y) -> { sfx.click(); confirm = null }
                        overlayMenuBtn.contains(x, y) -> { sfx.click(); giveUp(); confirm = null; onBack() }
                    }
                    state == State.LOST && canUseHeart() && heartBtn.contains(x, y) -> { sfx.click(); useFreeHeart() }
                    state == State.LOST && canRevive() && adBtn.contains(x, y) -> { sfx.click(); watchAd() }
                    state == State.LOST && canRevive() && lifeBtn.contains(x, y) -> if (points >= Daily.LIFE_PRICE) { sfx.click(); buyLife() }
                    state == State.WON && isDaily -> when {
                        overlayBtn.contains(x, y) -> { sfx.click(); onBack() }
                        overlayMenuBtn.contains(x, y) -> { sfx.click(); leaveResult { startLevel(level) } }
                    }
                    overlayBtn.contains(x, y) -> {
                        sfx.click()
                        if (state == State.LOST) giveUp()
                        leaveResult {
                            val next = nextBoard()
                            if (state != State.WON) startLevel(level) else if (next > 0) openLevel(next) else openAlbum()
                        }
                    }
                    state == State.LOST && canSkip() -> when {
                        overlaySkipBtn.contains(x, y) -> { sfx.click(); leaveResult { skipLevel() } }
                        overlayMenuHalf.contains(x, y) -> { sfx.click(); onBack() }
                    }
                    overlayMenuBtn.contains(x, y) -> { sfx.click(); onBack() }
                }
            }
        }
        invalidate()
        a11y.contentChanged()
    }

    /** Shows [t], unless it was the one [open] when it was tapped. */
    private fun toggleTip(t: Tip, open: Tip?) {
        sfx.click()
        if (t == open) return
        tip = t
        postDelayed(hideTip, TIP_MS)
        announce(if (t == Tip.WINS) winsLabel() else "${pointsLabel()}. $pointsHelp")
    }

    private fun closeTip() {
        tip = null
        removeCallbacks(hideTip)
    }

    private fun showsGameWins() = isLevel && winStreak.current > 0

    override fun performClick(): Boolean {
        super.performClick()
        return true
    }

    // =====================================================================
    // Accessibility
    // =====================================================================

    override fun getAccessibilityNodeProvider(): AccessibilityNodeProvider = a11y

    override fun dispatchHoverEvent(event: MotionEvent): Boolean =
        a11y.onHover(event) || super.dispatchHoverEvent(event)

    @Suppress("DEPRECATION")
    private fun announce(message: String) = announceForAccessibility(message)

    private fun arrowsLeft(b: Board) = "${b.count} left"

    private fun clearedLabel() = "${stars.count { it > 0 }} of $TOTAL cleared"

    private fun heartsLabel() = if (hearts == 1) "1 heart left" else "$hearts hearts left"

    private fun arrowLabel(a: Arrow) =
        "${a.dir.name.lowercase()} ${if (a.plane) "paper plane" else "arrow"}, row ${a.y + 1}, column ${a.x + 1}"

    private fun statusLabel(): String {
        val b = board ?: return ""
        val lives = if (isZen) "" else if (isTimer) "${spokenTime(remaining())} left on the clock. " else "${heartsLabel()}. "
        return "${levelName()}, ${tierLabel()}. ${arrowsLeft(b)}. $lives" +
            "Board has ${b.rows} rows and ${b.cols} columns. ${spokenTimes()}"
    }

    private fun levelName() = when {
        isDaily -> "Daily puzzle, ${Daily.date(Daily.day(level))}"
        isZen -> "Zen"
        isStrict -> "Strict"
        isTimer -> "Timer"
        // The name stays a surprise until the picture has been cleared.
        isPicture -> if (pictureStars[Modes.picture(level)] > 0) picture().name else "Picture"
        else -> "Level $level"
    }

    /** The difficulty, the page of a picture, or the size in Zen, where nothing is meant to sound hard. */
    private fun tierLabel() = when {
        isZen -> Modes.size(level).label
        isPicture -> picture().group.label
        else -> Tier.of(level).label
    }

    private val reminderQuestion = "Get a notification at 8 PM if" to "the puzzle of the day is still open?"

    private fun heartsHeld() = if (freeHearts.held == 1) "1 free heart" else "${freeHearts.held} free hearts"

    /** How far the next free heart is. */
    private fun strictProgress() = when {
        freeHearts.full && freeHearts.wins == freeHearts.needed -> "Use a free heart to get the next one"
        else -> "${freeHearts.wins} of ${freeHearts.needed} wins for a free heart"
    }

    /** For example "December: 12 of 31  ·  8 more for silver". */
    private fun trophyDetail(m: YearMonth) =
        "${dailyLog.countIn(m)} of ${m.lengthOfMonth()} cleared  ·  ${Trophy.goal(dailyLog.countIn(m), m.lengthOfMonth())}"

    /** The trophies of all months, for example "1 gold  ·  2 bronze". */
    private fun shelfLabel(): String {
        val open = openDays()
        val months = generateSequence(Daily.month(open.first)) { it.plusMonths(1) }.takeWhile { it <= Daily.month(open.last) }
        val won = months.mapNotNull { dailyLog.trophy(it) }.toList()
        val counts = Trophy.entries.reversed().mapNotNull { t -> won.count { it == t }.takeIf { it > 0 }?.let { "$it ${t.label.lowercase()}" } }
        return counts.joinToString("  ·  ").ifEmpty { "Clear 10 daily puzzles in a month" }
    }

    private fun streakLabel(today: Long) = dailyLog.streak(today).let { if (it > 0) "$it-day streak" else "" }

    private fun pointsLabel() = if (points == 1) "1 point" else "$points points" + if (pointsFull()) ", full" else ""

    /** What TalkBack says about the balance. Others tap it to see [drawPointsTip]. */
    private val pointsHelp = "Clear a daily puzzle to earn ${Daily.POINTS}. " +
        "${Daily.LIFE_PRICE} points give a new life. You can hold up to ${Daily.MAX_POINTS}."

    private fun pointsFull() = points >= Daily.MAX_POINTS

    /** For example "Medium · In progress". */
    private fun chosenStatus(day: Long) =
        "${Daily.tier(day).label}  ·  ${if (dailyLog.done(day)) "Cleared" else "In progress"}"

    private fun chosenLabel(day: Long) =
        "${Daily.date(day)}. ${chosenStatus(day)}." + if (dailyLog.done(day)) " ${dailyLog.stars(day)} of 3 stars." else ""

    private fun confirmLines(c: Confirm) = when {
        c == Confirm.SKIP && streakAtRisk(skipping = true) -> "This will end your" to "win streak of ${winStreak.current}."
        (c == Confirm.RESTART || c == Confirm.GIVE_UP) && streakAtRisk() -> "This will end your" to "win streak of ${winStreak.current}."
        c == Confirm.RESTART && isMode -> "Your progress on this board" to c.line2
        else -> c.line1 to c.line2
    }

    /** Below the title when the hearts have run out. */
    private fun lostLines() =
        if (isStrict) "Your wins are safe:" to "${strictProgress()}."
        else if (streakAtRisk()) "Get a new life to keep your" to "win streak of ${winStreak.current}."
        else "Hold an arrow to see its" to "path before you tap it."

    /** The second line of the ad button. */
    private fun adDetail() = when {
        lifeAd?.status == LifeAd.Status.READY -> "1 new life  ·  carry on from here"
        watchingAd || lifeAd?.status == LifeAd.Status.LOADING -> "Loading…"
        else -> "No ad right now  ·  tap to retry"
    }

    private fun wonStreakLabel() = if (streakGrew && winStreak.current > 1) "${winStreak.current} wins in a row" else ""

    private fun winsLabel() = "Win streak ${winStreak.current}, best ${winStreak.best}"

    /** For the top of the level list. */
    private fun levelsDetail() = clearedLabel() + if (winStreak.best > 0) "  ·  best win streak ${winStreak.best}" else ""

    private fun mainMenuLabel() = if (isDaily) "Calendar" else if (isPicture) "Album" else if (isMode) "Modes" else "Main menu"

    /** What a daily puzzle earned, for example "+1 point". */
    private fun earnedLabel() = when {
        earnedPoints > 0 -> "+$earnedPoints ${if (earnedPoints == 1) "point" else "points"}"
        pointsWereFull -> "Points full  ·  use some for a new life"
        else -> "Replay  ·  no points"
    }

    private fun spokenTimes(): String {
        if (!isLevel) return ""
        val time = if (timed) "Time ${spokenTime(clock.elapsed)}." else "Not timed."
        val best = best(Tier.of(level))?.let { "Personal best ${spokenTime(it)}." } ?: "No personal best yet."
        return "$time $best"
    }

    private fun wonTimes() = if (newBest) "New personal best, ${spokenTime(clock.elapsed)}." else spokenTimes()

    private fun overlayLabel() = when {
        state == State.WON && isPicture -> "${picture().name} cleared. $earnedStars of 3 stars. ${albumLabel()}"
        state == State.WON && isTimer -> "Timer board cleared with ${spokenTime(remaining())} left."
        state == State.LOST && isTimer && confirm == null -> "Time's up. ${board?.count ?: 0} pieces left."
        state == State.WON && isMode -> "${wonTitle()} ${levelName()} board cleared. ${if (isStrict) "${strictProgress()}. You have ${heartsHeld()}." else ""}"
        state == State.WON && isDaily ->
            "${newTrophy?.let { "${it.label} trophy! " } ?: ""}${levelName()} cleared. ${streakLabel(Daily.today())}. $earnedStars of 3 stars. ${earnedLabel()}. You have ${pointsLabel()}."
        state == State.WON && level == TOTAL -> "All $TOTAL levels complete. $earnedStars of 3 stars. ${wonTimes()}"
        state == State.WON -> "Level $level cleared. ${wonStreakLabel()} $earnedStars of 3 stars. ${wonTimes()}"
        state == State.LOST && isStrict -> "Board lost. ${lostLines().first} ${lostLines().second}"
        state == State.LOST && confirm == null -> "Out of hearts. ${lostLines().first} ${lostLines().second}"
        confirm != null -> confirm!!.let { "${it.title.lowercase().replaceFirstChar(Char::uppercase)} ${confirmLines(it).first} ${confirmLines(it).second}" }
        else -> "Paused. ${statusLabel()}"
    }

    private fun wonTitle() = when {
        newTrophy != null -> "${newTrophy!!.label.uppercase()} TROPHY!"
        heartEarned -> "FREE HEART!"
        isPicture -> picture().name.uppercase() + "!"
        else -> "CLEARED!"
    }

    /** The version at the bottom of a menu [panel]. */
    private fun versionItem(panel: RectF) = A11yItem(
        VERSION_ID, "Version $versionName", RectF(panel.left, panel.bottom - dp(VERSION_ROW_DP), panel.right, panel.bottom), clickable = false
    )

    /** Everything on the current screen, in reading order. Bounds match the touch targets. */
    private fun a11yItems(): List<A11yItem> {
        val w = width.toFloat()
        if (w <= 0f) return emptyList()
        val items = ArrayList<A11yItem>()

        if (state == State.MENU && menuOpen) {
            items += A11yItem(CLOSE_MENU_ID, "Close menu", menuBtn)
            items += A11yItem(MUTE_ID, if (sfx.muted) "Turn sound on" else "Turn sound off", muteItem)
            items += A11yItem(VIBRATION_ID, if (haptics.enabled) "Turn vibration off" else "Turn vibration on", vibrationItem)
            items += A11yItem(THEME_ID, "Theme: ${theme.label}. Change theme", themeItem)
            items += A11yItem(REMINDER_ID, "Daily puzzle reminder at 8 PM: ${if (reminderOn) "on. Turn off" else "off. Turn on"}", reminderItem)
            items += A11yItem(HELP_ID, "How to play", homeHelpItem)
            items += A11yItem(PRIVACY_ID, "Privacy policy", homePrivacyItem)
            items += versionItem(homeDropdown)
            return items
        }

        if (state == State.MENU) {
            items += A11yItem(MENU_ID, "Menu", menuBtn)
            val tier = Tier.of(selectedLevel)
            val lives = if (tier.hearts == 1) ", one life" else ""
            val stars = stars[selectedLevel]
            items += A11yItem(
                STATUS_ID, "Skedarrow",
                RectF(0f, height * TITLE_Y - dp(40f), w, height * TITLE_Y + dp(40f)), clickable = false
            )
            items += A11yItem(PREV_ID, "Previous level", prevBtn, enabled = selectedLevel > 1)
            items += A11yItem(NEXT_ID, "Next level", nextBtn, enabled = selectedLevel < unlocked)
            val play = if (inProgress(selectedLevel)) "Continue" else if (stars > 0) "Replay" else "Play"
            val best = best(tier)?.let { "${tier.label} personal best ${spokenTime(it)}." } ?: "No ${tier.label} personal best yet."
            items += A11yItem(
                PLAY_ID, "$play level $selectedLevel, ${tier.label}$lives. $stars of 3 stars. $best", playBtn
            )
            items += A11yItem(POINTS_ID, "${pointsLabel()}. $pointsHelp", homePoints)
            items += A11yItem(WINS_ID, winsLabel(), homeWins)
            items += A11yItem(DAILY_ID, "Daily puzzle. ${dailyDetail()}", dailyBtn)
            items += A11yItem(LEVELS_ID, "All levels. ${clearedLabel()}", levelsBtn)
            items += A11yItem(MODES_ID, "Modes. Pictures, Zen, Timer, Strict and Trophies", modesBtn)
            return items
        }

        if (state == State.LEVELS) {
            items += A11yItem(MENU_ID, "Back", menuBtn)
            items += A11yItem(
                STATUS_ID, "Levels ${pageLevels().first} to ${pageLevels().last}. ${levelsDetail()}",
                RectF(menuBtn.right + dp(8f), menuBtn.top, w - dp(8f), menuBtn.bottom), clickable = false
            )
            for (n in pageLevels()) {
                val result = when {
                    n > unlocked -> "locked"
                    inProgress(n) -> "in progress"
                    stars[n] == 0 -> "not cleared"
                    else -> "${stars[n]} of 3 stars"
                }
                items += A11yItem(LEVEL_ID + n, "Level $n, ${Tier.of(n).label}, $result", levelRect(n), enabled = n <= unlocked)
            }
            items += A11yItem(PREV_PAGE_ID, "Previous levels", prevPageBtn, enabled = page > 0)
            items += A11yItem(NEXT_PAGE_ID, "Next levels", nextPageBtn, enabled = page < PAGES - 1)
            items += A11yItem(JUMP_BACK_ID, "Back ${PAGE_JUMP * PAGE} levels", jumpBackBtn, enabled = page > 0)
            items += A11yItem(JUMP_AHEAD_ID, "Ahead ${PAGE_JUMP * PAGE} levels", jumpAheadBtn, enabled = page < PAGES - 1)
            return items
        }

        if (state == State.MODES && setup != null) {
            val s = setup!!
            val info = when (s) {
                Setup.ZEN -> ""
                Setup.TIMER -> timerDetail()
                Setup.STRICT -> "${strictProgress()}. You have ${heartsHeld()}."
            }
            items += A11yItem(
                STATUS_ID, "${setupTitle(s)}. ${setupDetail(s)} $info",
                RectF(w / 2f - dp(150f), height / 2f - dp(140f), w / 2f + dp(150f), height / 2f - dp(56f)), clickable = false
            )
            if (s == Setup.ZEN) for (size in ZenSize.entries) {
                items += A11yItem(SIZE_ID + size.ordinal, size.label + if (size == zenSize) ", chosen" else "", zenSizes[size.ordinal])
            }
            if (s == Setup.TIMER) for (tier in Tier.entries) {
                items += A11yItem(TIER_ID + tier.ordinal, tier.label + if (tier == timerTier) ", chosen" else "", timerTiers[tier.ordinal])
            }
            items += A11yItem(OVERLAY_ID, if (inProgress(setupBoard(s))) "Continue" else "Play", overlayBtn)
            items += A11yItem(OVERLAY_MENU_ID, "Close", overlayMenuBtn)
            return items
        }

        if (state == State.ALBUM) {
            items += A11yItem(MENU_ID, "Back", menuBtn)
            items += A11yItem(
                STATUS_ID, "Pictures, ${albumPage.label}. ${albumLabel()}",
                RectF(menuBtn.right + dp(8f), menuBtn.top, w - dp(8f), menuBtn.bottom), clickable = false
            )
            items += A11yItem(PREV_PAGE_ID, "Previous page", prevMonthBtn, enabled = albumPage.ordinal > 0)
            items += A11yItem(NEXT_PAGE_ID, "Next page", nextMonthBtn, enabled = albumPage.ordinal < PictureGroup.entries.size - 1)
            Pictures.page(albumPage).forEachIndexed { i, n ->
                val label = when {
                    pictureStars[n] > 0 -> "${Pictures.ALL[n].name}, ${pictureStars[n]} of 3 stars"
                    inProgress(Modes.pictureBoard(n)) -> "Picture ${i + 1}, in progress"
                    else -> "Picture ${i + 1}, not cleared"
                }
                items += A11yItem(PICTURE_ID + n, label, albumRect(i))
            }
            return items
        }

        if (state == State.MODES || state == State.TROPHIES) {
            val modes = state == State.MODES
            items += A11yItem(MENU_ID, "Back", menuBtn)
            items += A11yItem(
                STATUS_ID, if (modes) "Modes. You have ${heartsHeld()}." else "Trophies, $trophyYear. ${shelfLabel()}",
                RectF(menuBtn.right + dp(8f), menuBtn.top, w - dp(8f), menuBtn.bottom), clickable = false
            )
            if (modes) {
                items += A11yItem(ALBUM_ID, "Pictures. ${albumLabel()}", modeRows[0])
                items += A11yItem(ZEN_ID, "Zen. $ZEN_DETAIL", modeRows[1])
                items += A11yItem(TIMER_ID, "Timer. $TIMER_DETAIL", modeRows[2])
                items += A11yItem(STRICT_ID, "Strict. $STRICT_DETAIL ${strictProgress()}.", modeRows[3])
                items += A11yItem(TROPHIES_ID, "Trophies. This month: ${trophyDetail(Daily.month(Daily.today()))}", modeRows[4])
                return items
            }
            items += A11yItem(PREV_PAGE_ID, "Previous year", prevMonthBtn, enabled = canShowYear(trophyYear - 1))
            items += A11yItem(NEXT_PAGE_ID, "Next year", nextMonthBtn, enabled = canShowYear(trophyYear + 1))
            for (m in 1..12) {
                val month = YearMonth.of(trophyYear, m)
                if (!canShow(month)) continue
                val won = dailyLog.trophy(month)?.let { "${it.label} trophy" } ?: "no trophy"
                items += A11yItem(MONTH_ID + m, "${Daily.monthName(month)}, $won. ${trophyDetail(month)}", shelfRect(m))
            }
            return items
        }

        if (state == State.DAILY && askingReminder) {
            items += A11yItem(
                STATUS_ID, reminderQuestion.toList().joinToString(" "),
                RectF(w / 2f - dp(150f), height / 2f - dp(140f), w / 2f + dp(150f), height / 2f + dp(60f)), clickable = false
            )
            items += A11yItem(OVERLAY_ID, "Remind me", overlayBtn)
            items += A11yItem(OVERLAY_MENU_ID, "No thanks", overlayMenuBtn)
            return items
        }

        if (state == State.DAILY) {
            chosenDay?.let { day ->
                val done = dailyLog.done(day)
                items += A11yItem(
                    STATUS_ID, chosenLabel(day),
                    RectF(w / 2f - dp(150f), height / 2f - dp(140f), w / 2f + dp(150f), height / 2f + dp(60f)), clickable = false
                )
                items += A11yItem(OVERLAY_ID, if (done) "Replay" else "Continue", overlayBtn)
                items += A11yItem(OVERLAY_MENU_ID, if (done) "Close" else "Restart", overlayMenuBtn)
                return items
            }
            val open = openDays()
            items += A11yItem(POINTS_ID, "${pointsLabel()}. $pointsHelp", calendarPoints)
            items += A11yItem(MENU_ID, "Back", menuBtn)
            items += A11yItem(
                STATUS_ID, "Daily puzzle, ${Daily.monthName(month)}. ${calendarLabel()}. This month: ${trophyDetail(month)}",
                RectF(menuBtn.right + dp(8f), menuBtn.top, w - dp(8f), menuBtn.bottom), clickable = false
            )
            items += A11yItem(PREV_PAGE_ID, "Previous month", prevMonthBtn, enabled = canShow(month.minusMonths(1)))
            items += A11yItem(NEXT_PAGE_ID, "Next month", nextMonthBtn, enabled = canShow(month.plusMonths(1)))
            for (day in Daily.days(month)) {
                if (day !in open) continue
                val today = if (day == open.last) "Today, " else ""
                val result = if (dailyLog.done(day)) "cleared, ${dailyLog.stars(day)} of 3 stars" else if (savedDaily(day) != null) "in progress" else "not cleared"
                items += A11yItem(
                    DAY_ID + Daily.dayOfMonth(day), "$today${Daily.date(day)}, ${Daily.tier(day).label}, $result", dayRect(day)
                )
            }
            items += A11yItem(TODAY_ID, todayLabel(open.last).lowercase().replaceFirstChar(Char::uppercase), todayBtn)
            return items
        }

        if (state != State.PLAYING || paused || confirm != null) {
            items += A11yItem(
                STATUS_ID, overlayLabel(),
                if (state == State.LOST && confirm == null && canRevive())
                    RectF(w / 2f - dp(150f), height / 2f - dp(lostTop()), w / 2f + dp(150f), if (canUseHeart()) heartBtn.top else adBtn.top)
                else RectF(w / 2f - dp(150f), height / 2f - dp(140f), w / 2f + dp(150f), height / 2f + dp(60f)),
                clickable = false
            )
            val main = when {
                confirm == Confirm.GIVE_UP -> "Go back"
                confirm != null -> "Keep playing"
                state == State.WON && isDaily -> "Calendar"
                state == State.WON && isPicture -> if (nextBoard() > 0) "Next picture" else "Album"
                state == State.WON && isMode -> "Next board"
                state == State.WON -> if (level < TOTAL) "Next level" else "Play again"
                state == State.LOST -> "Try again"
                else -> "Resume"
            }
            items += A11yItem(OVERLAY_ID, main, overlayBtn)
            if (state == State.LOST && confirm == null && canRevive()) {
                if (canUseHeart()) items += A11yItem(HEART_ID, "Use a free heart. You have ${freeHearts.held}.", heartBtn)
                items += A11yItem(AD_ID, "Watch an ad. ${adDetail()}", adBtn)
                items += A11yItem(
                    LIFE_ID, "New life for ${Daily.LIFE_PRICE} points. You have $points.", lifeBtn, enabled = points >= Daily.LIFE_PRICE
                )
            }
            if (state == State.LOST && confirm == null && canSkip()) {
                items += A11yItem(SKIP_ID, "Skip level, ${skipsLeft()} left", overlaySkipBtn)
                items += A11yItem(OVERLAY_MENU_ID, "Main menu", overlayMenuHalf)
                return items
            }
            val second = when {
                confirm != null -> confirm!!.action
                state == State.PLAYING -> mainMenuLabel()
                state == State.WON && isDaily -> "Play again"
                else -> mainMenuLabel()
            }
            items += A11yItem(OVERLAY_MENU_ID, second, overlayMenuBtn)
            return items
        }

        if (menuOpen) {
            items += A11yItem(CLOSE_MENU_ID, "Close menu", menuBtn)
            items += A11yItem(MUTE_ID, if (sfx.muted) "Unmute" else "Mute", muteItem)
            items += A11yItem(VIBRATION_ID, if (haptics.enabled) "Turn vibration off" else "Turn vibration on", vibrationItem)
            items += A11yItem(THEME_ID, "Theme: ${theme.label}. Change theme", themeItem)
            items += A11yItem(PAUSE_ID, "Pause", pauseItem)
            items += A11yItem(SKIP_ID, "Skip level, ${skipsLeft()} left", skipItem, enabled = canSkip())
            items += A11yItem(MAIN_MENU_ID, mainMenuLabel(), mainMenuItem)
            items += A11yItem(HELP_ID, "How to play", helpItem)
            items += A11yItem(PRIVACY_ID, "Privacy policy", privacyItem)
            items += versionItem(dropdown)
            return items
        }

        items += A11yItem(MENU_ID, "Menu", menuBtn)
        items += A11yItem(
            STATUS_ID, statusLabel(),
            RectF(menuBtn.right + dp(8f), menuBtn.top, w - dp(8f), menuBtn.bottom), clickable = false
        )
        levelTip()?.let { (first, second) -> items += A11yItem(TIP_ID, "$first $second", tipRect, clickable = false) }
        if (showZoom()) items += A11yItem(ZOOM_ID, if (camera.zoom > 1f) "Show whole board" else "Zoom in", zoomBtn)
        board?.arrows()?.forEach { a ->
            val left = boardLeft + cell * a.x
            val top = boardTop + cell * a.y
            val hint = if (a.id == hintId) ", hint, safe to tap" else ""
            val bounds = RectF(left, top, left + cell, top + cell)
            // When zoomed in, only offer the arrows that can be seen.
            if (playArea.contains(bounds.centerX(), bounds.centerY()) && bounds.intersect(playArea)) {
                items += A11yItem(ARROW_ID + a.id, arrowLabel(a) + hint, bounds)
            }
        }
        items += A11yItem(HINT_ID, if (isZen) "Hint" else "Hint, $hintsLeft left", hintBtn, enabled = hintsLeft > 0 || isZen)
        if (isZen) items += A11yItem(NEW_BOARD_ID, "New board", pauseBtn) else items += A11yItem(PAUSE_BUTTON_ID, "Pause", pauseBtn)
        items += A11yItem(RESTART_ID, if (isMode) "Restart board" else "Restart level", restartBtn)
        if (showsGameWins()) items += A11yItem(WINS_ID, winsLabel(), gameWins)
        return items
    }

    // =====================================================================
    // Rendering
    // =====================================================================

    override fun onDraw(canvas: Canvas) {
        val now = SystemClock.uptimeMillis()
        val dt = if (lastFrame == 0L) 0.016f else ((now - lastFrame).coerceAtMost(50L)) / 1000f
        lastFrame = now

        canvas.drawColor(theme.bg)
        when (state) {
            State.MENU -> drawMenu(canvas, dt)
            State.LEVELS -> drawLevels(canvas)
            State.DAILY -> drawCalendar(canvas)
            State.MODES -> drawModes(canvas)
            State.TROPHIES -> drawTrophies(canvas)
            State.ALBUM -> drawAlbum(canvas)
            else -> drawGame(canvas, now)
        }
        updateAndDrawParticles(canvas, now, dt)

        removeCallbacks(tick)
        if (needsAnimation(now)) {
            postInvalidateOnAnimation()
        } else {
            lastFrame = 0L
            // Nothing is moving, so only redraw when the timer shows a new second.
            if (clock.running) postDelayed(tick, if (isTimer) (remaining() - 1).coerceAtLeast(0) % 1000 + 1 else 1000 - clock.elapsed % 1000)
        }
    }

    private fun needsAnimation(now: Long): Boolean =
        state == State.MENU || flyers.isNotEmpty() || particles.isNotEmpty() || (hintId >= 0 && !paused) ||
            now - shakeStart < 500 || now - flashStart < 700 || now - levelStart < 1500 ||
            now - stateChangedAt < 700

    // ---------------- menu ----------------

    /** The name in two colours on one line: SKED + ARROW. */
    private fun drawTitle(c: Canvas, cx: Float, cy: Float) {
        fitText("SKEDARROW", width - dp(48f))
        val sked = text.measureText("SKED")
        val left = cx - (sked + text.measureText("ARROW")) / 2f
        drawCentered(c, "SKED", left + sked / 2f, cy)
        text.color = theme.goldText
        drawCentered(c, "ARROW", left + sked + text.measureText("ARROW") / 2f, cy)
    }

    private fun drawMenu(c: Canvas, dt: Float) {
        val w = width.toFloat()
        val h = height.toFloat()

        for (d in decos) {
            d.x += d.dir.dx * d.speed * dt
            d.y += d.dir.dy * d.speed * dt
            val m = d.size
            if (d.x < -m) d.x = w + m else if (d.x > w + m) d.x = -m
            if (d.y < -m) d.y = h + m else if (d.y > h + m) d.y = -m
            if (d.plane) drawPlane(c, d.dir, d.x, d.y, d.size, 90) else drawTile(c, d.dir, d.x, d.y, d.size, 40)
        }

        drawMenuButton(c)
        drawPoints(c, homePoints)
        drawWins(c, homeWins)

        text.color = theme.text
        text.textSize = dp(46f)
        drawTitle(c, w / 2f, h * TITLE_Y)

        // level selector
        val selY = prevBtn.centerY()
        text.color = theme.text
        text.textSize = dp(28f)
        val title = "LEVEL $selectedLevel"
        fitText(title, dp(156f))
        drawCentered(c, title, w / 2f, selY)
        drawChevron(c, prevBtn.centerX(), selY, -1, selectedLevel > 1)
        drawChevron(c, nextBtn.centerX(), selY, 1, selectedLevel < unlocked)
        val stars = stars[selectedLevel]
        drawStars(c, w / 2f, selY + dp(36f), dp(9f), stars, 255)
        val tier = Tier.of(selectedLevel)
        val label = (if (tier.hearts == 1) "${tier.label}  ·  1 life" else tier.label) + "  ·  " + bestText(tier)
        text.textSize = dp(13f)
        text.color = tierColor(tier)
        drawCentered(c, label.uppercase(), w / 2f, selY + dp(64f))

        drawButton(c, playBtn, if (inProgress(selectedLevel)) "CONTINUE" else if (stars > 0) "REPLAY" else "PLAY", theme.accent, Theme.GLYPH, dp(24f))
        drawSmallButton(c, dailyBtn, "DAILY PUZZLE", dailyDetail(), if (dailyLog.done(Daily.today())) theme.accentText else theme.muted)
        drawSmallButton(c, levelsBtn, "ALL LEVELS", clearedLabel())
        drawSmallButton(c, modesBtn, "MODES", "Pictures  ·  Zen  ·  Timer  ·  Strict")

        if (menuOpen) {
            drawDropdownPanel(c, homeDropdown)
            drawSoundItem(c, if (sfx.muted) "Sound: Off" else "Sound: On")
            drawVibrationItem(c)
            drawThemeItem(c)
            drawReminderItem(c)
            drawLastItems(c, homeHelpItem, homePrivacyItem, homeDropdown)
        } else when (tip) {
            Tip.WINS -> drawWinsTip(c, homeWins.centerX(), homeWins.bottom + dp(4f))
            Tip.POINTS -> drawPointsTip(c, homePoints)
            null -> Unit
        }
    }

    private fun drawMenuButton(c: Canvas) {
        fill.color = theme.panel
        c.drawRoundRect(menuBtn, dp(14f), dp(14f), fill)
        drawGear(c, menuBtn.centerX(), menuBtn.centerY(), dp(13f))
    }

    /** A settings gear with eight teeth and a hole in the middle. */
    private fun drawGear(c: Canvas, cx: Float, cy: Float, r: Float) {
        val inner = r * 0.74f
        tmpPath.reset()
        for (tooth in 0 until 8) {
            // Each tooth is wider at its base than at its tip.
            for ((offset, radius) in GEAR_TOOTH) {
                val a = (tooth * 45f + offset) * PI.toFloat() / 180f
                val d = if (radius) r else inner
                val x = cx + cos(a) * d
                val y = cy + sin(a) * d
                if (tmpPath.isEmpty) tmpPath.moveTo(x, y) else tmpPath.lineTo(x, y)
            }
        }
        tmpPath.close()
        tmpPath.addCircle(cx, cy, r * 0.36f, Path.Direction.CW)
        tmpPath.fillType = Path.FillType.EVEN_ODD
        fill.color = theme.text
        c.drawPath(tmpPath, fill)
        tmpPath.fillType = Path.FillType.WINDING // the path is shared
    }

    /** The points balance: a gold coin with a star, and the number. */
    private fun drawPoints(c: Canvas, r: RectF) {
        fill.color = theme.panel
        c.drawRoundRect(r, r.height() / 2f, r.height() / 2f, fill)
        drawCoin(c, r.left + dp(18f), r.centerY(), dp(9f))
        val label = if (pointsFull()) "Full" else "$points"
        text.color = if (pointsFull()) theme.goldText else theme.text
        text.textSize = dp(15f)
        fitText(label, r.width() - dp(40f))
        drawCentered(c, label, (r.left + dp(30f) + r.right - dp(8f)) / 2f, r.centerY())
    }

    /** The win streak: a flame, grey without a streak, and the number of levels. */
    private fun drawWins(c: Canvas, r: RectF) {
        fill.color = theme.panel
        c.drawRoundRect(r, r.height() / 2f, r.height() / 2f, fill)
        drawFlame(c, r.left + dp(18f), r.centerY(), dp(9f), winStreak.current > 0)
        text.color = if (winStreak.current > 0) theme.text else theme.muted
        text.textSize = dp(15f)
        fitText("${winStreak.current}", r.width() - dp(40f))
        drawCentered(c, "${winStreak.current}", (r.left + dp(28f) + r.right - dp(8f)) / 2f, r.centerY())
    }

    /** Explains the flame at [x], above [top]. */
    private fun drawWinsTip(c: Canvas, x: Float, top: Float) {
        val n = winStreak.current
        val detail = when (n) {
            0 -> "Clear new levels in a row"
            1 -> "1 new level cleared"
            else -> "$n new levels cleared in a row"
        }
        drawTip(c, x, top, dp(112f), "Win streak", detail)
    }

    /** Explains the points, below the balance in [r]. */
    private fun drawPointsTip(c: Canvas, r: RectF) = drawTip(
        c, r.centerX(), r.bottom + dp(4f), dp(140f), if (pointsFull()) "Points: $points, full" else "Points: $points",
        "Clear a daily puzzle to earn ${Daily.POINTS}",
        "Use ${Daily.LIFE_PRICE} for a new life  ·  hold up to ${Daily.MAX_POINTS}"
    )

    /** A bubble pointing up at [x], [top]. It is twice [half] wide. */
    private fun drawTip(c: Canvas, x: Float, top: Float, half: Float, title: String, vararg lines: String) {
        val cx = x.coerceIn(half + dp(12f), width - half - dp(12f))
        tmpRect.set(cx - half, top + dp(8f), cx + half, top + dp(44f + 20f * lines.size))
        fill.color = theme.text
        c.drawRoundRect(tmpRect, dp(12f), dp(12f), fill)
        tmpPath.reset()
        tmpPath.moveTo(x, top)
        tmpPath.lineTo(x + dp(8f), top + dp(9f))
        tmpPath.lineTo(x - dp(8f), top + dp(9f))
        tmpPath.close()
        c.drawPath(tmpPath, fill)
        text.color = theme.bg
        text.textSize = dp(16f)
        drawCentered(c, title, cx, top + dp(26f))
        lines.forEachIndexed { i, line ->
            text.textSize = dp(13f)
            fitText(line, half * 2f - dp(20f))
            drawCentered(c, line, cx, top + dp(47f + 20f * i))
        }
    }

    private fun drawFlame(c: Canvas, cx: Float, cy: Float, s: Float, lit: Boolean) {
        flame(cx, cy, s)
        fill.color = if (lit) theme.danger else theme.dot
        c.drawPath(tmpPath, fill)
        if (!lit) return
        flame(cx, cy + s * 0.42f, s * 0.52f)
        fill.color = theme.gold
        c.drawPath(tmpPath, fill)
    }

    private fun flame(cx: Float, cy: Float, s: Float) {
        fun x(v: Float) = cx + v * s
        fun y(v: Float) = cy + v * s
        tmpPath.reset()
        tmpPath.moveTo(x(0.05f), y(-1.1f))
        tmpPath.cubicTo(x(0.15f), y(-0.5f), x(0.8f), y(-0.25f), x(0.75f), y(0.35f))
        tmpPath.cubicTo(x(0.7f), y(0.8f), x(0.35f), y(1f), x(0f), y(1f))
        tmpPath.cubicTo(x(-0.35f), y(1f), x(-0.75f), y(0.8f), x(-0.75f), y(0.3f))
        tmpPath.cubicTo(x(-0.75f), y(-0.05f), x(-0.5f), y(-0.2f), x(-0.42f), y(-0.5f))
        tmpPath.cubicTo(x(-0.2f), y(-0.35f), x(-0.05f), y(-0.65f), x(0.05f), y(-1.1f))
        tmpPath.close()
    }

    private fun drawCoin(c: Canvas, cx: Float, cy: Float, r: Float) {
        fill.color = theme.gold
        c.drawCircle(cx, cy, r, fill)
        stroke.color = Theme.GLYPH
        stroke.strokeWidth = r * 0.16f
        stroke.alpha = 90
        c.drawCircle(cx, cy, r * 0.76f, stroke)
        stroke.alpha = 255
        fill.color = Theme.GLYPH
        tmpPath.reset()
        for (i in 0 until 10) {
            val a = (i * 36f - 90f) * PI.toFloat() / 180f
            val d = r * if (i % 2 == 0) 0.56f else 0.25f
            if (i == 0) tmpPath.moveTo(cx + cos(a) * d, cy + sin(a) * d) else tmpPath.lineTo(cx + cos(a) * d, cy + sin(a) * d)
        }
        tmpPath.close()
        c.drawPath(tmpPath, fill)
    }

    /** For example "Medium · 4-day streak". */
    private fun dailyDetail(): String {
        val today = Daily.today()
        val status = if (dailyLog.done(today)) "Done" else Daily.tier(today).label
        return listOf(status, streakLabel(today)).filter { it.isNotEmpty() }.joinToString("  ·  ")
    }

    /** A quieter button with a second line below its label. */
    private fun drawSmallButton(c: Canvas, r: RectF, label: String, detail: String, detailColor: Int = theme.muted) {
        drawButton(c, r, "", theme.panel, theme.text, dp(15f))
        text.color = theme.text
        text.textSize = dp(15f)
        drawCentered(c, label, r.centerX(), r.centerY() - dp(9f))
        text.color = detailColor
        text.textSize = dp(12f)
        fitText(detail, r.width() - dp(20f))
        drawCentered(c, detail, r.centerX(), r.centerY() + dp(11f))
    }

    // ---------------- level list ----------------

    private fun drawLevels(c: Canvas) {
        drawListHeader(c, "ALL LEVELS", levelsDetail())
        for (n in pageLevels()) {
            drawCell(c, levelRect(n), n, Tier.of(n), stars[n], open = n <= unlocked, current = n == unlocked, started = inProgress(n))
        }

        drawChevron(c, prevPageBtn.centerX(), prevPageBtn.centerY(), -1, page > 0)
        drawChevron(c, nextPageBtn.centerX(), nextPageBtn.centerY(), 1, page < PAGES - 1)
        for (dx in floatArrayOf(-5f, 5f)) {
            drawChevron(c, jumpBackBtn.centerX() + dp(dx), jumpBackBtn.centerY(), -1, page > 0)
            drawChevron(c, jumpAheadBtn.centerX() + dp(dx), jumpAheadBtn.centerY(), 1, page < PAGES - 1)
        }
        text.color = theme.text
        text.textSize = dp(18f)
        val range = "${pageLevels().first} – ${pageLevels().last}"
        fitText(range, dp(112f))
        drawCentered(c, range, width / 2f, prevPageBtn.centerY())
    }

    /** Back button, title and a line below it. */
    private fun drawListHeader(c: Canvas, title: String, detail: String) {
        val w = width.toFloat()
        fill.color = theme.panel
        c.drawRoundRect(menuBtn, dp(14f), dp(14f), fill)
        drawChevron(c, menuBtn.centerX(), menuBtn.centerY(), -1, true)
        text.color = theme.text
        text.textSize = dp(24f)
        drawCentered(c, title, w / 2f, menuBtn.centerY() - dp(6f))
        text.color = theme.muted
        text.textSize = dp(13f)
        fitText(detail, w - 2f * menuBtn.right - dp(16f))
        drawCentered(c, detail, w / 2f, menuBtn.centerY() + dp(16f))
    }

    /** A level or a date: its number, difficulty and stars. The [current] one gets an outline. */
    private fun drawCell(
        c: Canvas, r: RectF, number: Int, tier: Tier, stars: Int, open: Boolean, current: Boolean, filled: Boolean = false,
        started: Boolean = false
    ) {
        val alpha = if (open) 255 else 90
        fill.color = theme.panel
        fill.alpha = alpha
        c.drawRoundRect(r, dp(10f), dp(10f), fill)
        if (filled) {
            fill.color = theme.accent
            fill.alpha = 70
            c.drawRoundRect(r, dp(10f), dp(10f), fill)
        }
        fill.color = tierColor(tier)
        fill.alpha = alpha
        c.drawRoundRect(r.left + dp(5f), r.top + dp(8f), r.left + dp(8f), r.bottom - dp(8f), dp(1.5f), dp(1.5f), fill)
        fill.alpha = 255
        text.color = if (open) theme.text else theme.muted
        text.alpha = if (open) 255 else 150
        text.textSize = min(dp(17f), r.height() * 0.42f)
        drawCentered(c, "$number", r.centerX(), r.centerY() - if (open) r.height() * 0.15f else 0f)
        text.alpha = 255
        if (started) { // a pause sign instead of the stars
            fill.color = theme.goldText
            val y = r.centerY() + r.height() * 0.25f
            for (side in intArrayOf(-1, 1)) {
                val x = r.centerX() + side * dp(3f)
                c.drawRoundRect(x - dp(1.5f), y - dp(5f), x + dp(1.5f), y + dp(5f), dp(1f), dp(1f), fill)
            }
        } else if (open) {
            drawStars(c, r.centerX(), r.centerY() + r.height() * 0.25f, min(dp(4.5f), r.height() * 0.1f), stars, 255)
        }
        if (current) {
            stroke.color = theme.accent
            stroke.strokeWidth = dp(2f)
            c.drawRoundRect(r, dp(10f), dp(10f), stroke)
        }
    }

    // ---------------- daily calendar ----------------

    /** For example "12 cleared · 4-day streak". */
    private fun calendarLabel() =
        listOf("${dailyLog.count} cleared", streakLabel(Daily.today())).filter { it.isNotEmpty() }.joinToString("  ·  ")

    /** One month. Cleared days are filled, and only the days since the install can be played. */
    private fun drawCalendar(c: Canvas) {
        val open = openDays()
        drawListHeader(c, "DAILY PUZZLE", calendarLabel())
        drawPoints(c, calendarPoints)

        drawChevron(c, prevMonthBtn.centerX(), prevMonthBtn.centerY(), -1, canShow(month.minusMonths(1)))
        drawChevron(c, nextMonthBtn.centerX(), nextMonthBtn.centerY(), 1, canShow(month.plusMonths(1)))
        text.color = theme.text
        text.textSize = dp(18f)
        drawCentered(c, Daily.monthName(month), width / 2f, prevMonthBtn.centerY() - dp(9f))
        drawGoal(c, month, width / 2f, prevMonthBtn.centerY() + dp(13f), dp(172f))

        text.color = theme.muted
        text.textSize = dp(12f)
        val col = calendarArea.width() / 7f
        WEEKDAYS.forEachIndexed { i, name ->
            drawCentered(c, name, calendarArea.left + col * (i + 0.5f), calendarArea.top - dp(12f))
        }

        for (day in Daily.days(month)) {
            val r = dayRect(day)
            val number = Daily.dayOfMonth(day)
            if (day in open) {
                drawCell(
                    c, r, number, Daily.tier(day), dailyLog.stars(day), open = true, current = day == open.last, filled = dailyLog.done(day),
                    started = savedDaily(day) != null
                )
            } else {
                text.color = theme.muted
                text.alpha = 110
                text.textSize = min(dp(17f), r.height() * 0.42f)
                drawCentered(c, "$number", r.centerX(), r.centerY())
                text.alpha = 255
            }
        }
        val label = when {
            pendingLevel != 0 -> "LOADING…" // Extreme puzzles take a moment to build
            else -> todayLabel(open.last)
        }
        drawButton(c, todayBtn, label, theme.accent, Theme.GLYPH, dp(20f))
        if (tip == Tip.POINTS) drawPointsTip(c, calendarPoints)
        chosenDay?.let { drawChosenDay(c, it) }
        if (askingReminder) drawQuestion(c, "DAILY REMINDER?", reminderQuestion, "REMIND ME", "No thanks", theme.muted)
    }

    /** How far the next trophy of [m] is, with the one it already has in front. */
    private fun drawGoal(c: Canvas, m: YearMonth, cx: Float, cy: Float, width: Float) {
        val won = dailyLog.trophy(m)
        val cleared = dailyLog.countIn(m)
        text.color = if (won != null) theme.goldText else theme.muted
        text.textSize = dp(13f)
        val label = "$cleared of ${m.lengthOfMonth()}  ·  ${Trophy.goal(cleared, m.lengthOfMonth())}"
        val icon = if (won != null) dp(20f) else 0f
        fitText(label, width - icon)
        drawCentered(c, label, cx + icon / 2f, cy)
        if (won != null) drawTrophy(c, cx - text.measureText(label) / 2f - dp(3f), cy, dp(8f), won)
    }

    // ---------------- modes ----------------

    private fun drawModes(c: Canvas) {
        drawListHeader(c, "MODES", "Another way to play")

        drawMode(c, 0, "PICTURES", albumLabel()) { x, y ->
            // The last picture that was cleared, or the first one as a shadow
            val last = pictureStars.indexOfLast { it > 0 }
            tmpRect.set(x - dp(22f), y - dp(24f), x + dp(22f), y + dp(24f))
            drawPicture(c, max(last, 0), tmpRect, shadow = last < 0)
        }
        drawMode(c, 1, "ZEN", ZEN_DETAIL) { x, y ->
            stroke.color = theme.accent
            stroke.strokeWidth = dp(4.5f)
            stroke.strokeCap = Paint.Cap.ROUND
            tmpRect.set(x - dp(15f), y - dp(15f), x + dp(15f), y + dp(15f))
            c.drawArc(tmpRect, -60f, 310f, false, stroke)
        }
        drawMode(c, 2, "TIMER", TIMER_DETAIL) { x, y -> drawClock(c, x, y, dp(15f), theme.text) }
        drawMode(c, 3, "STRICT", strictProgress()) { x, y -> drawHeart(c, x, y, dp(16f), theme.danger) }
        val month = Daily.month(Daily.today())
        drawMode(c, 4, "TROPHIES", trophyDetail(month)) { x, y -> drawTrophy(c, x, y, dp(18f), dailyLog.trophy(month)) }
        setup?.let { drawSetup(c, it) }
    }

    private inline fun drawMode(c: Canvas, i: Int, title: String, detail: String, icon: (Float, Float) -> Unit) {
        val r = modeRows[i]
        fill.color = theme.panel
        c.drawRoundRect(r, dp(16f), dp(16f), fill)
        icon(r.left + dp(38f), r.centerY())
        drawLeft(c, title, r.left + dp(74f), r.centerY() - dp(12f), dp(17f), theme.text)
        drawLeft(c, detail, r.left + dp(74f), r.centerY() + dp(12f), dp(13f), theme.muted, r.width() - dp(74f + 40f))
        drawChevron(c, r.right - dp(24f), r.centerY(), 1, true)
    }

    private fun drawClock(c: Canvas, cx: Float, cy: Float, s: Float, color: Int, alpha: Int = 255) {
        stroke.color = color
        stroke.alpha = alpha
        stroke.strokeWidth = s * 0.2f
        stroke.strokeCap = Paint.Cap.ROUND
        c.drawCircle(cx, cy, s, stroke)
        c.drawLine(cx, cy, cx, cy - s * 0.6f, stroke)
        c.drawLine(cx, cy, cx + s * 0.42f, cy + s * 0.2f, stroke)
        c.drawLine(cx - s * 0.3f, cy - s * 1.35f, cx + s * 0.3f, cy - s * 1.35f, stroke)
        stroke.alpha = 255
    }

    /** The popup of a mode: what it is, a choice of boards, and the way in. */
    private fun drawSetup(c: Canvas, s: Setup) {
        drawPopup(c)
        val w = width.toFloat()
        val h = height.toFloat()
        text.color = theme.text
        text.textSize = dp(28f)
        drawCentered(c, setupTitle(s), w / 2f, h / 2f - dp(106f))
        text.color = theme.muted
        text.textSize = dp(14f)
        fitText(setupDetail(s), dp(276f))
        drawCentered(c, setupDetail(s), w / 2f, h / 2f - dp(75f))
        when (s) {
            Setup.ZEN -> for (size in ZenSize.entries) {
                drawChip(c, zenSizes[size.ordinal], size.label, size == zenSize, "${size.tier.cols} × ${size.tier.rows}")
            }
            Setup.TIMER -> {
                for (tier in Tier.entries) drawChip(c, timerTiers[tier.ordinal], tier.label, tier == timerTier)
                text.color = theme.goldText
                text.textSize = dp(14f)
                fitText(timerDetail(), dp(276f))
                drawCentered(c, timerDetail(), w / 2f, h / 2f + dp(50f))
            }
            Setup.STRICT -> {
                drawPips(c, w / 2f, h / 2f - dp(36f), freeHearts.wins, freeHearts.needed)
                text.color = theme.muted
                text.textSize = dp(14f)
                fitText(strictProgress(), dp(276f))
                drawCentered(c, strictProgress(), w / 2f, h / 2f - dp(10f))
                for (i in 0 until FreeHearts.MAX) {
                    drawHeart(c, w / 2f + dp(30f * (i - 1)), h / 2f + dp(32f), dp(11f), if (i < freeHearts.held) theme.danger else theme.dot)
                }
            }
        }
        drawButton(c, overlayBtn, modeAction(setupBoard(s)), theme.accent, Theme.GLYPH, dp(20f))
        text.color = theme.muted
        text.textSize = dp(16f)
        drawCentered(c, "Close", overlayMenuBtn.centerX(), overlayMenuBtn.centerY())
    }

    private fun drawChip(c: Canvas, r: RectF, label: String, chosen: Boolean, detail: String? = null) {
        fill.color = if (chosen) theme.accent else theme.bg
        fill.alpha = if (chosen) 70 else 255
        c.drawRoundRect(r, dp(10f), dp(10f), fill)
        fill.alpha = 255
        if (chosen) {
            stroke.color = theme.accent
            stroke.strokeWidth = dp(2f)
            c.drawRoundRect(r, dp(10f), dp(10f), stroke)
        }
        text.color = theme.text
        text.textSize = dp(14f)
        fitText(label, r.width() - dp(10f))
        drawCentered(c, label, r.centerX(), r.centerY() - if (detail == null) 0f else dp(8f))
        if (detail == null) return
        text.color = theme.muted
        text.textSize = dp(12f)
        drawCentered(c, detail, r.centerX(), r.centerY() + dp(10f))
    }

    // ---------------- album ----------------

    /** One page of pictures. The ones that aren't cleared yet are shadows. */
    private fun drawAlbum(c: Canvas) {
        drawListHeader(c, "PICTURES", albumLabel())
        drawChevron(c, prevMonthBtn.centerX(), prevMonthBtn.centerY(), -1, albumPage.ordinal > 0)
        drawChevron(c, nextMonthBtn.centerX(), nextMonthBtn.centerY(), 1, albumPage.ordinal < PictureGroup.entries.size - 1)
        val page = Pictures.page(albumPage)
        text.color = theme.text
        text.textSize = dp(18f)
        drawCentered(c, albumPage.label, width / 2f, prevMonthBtn.centerY() - dp(9f))
        text.color = theme.muted
        text.textSize = dp(13f)
        drawCentered(c, "${page.count { pictureStars[it] > 0 }} of ${page.size}", width / 2f, prevMonthBtn.centerY() + dp(13f))
        page.forEachIndexed { i, n ->
            val r = albumRect(i)
            val board = Modes.pictureBoard(n)
            val cleared = pictureStars[n] > 0
            fill.color = theme.panel
            c.drawRoundRect(r, dp(12f), dp(12f), fill)
            tmpRect.set(r.left + dp(10f), r.top + dp(8f), r.right - dp(10f), r.bottom - dp(36f))
            drawPicture(c, n, tmpRect, shadow = !cleared)
            if (!cleared) {
                text.color = theme.text
                text.textSize = dp(26f)
                drawCentered(c, "?", r.centerX(), (r.top + r.bottom - dp(28f)) / 2f)
            }
            text.color = if (cleared) theme.text else theme.muted
            text.textSize = dp(13f)
            val label = when {
                pendingLevel == board -> "Loading…"
                inProgress(board) -> "Continue"
                cleared -> Pictures.ALL[n].name
                else -> "Play"
            }
            fitText(label, r.width() - dp(12f))
            drawCentered(c, label, r.centerX(), r.bottom - dp(if (cleared) 25f else 17f))
            if (cleared) drawStars(c, r.centerX(), r.bottom - dp(10f), dp(4.5f), pictureStars[n], 255)
        }
    }

    /** Draws the picture at place [n] of the album as large as fits in [r], or only its [shadow]. */
    private fun drawPicture(c: Canvas, n: Int, r: RectF, shadow: Boolean = false, alpha: Int = 255) {
        val p = Pictures.ALL[n]
        val bitmap = pictures[n] ?: Bitmap.createBitmap(
            IntArray(p.cols * p.rows) { p.color(it % p.cols, it / p.cols) }, p.cols, p.rows, Bitmap.Config.ARGB_8888
        ).also { pictures[n] = it }
        // Whole screen pixels, so that all squares have the same size.
        val size = max(1f, floor(min(r.width() / p.cols, r.height() / p.rows)))
        val left = floor(r.centerX() - size * p.cols / 2f)
        val top = floor(r.centerY() - size * p.rows / 2f)
        pixels.colorFilter = if (shadow) PorterDuffColorFilter(theme.dot, PorterDuff.Mode.SRC_IN) else null
        pixels.alpha = alpha
        tmpRect.set(left, top, left + size * p.cols, top + size * p.rows)
        c.drawBitmap(bitmap, null, tmpRect, pixels)
    }

    /** The colour of a piece in a picture, or null on other boards, where the theme decides. */
    private fun pixel(a: Arrow): Int? = if (isPicture) picture().color(a.x, a.y) else null

    private fun modeAction(board: Int) = if (pendingLevel == board) "LOADING…" else if (inProgress(board)) "CONTINUE" else "PLAY"

    private fun drawLeft(c: Canvas, s: String, x: Float, cy: Float, size: Float, color: Int, maxWidth: Float = Float.MAX_VALUE) {
        text.color = color
        text.textSize = size
        fitText(s, maxWidth)
        text.textAlign = Paint.Align.LEFT
        c.drawText(s, x, cy - (text.ascent() + text.descent()) / 2f, text)
        text.textAlign = Paint.Align.CENTER
    }

    /** One dot per win that's needed. The [done] ones are filled. */
    private fun drawPips(c: Canvas, cx: Float, cy: Float, done: Int, needed: Int, alpha: Int = 255) {
        for (i in 0 until needed) {
            fill.color = if (i < done) theme.gold else theme.dot
            fill.alpha = alpha
            c.drawCircle(cx + (i - (needed - 1) / 2f) * dp(26f), cy, dp(8f), fill)
        }
        fill.alpha = 255
    }

    /** One year of trophies. A month opens in the calendar. */
    private fun drawTrophies(c: Canvas) {
        drawListHeader(c, "TROPHIES", shelfLabel())
        drawChevron(c, prevMonthBtn.centerX(), prevMonthBtn.centerY(), -1, canShowYear(trophyYear - 1))
        drawChevron(c, nextMonthBtn.centerX(), nextMonthBtn.centerY(), 1, canShowYear(trophyYear + 1))
        text.color = theme.text
        text.textSize = dp(18f)
        drawCentered(c, "$trophyYear", width / 2f, prevMonthBtn.centerY())
        val now = Daily.month(Daily.today())
        for (m in 1..12) {
            val r = shelfRect(m)
            val month = YearMonth.of(trophyYear, m)
            if (!canShow(month)) {
                text.color = theme.muted
                text.alpha = 110
                text.textSize = dp(15f)
                drawCentered(c, MONTHS[m - 1], r.centerX(), r.centerY())
                text.alpha = 255
                continue
            }
            fill.color = theme.panel
            c.drawRoundRect(r, dp(12f), dp(12f), fill)
            if (month == now) {
                stroke.color = theme.accent
                stroke.strokeWidth = dp(2f)
                c.drawRoundRect(r, dp(12f), dp(12f), stroke)
            }
            text.color = theme.text
            text.textSize = dp(15f)
            drawCentered(c, MONTHS[m - 1], r.centerX(), r.top + r.height() * 0.17f)
            drawTrophy(c, r.centerX(), r.centerY(), min(dp(22f), r.height() * 0.2f), dailyLog.trophy(month))
            text.color = theme.muted
            text.textSize = dp(13f)
            drawCentered(c, "${dailyLog.countIn(month)} of ${month.lengthOfMonth()}", r.centerX(), r.bottom - r.height() * 0.16f)
        }
    }

    /** A cup on a foot, grey without a [trophy]. It is about twice [s] tall. */
    private fun drawTrophy(c: Canvas, cx: Float, cy: Float, s: Float, trophy: Trophy?, alpha: Int = 255) {
        val color = trophy?.let { TROPHY_COLORS[it.ordinal] } ?: theme.dot
        stroke.color = color
        stroke.alpha = alpha
        stroke.strokeWidth = s * 0.2f
        for (side in intArrayOf(-1, 1)) {
            tmpRect.set(cx + side * s * 0.62f - s * 0.34f, cy - s * 0.75f, cx + side * s * 0.62f + s * 0.34f, cy - s * 0.05f)
            c.drawOval(tmpRect, stroke)
        }
        stroke.alpha = 255
        fill.color = color
        fill.alpha = alpha
        tmpPath.reset()
        tmpPath.moveTo(cx - s * 0.68f, cy - s)
        tmpPath.lineTo(cx + s * 0.68f, cy - s)
        tmpPath.cubicTo(cx + s * 0.66f, cy + s * 0.1f, cx + s * 0.4f, cy + s * 0.25f, cx + s * 0.13f, cy + s * 0.32f)
        tmpPath.lineTo(cx + s * 0.13f, cy + s * 0.66f)
        tmpPath.lineTo(cx + s * 0.5f, cy + s * 0.66f)
        tmpPath.lineTo(cx + s * 0.5f, cy + s)
        tmpPath.lineTo(cx - s * 0.5f, cy + s)
        tmpPath.lineTo(cx - s * 0.5f, cy + s * 0.66f)
        tmpPath.lineTo(cx - s * 0.13f, cy + s * 0.66f)
        tmpPath.lineTo(cx - s * 0.13f, cy + s * 0.32f)
        tmpPath.cubicTo(cx - s * 0.4f, cy + s * 0.25f, cx - s * 0.66f, cy + s * 0.1f, cx - s * 0.68f, cy - s)
        tmpPath.close()
        c.drawPath(tmpPath, fill)
        fill.alpha = 255
    }

    private fun todayLabel(today: Long) = when {
        dailyLog.done(today) -> "REPLAY TODAY"
        savedDaily(today) != null -> "CONTINUE TODAY"
        else -> "PLAY TODAY"
    }

    /** A started puzzle can be continued or restarted, a cleared one replayed. */
    private fun drawChosenDay(c: Canvas, day: Long) {
        drawPopup(c)
        val w = width.toFloat()
        val h = height.toFloat()
        val done = dailyLog.done(day)
        text.color = theme.text
        text.textSize = dp(30f)
        drawCentered(c, Daily.date(day).uppercase(), w / 2f, h / 2f - dp(92f))
        text.color = tierColor(Daily.tier(day))
        text.textSize = dp(16f)
        drawCentered(c, chosenStatus(day), w / 2f, h / 2f - dp(56f))
        if (done) {
            drawStars(c, w / 2f, h / 2f, dp(22f), dailyLog.stars(day), 255)
        } else {
            fill.color = theme.accent
            for (side in intArrayOf(-1, 1)) {
                val x = w / 2f + side * dp(11f)
                c.drawRoundRect(x - dp(6f), h / 2f - dp(24f), x + dp(6f), h / 2f + dp(24f), dp(3f), dp(3f), fill)
            }
        }
        val label = if (pendingLevel != 0) "LOADING…" else if (done) "REPLAY" else "CONTINUE"
        drawButton(c, overlayBtn, label, theme.accent, Theme.GLYPH, dp(20f))
        text.color = theme.muted
        text.textSize = dp(16f)
        drawCentered(c, if (done) "Close" else "Restart", overlayMenuBtn.centerX(), overlayMenuBtn.centerY())
    }

    private fun tierColor(tier: Tier) = theme.tiers[tier.ordinal]

    /** Shrinks the current text size if [s] would be wider than [maxWidth]. */
    private fun fitText(s: String, maxWidth: Float) {
        val width = text.measureText(s)
        if (width > maxWidth) text.textSize *= maxWidth / width
    }

    private fun drawChevron(c: Canvas, cx: Float, cy: Float, side: Int, enabled: Boolean) {
        stroke.color = if (enabled) theme.text else theme.dot
        stroke.strokeWidth = dp(4f)
        stroke.strokeCap = Paint.Cap.ROUND
        stroke.strokeJoin = Paint.Join.ROUND
        val s = dp(10f)
        tmpPath.reset()
        tmpPath.moveTo(cx - side * s * 0.5f, cy - s)
        tmpPath.lineTo(cx + side * s * 0.5f, cy)
        tmpPath.lineTo(cx - side * s * 0.5f, cy + s)
        c.drawPath(tmpPath, stroke)
    }

    // ---------------- game ----------------

    private fun drawGame(c: Canvas, now: Long) {
        val b = board ?: return
        val w = width.toFloat()

        // HUD
        drawMenuButton(c)

        text.color = theme.text
        text.textSize = dp(24f)
        val tier = Tier.of(level)
        // Room between the menu button and the hearts, centred.
        val slots = if (isZen || isTimer) 0 else Modes.hearts(level)
        val hudWidth = 2f * min(w / 2f - menuBtn.right, w / 2f - dp(42f) - (slots - 1) * dp(30f)) - dp(12f)
        val title = if (isDaily) "DAILY · ${Daily.date(Daily.day(level)).uppercase()}" else levelName().uppercase()
        fitText(title, hudWidth)
        drawCentered(c, title, w / 2f, menuBtn.centerY() - dp(6f))
        text.color = theme.muted
        text.textSize = dp(13f)
        // Draw "N left · " in grey and the difficulty in its own colour, centred together.
        val sub = "${arrowsLeft(b)}  ·  "
        val full = sub + tierLabel()
        fitText(full, hudWidth)
        val startX = w / 2f - text.measureText(full) / 2f
        text.textAlign = Paint.Align.LEFT
        val baseY = menuBtn.centerY() + dp(16f) - (text.ascent() + text.descent()) / 2f
        c.drawText(sub, startX, baseY, text)
        text.color = if (isPicture) theme.accentText else tierColor(tier)
        c.drawText(tierLabel(), startX + text.measureText(sub), baseY, text)
        text.textAlign = Paint.Align.CENTER

        for (i in 0 until slots) {
            val hx = w - dp(28f) - (slots - 1 - i) * dp(30f)
            val lostRecently = i == hearts && now - flashStart < 500
            val s = dp(12f) * (if (lostRecently) 1f + 0.4f * sin((now - flashStart) / 500f * PI.toFloat()) else 1f)
            drawHeart(c, hx, menuBtn.centerY(), s, if (i < hearts) theme.danger else theme.dot)
        }

        // Timer on the left of the centre, personal best for this difficulty on the right. Only levels have them.
        if (isTimer) drawCountdown(c, now)
        if (isStrict) drawPips(c, w / 2f, menuBtn.bottom + dp(24f), freeHearts.wins, freeHearts.needed)
        if (isLevel) {
            val timerY = menuBtn.bottom + dp(24f)
            text.textSize = dp(18f)
            val textDy = (text.ascent() + text.descent()) / 2f
            text.color = theme.text
            text.textAlign = Paint.Align.RIGHT
            c.drawText(timeText(), w / 2f - dp(14f), timerY - textDy, text)
            text.color = theme.goldText
            text.textAlign = Paint.Align.LEFT
            c.drawText(bestText(tier), w / 2f + dp(14f), timerY - textDy, text)
            text.textAlign = Paint.Align.CENTER
            fill.color = theme.dot
            c.drawCircle(w / 2f, timerY, dp(2.5f), fill)
            if (showsGameWins()) { // below the hearts
                text.color = theme.text
                text.textSize = dp(16f)
                text.textAlign = Paint.Align.RIGHT
                val wins = "${winStreak.current}"
                c.drawText(wins, w - dp(18f), timerY - (text.ascent() + text.descent()) / 2f, text)
                drawFlame(c, w - dp(18f + 12f) - text.measureText(wins), timerY, dp(8f), true)
                text.textAlign = Paint.Align.CENTER
            }
        }

        if (showZoom()) drawZoomButton(c)

        val levelTip = levelTip()
        if (levelTip != null && state == State.PLAYING) {
            text.color = theme.text
            text.textSize = dp(16f)
            fitText(levelTip.first, tipRect.width())
            drawCentered(c, levelTip.first, w / 2f, tipRect.top + dp(14f))
            text.color = theme.muted
            text.textSize = dp(14f)
            fitText(levelTip.second, tipRect.width())
            drawCentered(c, levelTip.second, w / 2f, tipRect.top + dp(37f))
        }

        // Board panel with a dot at each cell. A zoomed board stays inside its area.
        val zoomed = camera.zoom > 1f
        if (zoomed) {
            c.save()
            c.clipRect(playArea)
        }
        boardRect.set(
            boardLeft - dp(10f), boardTop - dp(10f),
            boardLeft + cell * b.cols + dp(10f), boardTop + cell * b.rows + dp(10f)
        )
        fill.color = theme.panel
        c.drawRoundRect(boardRect, dp(18f), dp(18f), fill)
        if (isPicture) drawFaintPicture(c)
        fill.color = theme.dot
        if (!isPicture) for (y in 0 until b.rows) for (x in 0 until b.cols) {
            c.drawCircle(boardLeft + cell * (x + 0.5f), boardTop + cell * (y + 0.5f), cell * 0.06f, fill)
        }

        // Arrows still on the board. Hidden while the clock is stopped, so pausing gives no extra time to think.
        val hidden = state == State.PLAYING && (paused || confirm != null)
        val arrows = if (hidden) emptyList() else b.arrows()
        for (a in arrows) {
            // pop-in
            val appearT = ((now - levelStart - (a.x + a.y) * 28L) / 320f).coerceIn(0f, 1f)
            if (appearT <= 0f) continue
            drawPiece(c, a, bump(a, now), easeOutBack(appearT))
        }
        // Outlines go on top of all arrows.
        for (a in arrows) {
            if (a.id in flashIds) {
                val t = (now - flashStart) / 650f
                if (t < 1f) {
                    stroke.color = theme.danger
                    stroke.alpha = ((1f - t) * 255).toInt()
                    stroke.strokeWidth = dp(4f)
                    drawOutline(c, a, bump(a, now), 0.46f + 0.06f * t)
                    stroke.alpha = 255
                } else flashIds = emptySet()
            }
            if (a.id == hintId) {
                val p = 0.5f + 0.5f * sin((now - hintStart) / 180f)
                stroke.color = theme.text
                stroke.alpha = (120 + 135 * p).toInt()
                stroke.strokeWidth = dp(3f)
                drawOutline(c, a, bump(a, now), 0.47f + 0.04f * p)
                stroke.alpha = 255
            }
        }

        guide?.let { if (!hidden) drawGuide(c, it) }

        // Flying arrows
        val it = flyers.iterator()
        while (it.hasNext()) {
            val f = it.next()
            val t = (now - f.start) / 1000f
            val a = f.arrow
            // Planes take off more slowly, so a jump can be seen.
            val v0 = cell * if (a.plane) 5f else 7f
            val acc = cell * if (a.plane) 32f else 70f
            val dist = v0 * t + 0.5f * acc * t * t
            val x = boardLeft + cell * (a.x + 0.5f) + a.dir.dx * dist
            val y = boardTop + cell * (a.y + 0.5f) + a.dir.dy * dist
            if (x < -cell || x > width + cell || y < -cell || y > height + cell) {
                it.remove()
                continue
            }
            if (a.plane) {
                drawStreaks(c, a, x, y, dist)
                drawPiece(c, a, dist, lift = (t * 7f).coerceAtMost(1f) * if (f.jumps) 1f else 0.4f)
                continue
            }
            // trail
            for (k in 3 downTo 1) {
                val tk = (t - k * 0.018f).coerceAtLeast(0f)
                drawPiece(c, a, v0 * tk + 0.5f * acc * tk * tk, 1f - k * 0.08f, 70 - k * 18)
            }
            drawPiece(c, a, dist)
        }

        if (zoomed) c.restore()

        // Bottom buttons
        drawButton(c, hintBtn, if (isZen) "HINT" else "HINT  $hintsLeft", if (hintsLeft > 0 || isZen) theme.gold else theme.dot, Theme.GLYPH, dp(18f))
        drawButton(c, pauseBtn, if (isZen) "NEW" else "PAUSE", theme.panel, theme.text, dp(18f))
        drawButton(c, restartBtn, "RESTART", theme.panel, theme.text, dp(18f))
        if (tip == Tip.WINS && boardActive()) drawWinsTip(c, w - dp(34f), gameWins.bottom - dp(6f))

        if (state == State.PLAYING && b.count == 0 && flyers.isEmpty()) win(now)
        if (isTimer && clock.running && remaining() == 0L) timeUp(now)

        val asking = confirm
        if (asking != null) drawConfirm(c, asking)
        else if (state == State.WON || state == State.LOST) drawOverlay(c, now)
        else if (state == State.PLAYING && paused) drawPaused(c)
        if (state == State.PLAYING && menuOpen) drawDropdown(c)
    }

    /** The time left, and what a wrong tap has just cost. */
    private fun drawCountdown(c: Canvas, now: Long) {
        val y = menuBtn.bottom + dp(24f)
        text.color = if (remaining() <= HURRY_MS) theme.danger else theme.text
        text.textSize = dp(24f)
        drawCentered(c, remainingText(), width / 2f, y)
        val t = (now - flashStart) / 700f
        if (timerPenalty == 0L || t >= 1f) return
        val x = width / 2f + text.measureText(remainingText()) / 2f + dp(30f)
        text.color = theme.danger
        text.alpha = ((1f - t) * 255).toInt()
        text.textSize = dp(17f)
        drawCentered(c, "−2 s", x, y - dp(8f) * t)
        text.alpha = 255
    }

    /** The picture behind its pieces, so that it's still there when they have left. */
    private fun drawFaintPicture(c: Canvas) {
        val p = picture()
        for (y in 0 until p.rows) for (x in 0 until p.cols) {
            val color = p.color(x, y)
            if (color == 0) continue
            val cx = boardLeft + cell * (x + 0.5f)
            val cy = boardTop + cell * (y + 0.5f)
            tmpRect.set(cx - cell * 0.46f, cy - cell * 0.46f, cx + cell * 0.46f, cy + cell * 0.46f)
            // The first layer keeps white pixels visible on a white panel.
            fill.color = theme.dot
            fill.alpha = 150
            c.drawRoundRect(tmpRect, cell * 0.14f, cell * 0.14f, fill)
            fill.color = color
            fill.alpha = 75
            c.drawRoundRect(tmpRect, cell * 0.14f, cell * 0.14f, fill)
        }
        fill.alpha = 255
    }

    /** The path of [a] to the edge of the board. Whether something is in the way is for the player to see. */
    private fun drawGuide(c: Canvas, a: Arrow) {
        val cx = boardLeft + cell * (a.x + 0.5f)
        val cy = boardTop + cell * (a.y + 0.5f)
        val fromX = cx + a.dir.dx * cell * 0.46f
        val fromY = cy + a.dir.dy * cell * 0.46f
        val toX = if (a.dir.dx == 0) cx else if (a.dir.dx > 0) boardRect.right else boardRect.left
        val toY = if (a.dir.dy == 0) cy else if (a.dir.dy > 0) boardRect.bottom else boardRect.top
        stroke.strokeCap = Paint.Cap.ROUND
        // An outline in the background colour keeps the line visible on every tile.
        for (outline in booleanArrayOf(true, false)) {
            stroke.color = if (outline) theme.bg else theme.text
            stroke.strokeWidth = cell * 0.09f + if (outline) dp(3f) else 0f
            c.drawLine(fromX, fromY, toX, toY, stroke)
            drawOutline(c, a, 0f, 0.46f)
        }
    }

    /** A magnifier with a plus, or a minus when zoomed in. */
    private fun drawZoomButton(c: Canvas) {
        fill.color = theme.panel
        c.drawRoundRect(zoomBtn, dp(12f), dp(12f), fill)
        stroke.color = theme.text
        stroke.strokeWidth = dp(2.2f)
        stroke.strokeCap = Paint.Cap.ROUND
        val x = zoomBtn.centerX() - dp(2f)
        val y = zoomBtn.centerY() - dp(2f)
        c.drawCircle(x, y, dp(8f), stroke)
        c.drawLine(x + dp(6f), y + dp(6f), x + dp(11f), y + dp(11f), stroke)
        c.drawLine(x - dp(3.5f), y, x + dp(3.5f), y, stroke)
        if (camera.zoom == 1f) c.drawLine(x, y - dp(3.5f), x, y + dp(3.5f), stroke)
    }

    /** Dims the screen and draws an empty menu panel. */
    private fun drawDropdownPanel(c: Canvas, panel: RectF) {
        fill.color = Color.BLACK
        fill.alpha = 90
        c.drawRect(0f, 0f, width.toFloat(), height.toFloat(), fill)
        fill.alpha = 255
        // shadow + panel
        fill.color = shade(theme.bg, 0.6f)
        tmpRect.set(panel.left, panel.top + dp(5f), panel.right, panel.bottom + dp(5f))
        c.drawRoundRect(tmpRect, dp(16f), dp(16f), fill)
        fill.color = theme.panel
        c.drawRoundRect(panel, dp(16f), dp(16f), fill)
        stroke.color = theme.dot
        stroke.strokeWidth = dp(1.5f)
        c.drawRoundRect(panel, dp(16f), dp(16f), stroke)
    }

    private fun drawSoundItem(c: Canvas, label: String) =
        drawMenuItem(c, muteItem, label) { cx, cy -> drawSpeaker(c, cx, cy, !sfx.muted) }

    private fun drawVibrationItem(c: Canvas) =
        drawMenuItem(c, vibrationItem, if (haptics.enabled) "Vibration: On" else "Vibration: Off") { cx, cy ->
            drawVibration(c, cx, cy, haptics.enabled)
        }

    /** The four tile colours of the theme and its name. */
    private fun drawThemeItem(c: Canvas) = drawMenuItem(c, themeItem, "Theme: ${theme.label}") { cx, cy ->
        Dir.entries.forEachIndexed { i, dir ->
            fill.color = theme.arrow(dir)
            c.drawCircle(cx + dp(if (i % 2 == 0) -5f else 5f), cy + dp(if (i < 2) -5f else 5f), dp(4.2f), fill)
        }
    }

    private fun drawReminderItem(c: Canvas) = drawMenuItem(c, reminderItem, if (reminderOn) "Reminder: 8 PM" else "Reminder: Off") { cx, cy ->
        // A bell, crossed out when the reminder is off
        stroke.color = theme.text
        stroke.strokeWidth = dp(2.2f)
        stroke.strokeCap = Paint.Cap.ROUND
        stroke.strokeJoin = Paint.Join.ROUND
        tmpPath.reset()
        tmpPath.moveTo(cx - dp(8f), cy + dp(5f))
        tmpPath.quadTo(cx - dp(5.5f), cy + dp(2f), cx - dp(5.5f), cy - dp(2f))
        tmpPath.cubicTo(cx - dp(5.5f), cy - dp(11f), cx + dp(5.5f), cy - dp(11f), cx + dp(5.5f), cy - dp(2f))
        tmpPath.quadTo(cx + dp(5.5f), cy + dp(2f), cx + dp(8f), cy + dp(5f))
        tmpPath.close()
        c.drawPath(tmpPath, stroke)
        c.drawLine(cx - dp(2f), cy + dp(9f), cx + dp(2f), cy + dp(9f), stroke)
        if (!reminderOn) {
            stroke.color = theme.danger
            c.drawLine(cx - dp(10f), cy - dp(10f), cx + dp(10f), cy + dp(10f), stroke)
        }
    }

    private fun drawDropdown(c: Canvas) {
        drawDropdownPanel(c, dropdown)

        drawSoundItem(c, if (sfx.muted) "Unmute" else "Mute")
        drawVibrationItem(c)
        drawThemeItem(c)
        drawMenuItem(c, pauseItem, "Pause") { cx, cy ->
            fill.color = theme.text
            c.drawRoundRect(cx - dp(7f), cy - dp(8f), cx - dp(2.5f), cy + dp(8f), dp(1.5f), dp(1.5f), fill)
            c.drawRoundRect(cx + dp(2.5f), cy - dp(8f), cx + dp(7f), cy + dp(8f), dp(1.5f), dp(1.5f), fill)
        }
        val skippable = canSkip()
        drawMenuItem(c, skipItem, if (level == unlocked) "Skip (${skipsLeft()} left)" else "Skip", if (skippable) theme.text else theme.muted) { cx, cy ->
            fill.color = if (skippable) theme.text else theme.muted
            for (dx in floatArrayOf(-8f, 0f)) {
                tmpPath.reset()
                tmpPath.moveTo(cx + dp(dx), cy - dp(7f)); tmpPath.lineTo(cx + dp(dx + 8f), cy); tmpPath.lineTo(cx + dp(dx), cy + dp(7f))
                tmpPath.close()
                c.drawPath(tmpPath, fill)
            }
            c.drawRect(cx + dp(8f), cy - dp(7f), cx + dp(10.5f), cy + dp(7f), fill)
        }
        drawMenuItem(c, mainMenuItem, mainMenuLabel()) { cx, cy ->
            stroke.color = theme.text
            stroke.strokeWidth = dp(2.5f)
            stroke.strokeCap = Paint.Cap.ROUND
            stroke.strokeJoin = Paint.Join.ROUND
            tmpPath.reset()
            tmpPath.moveTo(cx - dp(10f), cy); tmpPath.lineTo(cx, cy - dp(9f)); tmpPath.lineTo(cx + dp(10f), cy)
            tmpPath.moveTo(cx - dp(7f), cy - dp(1f)); tmpPath.lineTo(cx - dp(7f), cy + dp(9f))
            tmpPath.lineTo(cx + dp(7f), cy + dp(9f)); tmpPath.lineTo(cx + dp(7f), cy - dp(1f))
            c.drawPath(tmpPath, stroke)
        }
        drawLastItems(c, helpItem, privacyItem, dropdown)
    }

    /** The last rows of both menus. */
    private fun drawLastItems(c: Canvas, help: RectF, privacy: RectF, panel: RectF) {
        stroke.color = theme.dot
        stroke.strokeWidth = dp(1f)
        c.drawLine(help.left + dp(16f), help.top, help.right - dp(16f), help.top, stroke)
        drawMenuItem(c, help, "How to play") { cx, cy ->
            stroke.color = theme.text
            stroke.strokeWidth = dp(2.2f)
            c.drawCircle(cx, cy, dp(9.5f), stroke)
            text.color = theme.text
            text.textSize = dp(14f)
            drawCentered(c, "?", cx, cy)
        }
        drawMenuItem(c, privacy, "Privacy policy") { cx, cy ->
            // A shield with a tick
            stroke.color = theme.text
            stroke.strokeWidth = dp(2.2f)
            stroke.strokeCap = Paint.Cap.ROUND
            stroke.strokeJoin = Paint.Join.ROUND
            tmpPath.reset()
            tmpPath.moveTo(cx, cy - dp(10f)); tmpPath.lineTo(cx + dp(8f), cy - dp(7f)); tmpPath.lineTo(cx + dp(8f), cy)
            tmpPath.quadTo(cx + dp(7f), cy + dp(7f), cx, cy + dp(10f))
            tmpPath.quadTo(cx - dp(7f), cy + dp(7f), cx - dp(8f), cy)
            tmpPath.lineTo(cx - dp(8f), cy - dp(7f)); tmpPath.close()
            tmpPath.moveTo(cx - dp(3.5f), cy); tmpPath.lineTo(cx - dp(0.8f), cy + dp(2.8f)); tmpPath.lineTo(cx + dp(3.8f), cy - dp(2.8f))
            c.drawPath(tmpPath, stroke)
        }
        text.color = theme.muted
        text.textSize = dp(12f)
        drawCentered(c, "Version $versionName", panel.centerX(), panel.bottom - dp(VERSION_ROW_DP / 2f + 1f))
    }

    private inline fun drawMenuItem(c: Canvas, r: RectF, label: String, color: Int = theme.text, icon: (Float, Float) -> Unit) {
        icon(r.left + dp(30f), r.centerY())
        text.color = color
        text.textSize = dp(16f)
        fitText(label, r.width() - dp(54f + 10f))
        text.textAlign = Paint.Align.LEFT
        c.drawText(label, r.left + dp(54f), r.centerY() - (text.ascent() + text.descent()) / 2f, text)
        text.textAlign = Paint.Align.CENTER
    }

    private fun drawSpeaker(c: Canvas, cx: Float, cy: Float, on: Boolean) {
        fill.color = theme.text
        tmpPath.reset()
        tmpPath.moveTo(cx - dp(10f), cy - dp(4f)); tmpPath.lineTo(cx - dp(5f), cy - dp(4f))
        tmpPath.lineTo(cx + dp(1f), cy - dp(9f)); tmpPath.lineTo(cx + dp(1f), cy + dp(9f))
        tmpPath.lineTo(cx - dp(5f), cy + dp(4f)); tmpPath.lineTo(cx - dp(10f), cy + dp(4f)); tmpPath.close()
        c.drawPath(tmpPath, fill)
        stroke.strokeWidth = dp(2.2f)
        stroke.strokeCap = Paint.Cap.ROUND
        if (on) {
            stroke.color = theme.text
            tmpRect.set(cx - dp(4f), cy - dp(6f), cx + dp(8f), cy + dp(6f))
            c.drawArc(tmpRect, -50f, 100f, false, stroke)
            tmpRect.set(cx - dp(7f), cy - dp(11f), cx + dp(13f), cy + dp(11f))
            c.drawArc(tmpRect, -50f, 100f, false, stroke)
        } else {
            stroke.color = theme.danger
            c.drawLine(cx + dp(5f), cy - dp(5f), cx + dp(13f), cy + dp(5f), stroke)
            c.drawLine(cx + dp(13f), cy - dp(5f), cx + dp(5f), cy + dp(5f), stroke)
        }
    }

    /** A phone with waves on both sides, or crossed out when vibration is off. */
    private fun drawVibration(c: Canvas, cx: Float, cy: Float, on: Boolean) {
        stroke.color = theme.text
        stroke.strokeWidth = dp(2.2f)
        stroke.strokeCap = Paint.Cap.ROUND
        c.drawRoundRect(cx - dp(5f), cy - dp(9f), cx + dp(5f), cy + dp(9f), dp(2f), dp(2f), stroke)
        if (on) {
            for (side in intArrayOf(-1, 1)) {
                c.drawLine(cx + side * dp(9f), cy - dp(5f), cx + side * dp(9f), cy + dp(5f), stroke)
                c.drawLine(cx + side * dp(13f), cy - dp(2.5f), cx + side * dp(13f), cy + dp(2.5f), stroke)
            }
        } else {
            stroke.color = theme.danger
            c.drawLine(cx - dp(11f), cy - dp(10f), cx + dp(11f), cy + dp(10f), stroke)
        }
    }

    private fun popupRect() = RectF(width / 2f - dp(150f), height / 2f - dp(140f), width / 2f + dp(150f), height / 2f + dp(208f))

    /** Dims the game and draws an empty popup panel. */
    private fun drawPopup(c: Canvas) {
        val w = width.toFloat()
        val h = height.toFloat()
        fill.color = Color.BLACK
        fill.alpha = 190
        c.drawRect(0f, 0f, w, h, fill)
        fill.alpha = 255
        tmpRect.set(w / 2f - dp(150f), h / 2f - dp(140f), w / 2f + dp(150f), h / 2f + dp(208f))
        fill.color = theme.panel
        c.drawRoundRect(tmpRect, dp(24f), dp(24f), fill)
    }

    /** The big button is the safe choice, so a stray tap doesn't lose anything. */
    private fun drawConfirm(c: Canvas, confirm: Confirm) = drawQuestion(
        c, if (confirm == Confirm.RESTART && isMode) "RESTART BOARD?" else confirm.title, confirmLines(confirm),
        if (confirm == Confirm.GIVE_UP) "GO BACK" else "KEEP PLAYING", confirm.action, theme.danger
    )

    private fun drawQuestion(c: Canvas, title: String, lines: Pair<String, String>, main: String, second: String, secondColor: Int) {
        drawPopup(c)
        val w = width.toFloat()
        val h = height.toFloat()
        text.color = theme.text
        text.textSize = dp(26f)
        drawCentered(c, title, w / 2f, h / 2f - dp(84f))
        text.color = theme.muted
        text.textSize = dp(16f)
        drawCentered(c, lines.first, w / 2f, h / 2f - dp(24f))
        drawCentered(c, lines.second, w / 2f, h / 2f)
        drawButton(c, overlayBtn, main, theme.accent, Theme.GLYPH, dp(20f))
        text.color = secondColor
        text.textSize = dp(17f)
        drawCentered(c, second, overlayMenuBtn.centerX(), overlayMenuBtn.centerY())
    }

    private fun drawPaused(c: Canvas) {
        drawPopup(c)
        val w = width.toFloat()
        val h = height.toFloat()

        // big pause glyph
        fill.color = theme.accent
        val gy = h / 2f - dp(10f)
        c.drawRoundRect(w / 2f - dp(22f), gy - dp(28f), w / 2f - dp(7f), gy + dp(28f), dp(4f), dp(4f), fill)
        c.drawRoundRect(w / 2f + dp(7f), gy - dp(28f), w / 2f + dp(22f), gy + dp(28f), dp(4f), dp(4f), fill)

        text.color = theme.text
        text.textSize = dp(30f)
        drawCentered(c, "PAUSED", w / 2f, h / 2f - dp(92f))
        text.textSize = dp(16f)
        text.color = theme.muted
        if (isTimer) drawCentered(c, "${remainingText()} left", w / 2f, h / 2f + dp(44f))
        if (isLevel) drawCentered(c, "${timeText()}  ·  ${bestText(Tier.of(level))}", w / 2f, h / 2f + dp(44f))
        drawButton(c, overlayBtn, "RESUME", theme.accent, Theme.GLYPH, dp(20f))
        text.color = theme.muted
        text.textSize = dp(16f)
        drawCentered(c, mainMenuLabel(), overlayMenuBtn.centerX(), overlayMenuBtn.centerY())
    }

    /** How far the popup reaches above the middle of the screen when the hearts have run out, in dp. */
    private fun lostTop() = if (!canRevive()) 140f else if (canUseHeart()) 264f else 200f

    private fun drawOverlay(c: Canvas, now: Long) {
        val t = ((now - stateChangedAt - 150) / 350f).coerceIn(0f, 1f)
        if (t <= 0f) return
        val w = width.toFloat()
        val h = height.toFloat()

        fill.color = Color.BLACK
        fill.alpha = (170 * t).toInt()
        c.drawRect(0f, 0f, w, h, fill)
        fill.alpha = 255

        val lift = (1f - easeOutBack(t)) * dp(40f)
        c.save()
        c.translate(0f, lift)
        val alpha = (255 * t).toInt()

        tmpRect.set(w / 2f - dp(150f), h / 2f - dp(if (state == State.LOST) lostTop() else if (isPicture) 262f else if (newTrophy != null) 206f else 140f), w / 2f + dp(150f), h / 2f + dp(208f))
        fill.color = theme.panel
        fill.alpha = alpha
        c.drawRoundRect(tmpRect, dp(24f), dp(24f), fill)
        fill.alpha = 255

        text.textSize = dp(30f)
        text.alpha = alpha
        if (state == State.WON) {
            text.color = theme.goldText; text.alpha = alpha
            newTrophy?.let { drawTrophy(c, w / 2f, h / 2f - dp(152f), dp(30f), it, alpha) }
            fitText(wonTitle(), dp(270f))
            drawCentered(c, wonTitle(), w / 2f, h / 2f - dp(if (isPicture) 230f else 92f))
            if (isPicture) {
                tmpRect.set(w / 2f - dp(110f), h / 2f - dp(204f), w / 2f + dp(110f), h / 2f - dp(44f))
                drawPicture(c, Modes.picture(level), tmpRect, alpha = alpha)
            }
            text.color = theme.muted; text.alpha = alpha; text.textSize = dp(15f)
            drawCentered(
                c, when {
                    newTrophy != null -> Daily.month(Daily.day(level)).let { "${dailyLog.countIn(it)} puzzles in ${Daily.monthName(it)}" }
                    isPicture -> ""
                    isTimer -> "Timer  ·  ${Tier.of(level).label}"
                    isZen -> "Zen  ·  ${Modes.size(level).label}"
                    heartEarned -> "Use it when you run out in a level"
                    isStrict -> "Strict  ·  without a mistake"
                    isDaily -> listOf("${Daily.date(Daily.day(level))} puzzle", streakLabel(Daily.today())).filter { it.isNotEmpty() }.joinToString("  ·  ")
                    level < TOTAL && wonStreakLabel().isNotEmpty() -> "Level $level complete  ·  ${wonStreakLabel()}"
                    level < TOTAL -> "Level $level complete"
                    else -> "All $TOTAL levels complete"
                },
                w / 2f, h / 2f - dp(58f)
            )
            when {
                isTimer -> drawClock(c, w / 2f, h / 2f - dp(2f), dp(24f), theme.accent, alpha)
                isZen -> drawTick(c, w / 2f, h / 2f, dp(26f), alpha)
                heartEarned -> drawHeart(c, w / 2f, h / 2f - dp(6f), dp(26f), theme.danger, alpha)
                isStrict -> drawPips(c, w / 2f, h / 2f - dp(8f), freeHearts.wins, freeHearts.needed, alpha)
                else -> drawStars(c, w / 2f, h / 2f - dp(8f), dp(22f), earnedStars, alpha)
            }
            text.color = if (newBest || earnedPoints > 0) theme.goldText else theme.muted; text.alpha = alpha; text.textSize = dp(16f)
            val times = if (isDaily) earnedLabel() + when {
                earnedPoints == 0 -> ""
                pointsFull() -> "  ·  $points, full"
                else -> "  ·  you have $points"
            }
            else if (isZen) ""
            else if (isTimer) "${remainingText()} left"
            else if (isPicture) (if (pictureAdded) "New in your album  ·  " else "") + albumLabel()
            else if (isStrict) if (heartEarned) "You have ${heartsHeld()}" else strictProgress()
            else if (newBest) "NEW PERSONAL BEST  ${timeText(tenths = true)}"
            else "${timeText(tenths = true)}  ·  ${bestText(Tier.of(level))}"
            fitText(times, dp(276f))
            drawCentered(c, times, w / 2f, h / 2f + dp(42f))
        } else if (isTimer) {
            text.color = theme.danger; text.alpha = alpha
            drawCentered(c, "TIME'S UP", w / 2f, h / 2f - dp(92f))
            drawClock(c, w / 2f, h / 2f - dp(26f), dp(24f), theme.danger, alpha)
            text.color = theme.muted; text.alpha = alpha; text.textSize = dp(15f)
            val left = board?.count ?: 0
            drawCentered(c, if (left == 1) "Only 1 piece left" else "$left pieces left", w / 2f, h / 2f + dp(32f))
        } else if (isStrict) {
            text.color = theme.danger; text.alpha = alpha
            drawCentered(c, "BOARD LOST", w / 2f, h / 2f - dp(92f))
            text.color = theme.muted; text.alpha = alpha; text.textSize = dp(15f)
            drawCentered(c, lostLines().first, w / 2f, h / 2f - dp(54f))
            drawPips(c, w / 2f, h / 2f - dp(16f), freeHearts.wins, freeHearts.needed, alpha)
            fitText(strictProgress(), dp(270f))
            drawCentered(c, strictProgress(), w / 2f, h / 2f + dp(20f))
        } else {
            val up = dp(lostTop() - 200f)
            text.color = theme.danger; text.alpha = alpha
            drawCentered(c, "OUT OF HEARTS", w / 2f, h / 2f - dp(158f) - up)
            text.color = theme.muted; text.alpha = alpha; text.textSize = dp(15f)
            drawCentered(c, lostLines().first, w / 2f, h / 2f - dp(122f) - up)
            drawCentered(c, lostLines().second, w / 2f, h / 2f - dp(101f) - up)
            if (canUseHeart()) drawOffer(c, heartBtn, "USE A FREE HEART  (${freeHearts.held})", "All hearts back  ·  3 stars possible", true, alpha)
            drawOffer(c, adBtn, "WATCH AN AD", adDetail(), !watchingAd && lifeAd?.status == LifeAd.Status.READY, alpha)
            // Greyed out without enough points, so players can see what points are for.
            drawOffer(c, lifeBtn, "USE POINTS", "${Daily.LIFE_PRICE} for a new life  ·  you have $points", points >= Daily.LIFE_PRICE, alpha)
        }
        text.alpha = 255

        drawButton(c, overlayBtn, when {
            state == State.LOST -> "TRY AGAIN"
            isDaily -> "DONE"
            isPicture -> if (nextBoard() > 0) "NEXT PICTURE" else "ALBUM"
            isMode -> "NEXT BOARD"
            level < TOTAL -> "NEXT LEVEL"
            else -> "PLAY AGAIN"
        }, theme.accent, Theme.GLYPH, dp(20f), alpha)
        text.color = theme.muted; text.textSize = dp(16f); text.alpha = alpha
        if (state == State.LOST && canSkip()) {
            drawCentered(c, "Skip (${skipsLeft()} left)", overlaySkipBtn.centerX(), overlaySkipBtn.centerY())
            drawCentered(c, "Menu", overlayMenuHalf.centerX(), overlayMenuHalf.centerY())
        } else {
            val label = if (isMode) mainMenuLabel() else if (!isDaily) "Menu" else if (state == State.WON) "Play again" else "Calendar"
            drawCentered(c, label, overlayMenuBtn.centerX(), overlayMenuBtn.centerY())
        }
        text.alpha = 255
        c.restore()
    }

    /** A way to get a new life, greyed out if it isn't [available]. */
    private fun drawOffer(c: Canvas, r: RectF, title: String, detail: String, available: Boolean, alpha: Int) {
        drawButton(c, r, "", if (available) theme.gold else theme.dot, Theme.GLYPH, dp(18f), alpha)
        text.color = if (available) Theme.GLYPH else theme.text; text.alpha = alpha
        text.textSize = dp(18f)
        drawCentered(c, title, r.centerX(), r.centerY() - dp(9f))
        text.textSize = dp(13f)
        fitText(detail, r.width() - dp(24f))
        drawCentered(c, detail, r.centerX(), r.centerY() + dp(12f))
        text.alpha = 255
    }

    private fun updateAndDrawParticles(c: Canvas, now: Long, dt: Float) {
        val it = particles.iterator()
        while (it.hasNext()) {
            val p = it.next()
            val age = (now - p.born).toFloat() / p.life
            if (age >= 1f) { it.remove(); continue }
            p.vy += dp(900f) * dt
            p.x += p.vx * dt
            p.y += p.vy * dt
            p.vx *= 0.98f
            fill.color = p.color
            fill.alpha = ((1f - age) * 255).toInt()
            c.drawCircle(p.x, p.y, p.size * (1f - age * 0.5f), fill)
        }
        fill.alpha = 255
    }

    // ---------------- primitives ----------------

    /** How far a blocked arrow moves toward its blocker when it's tapped, in pixels. */
    private fun bump(a: Arrow, now: Long): Float {
        if (a.id != shakeId) return 0f
        val t = (now - shakeStart) / 380f
        if (t < 1f) return abs(sin(t * 2f * PI.toFloat())) * cell * 0.18f * (1f - t)
        shakeId = -1
        return 0f
    }

    /** A square around [a] after it has moved [by] pixels, at [reach] cells from its middle. */
    private fun drawOutline(c: Canvas, a: Arrow, by: Float, reach: Float) {
        val cx = boardLeft + cell * (a.x + 0.5f) + a.dir.dx * by
        val cy = boardTop + cell * (a.y + 0.5f) + a.dir.dy * by
        val r = cell * reach
        tmpRect.set(cx - r, cy - r, cx + r, cy + r)
        c.drawRoundRect(tmpRect, cell * 0.16f, cell * 0.16f, stroke)
    }

    /** Draws [a] after it has moved [by] pixels. [lift] is how high a plane is, from 0 to 1. */
    private fun drawPiece(c: Canvas, a: Arrow, by: Float, scale: Float = 1f, alpha: Int = 255, lift: Float = 0f) {
        val cx = boardLeft + cell * (a.x + 0.5f) + a.dir.dx * by
        val cy = boardTop + cell * (a.y + 0.5f) + a.dir.dy * by
        if (a.plane) drawPlane(c, a.dir, cx, cy, cell * scale, alpha, lift, pixel(a) ?: theme.arrow(a.dir))
        else drawTile(c, a.dir, cx, cy, cell * scale, alpha, pixel(a) ?: theme.block(a.dir))
    }

    /** A block with an arrow on it. */
    private fun drawTile(c: Canvas, dir: Dir, cx: Float, cy: Float, size: Float, alpha: Int, base: Int = theme.block(dir)) {
        val half = size * 0.42f
        val r = size * 0.16f
        // 3D lip
        fill.color = shade(base, 0.68f)
        fill.alpha = alpha
        tmpRect.set(cx - half, cy - half + size * 0.06f, cx + half, cy + half + size * 0.06f)
        c.drawRoundRect(tmpRect, r, r, fill)
        // face
        fill.color = base
        fill.alpha = alpha
        tmpRect.set(cx - half, cy - half, cx + half, cy + half)
        c.drawRoundRect(tmpRect, r, r, fill)
        fill.alpha = 255
        c.save()
        c.translate(cx, cy)
        c.rotate(dir.angle)
        c.scale(size / 100f, size / 100f)
        drawShape(c, arrowPath, Theme.GLYPH, alpha)
        c.restore()
    }

    /** A paper plane. The light comes from the top left, and [lift] makes it bigger and moves its shadow away. */
    private fun drawPlane(c: Canvas, dir: Dir, cx: Float, cy: Float, size: Float, alpha: Int, lift: Float = 0f, base: Int = theme.arrow(dir)) {
        val scale = size / 100f * (1f + 0.45f * lift)
        c.save()
        c.translate(cx + size * 0.2f * lift, cy + size * (0.07f + 0.4f * lift))
        c.rotate(dir.angle)
        c.scale(scale, scale)
        drawShape(c, planePath, Color.BLACK, alpha * 3 / 10)
        c.restore()

        c.save()
        c.translate(cx, cy)
        c.rotate(dir.angle)
        c.scale(scale, scale)
        // The left wing is the one on the left of a plane flying up.
        val leftIsLit = dir == Dir.UP || dir == Dir.RIGHT
        val lit = lighten(base, 0.36f)
        val dark = shade(base, 0.82f)
        drawShape(c, leftWing, if (leftIsLit) lit else dark, alpha)
        drawShape(c, rightWing, if (leftIsLit) dark else lit, alpha)
        drawShape(c, planeFold, shade(base, 0.5f), alpha)
        c.restore()
    }

    private fun drawShape(c: Canvas, shape: Path, color: Int, alpha: Int) {
        glyph.color = color
        glyph.alpha = alpha
        c.drawPath(shape, glyph)
    }

    /** Three lines behind a plane at ([x], [y]) that has flown [dist] pixels. */
    private fun drawStreaks(c: Canvas, a: Arrow, x: Float, y: Float, dist: Float) {
        stroke.color = pixel(a) ?: theme.arrow(a.dir)
        stroke.alpha = 110
        stroke.strokeWidth = cell * 0.09f
        stroke.strokeCap = Paint.Cap.ROUND
        for (side in -1..1) {
            val length = min(dist, cell * if (side == 0) 2.4f else 1.5f)
            val sx = x - a.dir.dx * cell * 0.5f - a.dir.dy * side * cell * 0.26f
            val sy = y - a.dir.dy * cell * 0.5f + a.dir.dx * side * cell * 0.26f
            c.drawLine(sx, sy, sx - a.dir.dx * length, sy - a.dir.dy * length, stroke)
        }
        stroke.alpha = 255
    }

    private fun drawButton(c: Canvas, r: RectF, label: String, bg: Int, fg: Int, size: Float, alpha: Int = 255) {
        fill.color = shade(bg, 0.7f)
        fill.alpha = alpha
        tmpRect.set(r.left, r.top + dp(4f), r.right, r.bottom + dp(4f))
        c.drawRoundRect(tmpRect, r.height() / 2f, r.height() / 2f, fill)
        fill.color = bg
        fill.alpha = alpha
        c.drawRoundRect(r, r.height() / 2f, r.height() / 2f, fill)
        fill.alpha = 255
        text.color = fg
        text.alpha = alpha
        text.textSize = size
        fitText(label, r.width() - dp(20f))
        drawCentered(c, label, r.centerX(), r.centerY())
        text.alpha = 255
    }

    private fun drawCentered(c: Canvas, s: String, x: Float, y: Float) {
        c.drawText(s, x, y - (text.ascent() + text.descent()) / 2f, text)
    }

    private fun drawTick(c: Canvas, cx: Float, cy: Float, s: Float, alpha: Int) {
        stroke.color = theme.accent
        stroke.alpha = alpha
        stroke.strokeWidth = s * 0.3f
        stroke.strokeCap = Paint.Cap.ROUND
        stroke.strokeJoin = Paint.Join.ROUND
        tmpPath.reset()
        tmpPath.moveTo(cx - s * 0.8f, cy)
        tmpPath.lineTo(cx - s * 0.2f, cy + s * 0.6f)
        tmpPath.lineTo(cx + s * 0.9f, cy - s * 0.6f)
        c.drawPath(tmpPath, stroke)
        stroke.alpha = 255
    }

    private fun drawHeart(c: Canvas, cx: Float, cy: Float, s: Float, color: Int, alpha: Int = 255) {
        tmpPath.reset()
        tmpPath.moveTo(cx, cy + s * 0.85f)
        tmpPath.cubicTo(cx - s * 1.5f, cy - s * 0.1f, cx - s * 0.85f, cy - s * 1.25f, cx, cy - s * 0.45f)
        tmpPath.cubicTo(cx + s * 0.85f, cy - s * 1.25f, cx + s * 1.5f, cy - s * 0.1f, cx, cy + s * 0.85f)
        tmpPath.close()
        fill.color = color
        fill.alpha = alpha
        c.drawPath(tmpPath, fill)
        fill.alpha = 255
    }

    private fun drawStars(c: Canvas, cx: Float, cy: Float, r: Float, filled: Int, alpha: Int) {
        for (i in 0 until 3) {
            val x = cx + (i - 1) * r * 2.6f
            val y = cy - (if (i == 1) r * 0.35f else 0f)
            tmpPath.reset()
            for (k in 0 until 10) {
                val rad = if (k % 2 == 0) r else r * 0.45f
                val ang = (-PI / 2 + k * PI / 5).toFloat()
                val px = x + cos(ang) * rad
                val py = y + sin(ang) * rad
                if (k == 0) tmpPath.moveTo(px, py) else tmpPath.lineTo(px, py)
            }
            tmpPath.close()
            fill.color = if (i < filled) theme.gold else theme.dot
            fill.alpha = alpha
            c.drawPath(tmpPath, fill)
        }
        fill.alpha = 255
    }

    private fun easeOutBack(t: Float): Float {
        val c1 = 1.70158f
        val c3 = c1 + 1f
        val u = t - 1f
        return 1f + c3 * u * u * u + c1 * u * u
    }
}
