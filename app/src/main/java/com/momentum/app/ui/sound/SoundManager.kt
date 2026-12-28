package com.momentum.app.ui.sound

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.SoundPool
import com.momentum.app.data.dao.SettingsDao
import com.momentum.app.data.model.SettingsEntity
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.util.concurrent.ConcurrentHashMap
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Manages sound playback for app events.
 * Wraps Android SoundPool for low-latency playback.
 * Respects system silent/vibrate mode and user preferences.
 */
@Singleton
class SoundManager @Inject constructor(
    @ApplicationContext private val context: Context,
    private val settingsDao: SettingsDao,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager

    private val soundPool: SoundPool = SoundPool.Builder()
        .setMaxStreams(6)
        .setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()
        )
        .build()

    private var loadedSounds = ConcurrentHashMap<SoundEvent, Int>()
    private var currentPack: SoundPack = SoundPack.SOFT
    private var volume: Float = 1f
    private var enabled: Boolean = true

    init {
        scope.launch {
            enabled = settingsDao.get("sound_enabled") != "false"
            volume = settingsDao.get("sound_volume")?.toFloatOrNull() ?: 1f
            val packName = settingsDao.get("sound_pack") ?: SoundPack.SOFT.name
            currentPack = try { SoundPack.valueOf(packName) } catch (_: Exception) { SoundPack.SOFT }
            loadPack(currentPack)
        }
    }

    /**
     * Plays the sound for [event], unless sounds are off or the phone is on silent or vibrate.
     *
     * @param pitch Playback rate, 0.5 to 2; above 1 plays the same sound higher. Used to make
     *   a repeated action climb (each glass of water a little higher than the last).
     */
    fun play(event: SoundEvent, pitch: Float = 1f) {
        if (!enabled) return
        if (audioManager.ringerMode != AudioManager.RINGER_MODE_NORMAL) return
        val soundId = loadedSounds[event] ?: return
        soundPool.play(soundId, volume, volume, 1, 0, pitch.coerceIn(0.5f, 2f))
    }

    fun setPack(pack: SoundPack) {
        if (pack == currentPack) return
        currentPack = pack
        scope.launch {
            settingsDao.set(SettingsEntity("sound_pack", pack.name))
            loadPack(pack)
        }
    }

    fun setVolume(vol: Float) {
        volume = vol.coerceIn(0f, 1f)
        scope.launch {
            settingsDao.set(SettingsEntity("sound_volume", volume.toString()))
        }
    }

    fun setEnabled(value: Boolean) {
        enabled = value
        scope.launch {
            settingsDao.set(SettingsEntity("sound_enabled", value.toString()))
        }
    }

    fun isEnabled(): Boolean = enabled
    fun isPhoneSilent(): Boolean = audioManager.ringerMode != AudioManager.RINGER_MODE_NORMAL
    fun getVolume(): Float = volume
    fun getCurrentPack(): SoundPack = currentPack

    private fun loadPack(pack: SoundPack) {
        loadedSounds.values.forEach { soundPool.unload(it) }
        loadedSounds.clear()
        pack.sounds.forEach { (event, resId) ->
            val soundId = soundPool.load(context, resId, 1)
            loadedSounds[event] = soundId
        }
    }
}
