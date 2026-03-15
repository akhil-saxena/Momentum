package com.momentum.app.util

import android.content.Context
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager

/**
 * Haptic feedback utilities that provide standardized vibration patterns across the app.
 *
 * Handles API-level differences for obtaining the [Vibrator] (API 31+ uses [VibratorManager]).
 * Each method triggers a distinct vibration pattern suited to different UI interactions.
 */
object HapticUtils {

    /**
     * Triggers a vibration with the given effect, handling API-level differences.
     *
     * @param context the context used to access the vibrator system service
     * @param effect the vibration effect to play
     */
    private fun vibrate(context: Context, effect: VibrationEffect) {
        val vibrator = if (android.os.Build.VERSION.SDK_INT >= 31) {
            val manager = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager
            manager.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
        }
        vibrator.vibrate(effect)
    }

    /** Triggers a light 30ms tap for subtle UI interactions (e.g., button taps). */
    fun light(context: Context) {
        vibrate(context, VibrationEffect.createOneShot(30, VibrationEffect.DEFAULT_AMPLITUDE))
    }

    /** Triggers a medium 50ms tap for more noticeable interactions (e.g., toggling states). */
    fun medium(context: Context) {
        vibrate(context, VibrationEffect.createOneShot(50, VibrationEffect.DEFAULT_AMPLITUDE))
    }

    /** Triggers a double-pulse success pattern for positive confirmations (e.g., saving data). */
    fun success(context: Context) {
        vibrate(context, VibrationEffect.createWaveform(longArrayOf(0, 40, 60, 40), -1))
    }

    /** Triggers a strong double-pulse error pattern for negative feedback (e.g., validation errors). */
    fun error(context: Context) {
        vibrate(context, VibrationEffect.createWaveform(longArrayOf(0, 80, 40, 80), -1))
    }
}
