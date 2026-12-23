package com.skedarrow.game

import android.app.Activity
import android.os.SystemClock
import com.google.android.gms.ads.AdError
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.FullScreenContentCallback
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.MobileAds
import com.google.android.gms.ads.RequestConfiguration
import com.google.android.gms.ads.rewarded.RewardedAd
import com.google.android.gms.ads.rewarded.RewardedAdLoadCallback
import com.google.android.ump.ConsentInformation
import com.google.android.ump.ConsentRequestParameters
import com.google.android.ump.UserMessagingPlatform
import kotlin.concurrent.thread

/** How many ads can be watched for a new life in one attempt at a level: one more on the harder ones. */
fun adLimit(tier: Tier): Int = if (tier <= Tier.MEDIUM) 1 else 2

/** An ad the player can choose to watch for a new life. */
interface LifeAd {
    enum class Status { READY, LOADING, UNAVAILABLE }

    val status: Status

    /** Gets an ad ready, unless there is one already. */
    fun prepare()

    /** Shows the ad. [onClosed] says whether the player watched enough of it to earn the life. */
    fun show(onClosed: (earned: Boolean) -> Unit)
}

/**
 * A rewarded ad from AdMob. An ad is only requested when the player is on the last heart, so most games
 * never contact the ad server. [onChange] is called on the main thread when [status] changes.
 */
class AdMobLifeAd(private val activity: Activity, private val onChange: () -> Unit) : LifeAd {

    private companion object {
        /** Google's ads expire after an hour. */
        const val MAX_AGE_MS = 55 * 60_000L
    }

    private val consent = UserMessagingPlatform.getConsentInformation(activity)
    private var askingConsent = false
    private var wanted = false
    private var initialized = false
    private var loading = false
    private var ad: RewardedAd? = null
    private var loadedAt = 0L

    override val status: LifeAd.Status
        get() = when {
            ad != null -> LifeAd.Status.READY
            loading || (wanted && askingConsent) -> LifeAd.Status.LOADING
            else -> LifeAd.Status.UNAVAILABLE
        }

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
        if (ad != null && SystemClock.elapsedRealtime() - loadedAt > MAX_AGE_MS) ad = null
        if (ad != null || loading) return
        if (consent.canRequestAds()) load() else askConsent()
        changed()
    }

    private fun load() {
        if (loading || ad != null || activity.isDestroyed || !consent.canRequestAds()) return
        loading = true
        if (initialized) { request(); return }
        initialized = true
        thread {
            MobileAds.setRequestConfiguration(
                RequestConfiguration.Builder().setMaxAdContentRating(RequestConfiguration.MAX_AD_CONTENT_RATING_G).build()
            )
            MobileAds.initialize(activity.applicationContext) { activity.runOnUiThread(::request) }
        }
    }

    private fun request() {
        if (activity.isDestroyed) return
        RewardedAd.load(activity, activity.getString(R.string.ad_unit), AdRequest.Builder().build(), object : RewardedAdLoadCallback() {
            override fun onAdLoaded(loaded: RewardedAd) {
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

    private fun changed() {
        if (!activity.isDestroyed) onChange()
    }
}
