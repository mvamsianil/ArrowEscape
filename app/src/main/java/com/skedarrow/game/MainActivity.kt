package com.skedarrow.game

import android.app.Activity
import android.app.ActivityManager
import android.os.Build
import android.os.Bundle
import android.view.View
import android.view.WindowInsets
import android.view.WindowInsetsController

class MainActivity : Activity() {

    private lateinit var game: GameView
    private lateinit var ads: AdMobAds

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
        setContentView(game)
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
