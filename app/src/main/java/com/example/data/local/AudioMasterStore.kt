package com.example.data.local

import android.content.Context

data class AudioMasterConfig(
    val boostEnabled: Boolean = false,
    val endFadeOutSec: Float = 2.0f
)

/**
 * Stores global export audio mastering preferences (volume boost + smooth end fade-out)
 * applied directly inside AudioMixer during MP4 export.
 */
object AudioMasterStore {
    private const val PREFS = "audio_master_prefs"
    private const val KEY_BOOST = "boost_enabled"
    private const val KEY_FADE = "end_fade_out_sec"

    fun load(context: Context): AudioMasterConfig {
        val sp = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        return AudioMasterConfig(
            boostEnabled = sp.getBoolean(KEY_BOOST, false),
            endFadeOutSec = sp.getFloat(KEY_FADE, 2.0f).coerceIn(0f, 5.0f)
        )
    }

    fun save(context: Context, config: AudioMasterConfig) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putBoolean(KEY_BOOST, config.boostEnabled)
            .putFloat(KEY_FADE, config.endFadeOutSec.coerceIn(0f, 5.0f))
            .apply()
    }
}
