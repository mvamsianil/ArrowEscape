package com.skedarrow.game

import android.annotation.TargetApi
import android.app.Activity
import android.window.OnBackInvokedDispatcher

/** Back handling for Android 13+, where onBackPressed() is no longer called. */
@TargetApi(33)
object BackHandler {
    fun register(activity: Activity, onBack: () -> Unit) =
        activity.onBackInvokedDispatcher.registerOnBackInvokedCallback(OnBackInvokedDispatcher.PRIORITY_DEFAULT) { onBack() }
}
