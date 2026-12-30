package com.momentum.app.util

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioManager
import android.os.Build
import android.os.VibrationAttributes
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.provider.Settings

/**
 * The app's touch feedback. Only actions that mean something are felt, and each kind feels
 * different:
 *
 * - [tick]: a selection moved (a day picked, a card swapped while dragging). Barely there.
 * - [done]: something was completed or saved (a task ticked, a habit checked, progress logged).
 * - [pickup]: a card was picked up, or a hold opened a menu.
 * - [success]: a milestone worth marking (a goal reached, the day cleared). Two pulses.
 * - [warn]: something was deleted.
 *
 * Ordinary taps (buttons, tabs, chips, switches) are silent. Nothing is felt when the user
 * has turned haptics off here, switched touch feedback off for the whole phone, or put the
 * phone on silent.
 */
object Haptics {
    /** Settings key holding the [Level] name. */
    const val KEY = "haptic_level"

    /** How strong the feedback is; [OFF] disables it. */
    enum class Level(val label: String, internal val strength: Float) {
        OFF("Off", 0f), SUBTLE("Subtle", 0.4f), NORMAL("Normal", 0.7f), STRONG("Strong", 1f);

        companion object {
            fun parse(value: String?): Level = entries.firstOrNull { it.name == value } ?: NORMAL
        }
    }

    @Volatile
    var level: Level = Level.NORMAL

    private var appContext: Context? = null

    /** Call once at start-up, before anything can be tapped. */
    fun install(context: Context, level: Level) {
        appContext = context.applicationContext
        this.level = level
    }

    fun tick() = play(longArrayOf(0, 10), intArrayOf(0, 110))
    fun done() = play(longArrayOf(0, 18), intArrayOf(0, 170))
    fun pickup() = play(longArrayOf(0, 26), intArrayOf(0, 150))
    fun success() = play(longArrayOf(0, 16, 80, 26), intArrayOf(0, 150, 0, 220))
    fun warn() = play(longArrayOf(0, 30, 60, 30), intArrayOf(0, 200, 0, 200))

    /** Plays [done] at [level] whatever the current setting, so a choice can be felt before it is kept. */
    fun preview(level: Level) {
        if (level != Level.OFF) play(longArrayOf(0, 18), intArrayOf(0, 170), level, force = true)
    }

    /** Whether the phone itself allows touch feedback right now. */
    private fun systemAllows(context: Context): Boolean {
        val touchFeedbackOn = Settings.System.getInt(context.contentResolver, Settings.System.HAPTIC_FEEDBACK_ENABLED, 1) != 0
        val silent = context.getSystemService(AudioManager::class.java)?.ringerMode == AudioManager.RINGER_MODE_SILENT
        return touchFeedbackOn && !silent
    }

    private fun play(timings: LongArray, amplitudes: IntArray, at: Level = level, force: Boolean = false) {
        val context = appContext ?: return
        if (at == Level.OFF) return
        if (!force && !systemAllows(context)) return
        val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            context.getSystemService(VibratorManager::class.java)?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        } ?: return
        if (!vibrator.hasVibrator()) return

        // A motor that can vary its strength gets quieter pulses; one that cannot gets shorter ones.
        val effect = if (vibrator.hasAmplitudeControl()) {
            VibrationEffect.createWaveform(
                timings,
                IntArray(amplitudes.size) { i -> if (amplitudes[i] == 0) 0 else (amplitudes[i] * at.strength).toInt().coerceIn(1, 255) },
                -1,
            )
        } else {
            val stretch = 0.5f + at.strength * 0.7f
            VibrationEffect.createWaveform(
                LongArray(timings.size) { i -> if (amplitudes[i] == 0) timings[i] else (timings[i] * stretch).toLong().coerceAtLeast(4) },
                -1,
            )
        }
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                // Marked as touch feedback, so the phone's own touch-vibration strength applies too.
                vibrator.vibrate(effect, VibrationAttributes.createForUsage(VibrationAttributes.USAGE_TOUCH))
            } else {
                @Suppress("DEPRECATION")
                vibrator.vibrate(
                    effect,
                    AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION).build(),
                )
            }
        }
    }
}
