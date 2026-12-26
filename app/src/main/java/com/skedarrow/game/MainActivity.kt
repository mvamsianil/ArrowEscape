package com.skedarrow.game

import android.Manifest
import android.app.Activity
import android.app.ActivityManager
import android.app.NotificationManager
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.View
import android.view.WindowInsets
import android.view.WindowInsetsController

class MainActivity : Activity() {

    private lateinit var game: GameView
    private lateinit var ads: AdMobAds
    /** False if Android won't show its question about notifications again. */
    private var couldAsk = true

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        game = GameView(this)
        game.onExit = ::exit
        game.onHelp = {
            showInfo(R.string.help_title, R.string.help_subtitle, R.string.help_summary, R.array.help_sections)
        }
        game.onPrivacy = {
            showInfo(
                R.string.privacy_title, R.string.privacy_subtitle, R.string.privacy_summary, R.array.privacy_sections,
                if (ads.hasChoices) getString(R.string.ad_choices) to ads::showChoices else null
            )
        }
        game.onRemind = ::askReminder
        setContentView(game)
        if (savedInstanceState == null) openFrom(intent)
        // Only now: Google's code runs on other threads and could get in the way of building the window.
        ads = AdMobAds(this, game::onAdChanged)
        game.lifeAd = ads
        game.breakAd = ads
        ads.askConsent()
        hideSystemBars()
        if (Build.VERSION.SDK_INT >= 33) {
            BackHandler.register(this) { game.onBack() }
        }
    }

    /** Closes the whole app, not only this screen. [onPause] saves the level first. */
    private fun exit() {
        getSystemService(ActivityManager::class.java).appTasks.forEach { it.finishAndRemoveTask() }
    }

    private fun showInfo(title: Int, subtitle: Int, summary: Int, sections: Int, extra: Pair<String, () -> Unit>? = null) {
        InfoDialog(
            this, game.theme, getString(title), getString(subtitle), getString(summary), resources.getStringArray(sections), extra
        ).show()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        openFrom(intent)
    }

    /** The reminder opens the calendar. Starting the game from the recent apps repeats the intent, but not the wish. */
    private fun openFrom(intent: Intent) {
        val again = intent.flags and Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY != 0
        if (intent.getBooleanExtra(Reminder.OPEN_CALENDAR, false) && !again) game.openToday()
    }

    /** Turns the reminder on, once Android allows notifications. */
    private fun askReminder() {
        when {
            getSystemService(NotificationManager::class.java).areNotificationsEnabled() -> game.setReminder(true)
            Build.VERSION.SDK_INT >= 33 && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED -> {
                couldAsk = shouldShowRequestPermissionRationale(Manifest.permission.POST_NOTIFICATIONS) ||
                    !getPreferences(MODE_PRIVATE).getBoolean(ASKED, false)
                requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), REMINDER)
            }
            else -> openNotificationSettings()
        }
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode != REMINDER || grantResults.isEmpty()) return
        if (grantResults[0] == PackageManager.PERMISSION_GRANTED) game.setReminder(true)
        else if (!couldAsk) openNotificationSettings()
        getPreferences(MODE_PRIVATE).edit().putBoolean(ASKED, true).apply()
    }

    /** The only way left if the player turned notifications off before. */
    private fun openNotificationSettings() {
        startActivity(Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, packageName))
    }

    private companion object {
        const val REMINDER = 1
        const val ASKED = "asked_notifications"
    }

    override fun onStart() {
        super.onStart()
        Reminder.gameVisible = true
        Reminder.visited(this)
        game.refreshReminder()
    }

    override fun onStop() {
        Reminder.gameVisible = false
        super.onStop()
    }

    override fun onPause() {
        super.onPause()
        game.onHostPause(closing = isFinishing)
    }

    override fun onDestroy() {
        game.release()
        super.onDestroy()
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) hideSystemBars()
    }

    private fun hideSystemBars() {
        if (Build.VERSION.SDK_INT >= 30) {
            // Always the case from Android 15 on.
            @Suppress("DEPRECATION")
            if (Build.VERSION.SDK_INT < 35) window.setDecorFitsSystemWindows(false)
            window.insetsController?.let {
                it.hide(WindowInsets.Type.systemBars())
                it.systemBarsBehavior = WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            }
        } else {
            @Suppress("DEPRECATION")
            window.decorView.systemUiVisibility = (View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
                or View.SYSTEM_UI_FLAG_FULLSCREEN
                or View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                or View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                or View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                or View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION)
        }
    }

    /** Only called before Android 13. Later versions use [BackHandler]. */
    @Deprecated("Deprecated in Java")
    @Suppress("MissingSuperCall") // the game closes the app itself
    override fun onBackPressed() = game.onBack()
}
