package com.arrowescape.game

import android.annotation.TargetApi
import android.app.Activity
import android.window.OnBackInvokedCallback
import android.window.OnBackInvokedDispatcher

/**
 * Back handling for Android 13+, where onBackPressed() is no longer called. The callback is only
 * registered while the game has something to go back to, so back on the main menu leaves the app
 * with the normal system animation.
 */
@TargetApi(33)
class BackHandler(private val activity: Activity, onBack: () -> Unit) {

    private val callback = OnBackInvokedCallback { onBack() }
    private var registered = false

    fun setEnabled(enabled: Boolean) {
        if (enabled == registered) return
        registered = enabled
        val dispatcher = activity.onBackInvokedDispatcher
        if (enabled) {
            dispatcher.registerOnBackInvokedCallback(OnBackInvokedDispatcher.PRIORITY_DEFAULT, callback)
        } else {
            dispatcher.unregisterOnBackInvokedCallback(callback)
        }
    }
}
