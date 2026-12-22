package com.arrowescape.game

import android.content.Context
import android.media.AudioAttributes
import android.os.Build
import android.os.VibrationAttributes
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager

/** Vibration for wrong moves and cleared levels. Does nothing on devices without a vibrator. */
class Haptics(context: Context) {

    var enabled = true

    private val vibrator: Vibrator? =
        if (Build.VERSION.SDK_INT >= 31) {
            (context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager)?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }

    /** Two short, strong pulses: the arrow is blocked. */
    fun wrong() = vibrate(longArrayOf(0, 70, 60, 110), intArrayOf(0, 255, 0, 255))

    /** Three pulses, the last one long, in time with the win tune. */
    fun win() = vibrate(longArrayOf(0, 60, 60, 60, 60, 300), intArrayOf(0, 140, 0, 190, 0, 255))

    /** A short tick to confirm vibration was turned on. */
    fun tick() = vibrate(longArrayOf(0, 50), intArrayOf(0, 200))

    private fun vibrate(timings: LongArray, amplitudes: IntArray) {
        val v = vibrator ?: return
        if (!enabled || !v.hasVibrator()) return
        val effect = VibrationEffect.createWaveform(timings, amplitudes, -1)
        // Marked as game/media, so it follows the game's own switch rather than the phone's touch-feedback setting.
        if (Build.VERSION.SDK_INT >= 33) {
            v.vibrate(effect, VibrationAttributes.createForUsage(VibrationAttributes.USAGE_MEDIA))
        } else {
            @Suppress("DEPRECATION")
            v.vibrate(effect, AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_GAME).build())
        }
    }
}
