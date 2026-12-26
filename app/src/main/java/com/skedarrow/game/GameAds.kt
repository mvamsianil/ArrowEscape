package com.skedarrow.game

import android.app.Activity
import android.os.SystemClock
import com.google.android.gms.ads.AdError
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.FullScreenContentCallback
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.MobileAds
import com.google.android.gms.ads.RequestConfiguration
import com.google.android.gms.ads.interstitial.InterstitialAd
import com.google.android.gms.ads.interstitial.InterstitialAdLoadCallback
import com.google.android.gms.ads.rewardedinterstitial.RewardedInterstitialAd
import com.google.android.gms.ads.rewardedinterstitial.RewardedInterstitialAdLoadCallback
import com.google.android.ump.ConsentInformation
import com.google.android.ump.ConsentRequestParameters
import com.google.android.ump.UserMessagingPlatform
import kotlin.concurrent.thread

/** An ad the player can choose to watch for a new life, as often as they like. */
interface LifeAd {
    enum class Status { READY, LOADING, UNAVAILABLE }

    val status: Status

    /** Gets an ad ready, unless there is one already. */
    fun prepare()

    /** Shows the ad. [onClosed] says whether the player watched enough of it to earn the life. */
    fun show(onClosed: (earned: Boolean) -> Unit)
}

/** The ad between games. */
interface BreakAd {
    val breakReady: Boolean

    /** Gets an ad ready, unless there is one already. */
    fun prepareBreak()

    /** Shows the ad. [onClosed] is always called, with false if it couldn't be shown. */
    fun showBreak(onClosed: (shown: Boolean) -> Unit)
}

/**
 * Counts finished games up to the next ad: levels and daily puzzles that were cleared, or left after the
 * hearts ran out. If no ad is available when one is due, it stays due until one can be shown.
 */
class AdBreak(games: Int = 0, lastShown: Long = 0L) {
    companion object {
        /** Finished games between two ads. */
        const val GAMES = 3
        /** Zen boards can take less than a minute, so there the ads are also this far apart. */
        const val ZEN_GAP_MS = 5 * 60_000L
    }

    var games = games.coerceAtLeast(0)
        private set

    /** When the last ad was shown, in ms since 1970. */
    var lastShown = lastShown
        private set

    val due get() = games >= GAMES

    /** A [now] before the last ad means the clock was changed, so the gap can't be measured. */
    fun dueInZen(now: Long) = due && now - lastShown !in 0 until ZEN_GAP_MS

    /** True during the game before the ad, when it's time to load it. */
    val near get() = games >= GAMES - 1

    fun gameFinished() { games++ }

    fun shown(now: Long) {
        games = 0
        lastShown = now
    }
}

/**
 * The ads from AdMob: a rewarded interstitial for a new life and an interstitial between games. The ad units in
 * AdMob must have these formats. A rewarded interstitial also needs a screen before it that names the reward and lets
 * the player skip the ad, which is the popup when the hearts run out. Each is only
 * requested shortly before it can be needed. [onChange] is called on the main thread when [status] changes.
 */
class AdMobAds(private val activity: Activity, private val onChange: () -> Unit) : LifeAd, BreakAd {

    private companion object {
        /** Google's ads expire after an hour. */
        const val MAX_AGE_MS = 55 * 60_000L
    }

    private val consent = UserMessagingPlatform.getConsentInformation(activity)
    private var askingConsent = false

    private var sdkStarting = false
    private var sdkReady = false
    /** Requests made before Google's ad library was ready. */
    private val waiting = ArrayList<() -> Unit>()

    private var wanted = false
    private var loading = false
    private var ad: RewardedInterstitialAd? = null
    private var loadedAt = 0L

    private var breakWanted = false
    private var breakLoading = false
    private var breakAd: InterstitialAd? = null
    private var breakLoadedAt = 0L

    override val status: LifeAd.Status
        get() = when {
            ad != null -> LifeAd.Status.READY
            loading || (wanted && askingConsent) -> LifeAd.Status.LOADING
            else -> LifeAd.Status.UNAVAILABLE
        }

    override val breakReady get() = breakAd != null && !expired(breakLoadedAt)

    /** True where the law gives players a choice they must be able to change later. */
    val hasChoices get() = consent.privacyOptionsRequirementStatus == ConsentInformation.PrivacyOptionsRequirementStatus.REQUIRED

    fun showChoices() = UserMessagingPlatform.showPrivacyOptionsForm(activity) {}

    /** Google asks for this at every launch. It shows a consent form where one is required, such as in Europe. */
    fun askConsent() {
        if (askingConsent) return
        askingConsent = true
        val done = {
            askingConsent = false
            if (wanted) load()
            if (breakWanted) loadBreak()
            changed()
        }
        consent.requestConsentInfoUpdate(
            activity, ConsentRequestParameters.Builder().build(),
            { if (activity.isDestroyed) done() else UserMessagingPlatform.loadAndShowConsentFormIfRequired(activity) { done() } },
            { done() } // offline, for example. An earlier answer still counts.
        )
    }

    override fun prepare() {
        wanted = true
        if (ad != null && expired(loadedAt)) ad = null
        if (ad != null || loading) return
        if (consent.canRequestAds()) load() else askConsent()
        changed()
    }

    override fun prepareBreak() {
        breakWanted = true
        if (breakAd != null && expired(breakLoadedAt)) breakAd = null
        if (breakAd != null || breakLoading) return
        if (consent.canRequestAds()) loadBreak() else askConsent()
    }

    private fun expired(since: Long) = SystemClock.elapsedRealtime() - since > MAX_AGE_MS

    /** Runs [action] once the ad library is ready, starting it the first time. */
    private fun withSdk(action: () -> Unit) {
        if (sdkReady) { action(); return }
        waiting += action
        if (sdkStarting) return
        sdkStarting = true
        thread {
            MobileAds.setRequestConfiguration(
                RequestConfiguration.Builder().setMaxAdContentRating(RequestConfiguration.MAX_AD_CONTENT_RATING_G).build()
            )
            MobileAds.initialize(activity.applicationContext) {
                activity.runOnUiThread {
                    sdkReady = true
                    val requests = waiting.toList()
                    waiting.clear()
                    if (!activity.isDestroyed) requests.forEach { it() }
                }
            }
        }
    }

    private fun load() {
        if (loading || ad != null || activity.isDestroyed || !consent.canRequestAds()) return
        loading = true
        withSdk {
            RewardedInterstitialAd.load(activity, activity.getString(R.string.ad_unit), AdRequest.Builder().build(), object : RewardedInterstitialAdLoadCallback() {
                override fun onAdLoaded(loaded: RewardedInterstitialAd) {
                    loading = false
                    ad = loaded
                    loadedAt = SystemClock.elapsedRealtime()
                    changed()
                }

                override fun onAdFailedToLoad(error: LoadAdError) {
                    loading = false
                    changed()
                }
            })
        }
    }

    private fun loadBreak() {
        if (breakLoading || breakAd != null || activity.isDestroyed || !consent.canRequestAds()) return
        breakLoading = true
        withSdk {
            InterstitialAd.load(activity, activity.getString(R.string.break_ad_unit), AdRequest.Builder().build(), object : InterstitialAdLoadCallback() {
                override fun onAdLoaded(loaded: InterstitialAd) {
                    breakLoading = false
                    breakAd = loaded
                    breakLoadedAt = SystemClock.elapsedRealtime()
                }

                override fun onAdFailedToLoad(error: LoadAdError) {
                    breakLoading = false // asked for again at the next game
                }
            })
        }
    }

    override fun show(onClosed: (earned: Boolean) -> Unit) {
        val shown = ad
        if (shown == null) { onClosed(false); return }
        ad = null // an ad can only be shown once
        wanted = false
        var earned = false
        shown.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdDismissedFullScreenContent() = onClosed(earned)
            override fun onAdFailedToShowFullScreenContent(error: AdError) = onClosed(false)
        }
        shown.show(activity) { earned = true }
    }

    override fun showBreak(onClosed: (shown: Boolean) -> Unit) {
        val shown = breakAd
        if (shown == null) { onClosed(false); return }
        breakAd = null
        breakWanted = false
        shown.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdDismissedFullScreenContent() = onClosed(true)
            override fun onAdFailedToShowFullScreenContent(error: AdError) = onClosed(false)
        }
        shown.show(activity)
    }

    private fun changed() {
        if (!activity.isDestroyed) onChange()
    }
}
