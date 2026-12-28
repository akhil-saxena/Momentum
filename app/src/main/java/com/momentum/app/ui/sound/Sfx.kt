package com.momentum.app.ui.sound

/**
 * The app's sound effects, reachable from any composable or component without threading a
 * [SoundManager] through every call site (the same way haptics are reached through
 * HapticUtils). The application installs the manager at start-up; before that, and in
 * previews and tests, playing a sound simply does nothing.
 */
object Sfx {
    @Volatile private var manager: SoundManager? = null

    fun install(soundManager: SoundManager) {
        manager = soundManager
    }

    /** Plays [event]; see [SoundManager.play] for [pitch]. */
    fun play(event: SoundEvent, pitch: Float = 1f) {
        manager?.play(event, pitch)
    }
}
