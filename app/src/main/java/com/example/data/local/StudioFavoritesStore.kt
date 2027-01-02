package com.example.data.local

import android.content.Context

data class StudioFavoritesState(
    val backgroundIds: Set<String> = emptySet(),
    val sfxIds: Set<String> = emptySet()
)

/**
 * Stores creator-starred BackgroundTheme and SfxPreset IDs for 1-tap reuse in the Editor.
 */
object StudioFavoritesStore {
    private const val PREFS = "studio_favorites_prefs"
    private const val KEY_BG = "fav_bg_ids"
    private const val KEY_SFX = "fav_sfx_ids"

    fun load(context: Context): StudioFavoritesState {
        val sp = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        return StudioFavoritesState(
            backgroundIds = sp.getStringSet(KEY_BG, emptySet())?.toSet() ?: emptySet(),
            sfxIds = sp.getStringSet(KEY_SFX, emptySet())?.toSet() ?: emptySet()
        )
    }

    fun toggleBackground(context: Context, bgId: String): StudioFavoritesState {
        val sp = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val next = (sp.getStringSet(KEY_BG, emptySet()) ?: emptySet()).toMutableSet()
        if (!next.add(bgId)) next.remove(bgId)
        sp.edit().putStringSet(KEY_BG, next).apply()
        return load(context)
    }

    fun toggleSfx(context: Context, sfxId: String): StudioFavoritesState {
        val sp = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val next = (sp.getStringSet(KEY_SFX, emptySet()) ?: emptySet()).toMutableSet()
        if (!next.add(sfxId)) next.remove(sfxId)
        sp.edit().putStringSet(KEY_SFX, next).apply()
        return load(context)
    }
}
