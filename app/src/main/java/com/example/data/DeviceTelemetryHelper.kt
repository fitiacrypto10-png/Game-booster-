package com.example.data

import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.media.AudioManager
import android.os.BatteryManager
import com.example.model.SavedAudioVolumes

class DeviceTelemetryHelper(context: Context) {

    private val appContext = context.applicationContext
    private val audioManager = appContext.getSystemService(Context.AUDIO_SERVICE) as? AudioManager

    fun readBatteryStats(): Pair<Int, Float> {
        val intent = runCatching {
            appContext.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        }.getOrNull() ?: return 100 to 0f

        val level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
        val scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, 100).coerceAtLeast(1)
        val percent = if (level >= 0) ((level * 100f) / scale).toInt().coerceIn(0, 100) else 100
        val tempTenths = intent.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0)
        val tempCelsius = (tempTenths / 10f).coerceAtLeast(0f)
        return percent to tempCelsius
    }

    fun isCurrentlyMuted(): Boolean {
        val am = audioManager ?: return false
        val musicVol = runCatching { am.getStreamVolume(AudioManager.STREAM_MUSIC) }.getOrDefault(1)
        return musicVol == 0
    }

    fun muteDeviceImmediately(): SavedAudioVolumes? {
        val am = audioManager ?: return null
        val snapshot = SavedAudioVolumes(
            musicVolume = runCatching { am.getStreamVolume(AudioManager.STREAM_MUSIC) }.getOrDefault(5),
            systemVolume = runCatching { am.getStreamVolume(AudioManager.STREAM_SYSTEM) }.getOrDefault(5),
            ringVolume = runCatching { am.getStreamVolume(AudioManager.STREAM_RING) }.getOrDefault(5),
            notificationVolume = runCatching { am.getStreamVolume(AudioManager.STREAM_NOTIFICATION) }.getOrDefault(5),
            ringerMode = runCatching { am.ringerMode }.getOrDefault(AudioManager.RINGER_MODE_NORMAL)
        )

        // Mute media/game audio first (works on all Android versions without special policy permission)
        runCatching { am.setStreamVolume(AudioManager.STREAM_MUSIC, 0, 0) }
        runCatching { am.adjustStreamVolume(AudioManager.STREAM_MUSIC, AudioManager.ADJUST_MUTE, 0) }

        // Mute system, notification, and ring streams where permitted
        runCatching { am.setStreamVolume(AudioManager.STREAM_SYSTEM, 0, 0) }
        runCatching { am.adjustStreamVolume(AudioManager.STREAM_SYSTEM, AudioManager.ADJUST_MUTE, 0) }
        runCatching { am.setStreamVolume(AudioManager.STREAM_NOTIFICATION, 0, 0) }
        runCatching { am.setStreamVolume(AudioManager.STREAM_RING, 0, 0) }
        runCatching { am.ringerMode = AudioManager.RINGER_MODE_VIBRATE }
        return snapshot
    }

    fun restoreDeviceAudio(saved: SavedAudioVolumes?) {
        val am = audioManager ?: return
        runCatching { am.adjustStreamVolume(AudioManager.STREAM_MUSIC, AudioManager.ADJUST_UNMUTE, 0) }
        runCatching { am.adjustStreamVolume(AudioManager.STREAM_SYSTEM, AudioManager.ADJUST_UNMUTE, 0) }

        if (saved != null) {
            val musicTarget = saved.musicVolume.coerceAtLeast(1)
            runCatching { am.setStreamVolume(AudioManager.STREAM_MUSIC, musicTarget, 0) }
            runCatching { am.setStreamVolume(AudioManager.STREAM_SYSTEM, saved.systemVolume, 0) }
            runCatching { am.setStreamVolume(AudioManager.STREAM_NOTIFICATION, saved.notificationVolume, 0) }
            runCatching { am.setStreamVolume(AudioManager.STREAM_RING, saved.ringVolume, 0) }
            runCatching { am.ringerMode = saved.ringerMode }
        } else {
            val maxMusic = runCatching { am.getStreamMaxVolume(AudioManager.STREAM_MUSIC) }.getOrDefault(15)
            runCatching { am.setStreamVolume(AudioManager.STREAM_MUSIC, (maxMusic / 2).coerceAtLeast(1), 0) }
            runCatching { am.ringerMode = AudioManager.RINGER_MODE_NORMAL }
        }
    }
}
