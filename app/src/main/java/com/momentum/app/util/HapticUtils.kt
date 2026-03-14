package com.momentum.app.util

import android.content.Context
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager

object HapticUtils {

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

    fun light(context: Context) {
        vibrate(context, VibrationEffect.createOneShot(30, VibrationEffect.DEFAULT_AMPLITUDE))
    }

    fun medium(context: Context) {
        vibrate(context, VibrationEffect.createOneShot(50, VibrationEffect.DEFAULT_AMPLITUDE))
    }

    fun success(context: Context) {
        vibrate(context, VibrationEffect.createWaveform(longArrayOf(0, 40, 60, 40), -1))
    }

    fun error(context: Context) {
        vibrate(context, VibrationEffect.createWaveform(longArrayOf(0, 80, 40, 80), -1))
    }
}
