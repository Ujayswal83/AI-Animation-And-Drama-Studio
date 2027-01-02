package com.example.data.local

import android.content.Context
import com.example.data.model.AccessoryStyle
import com.example.data.model.CharacterBibleEntry
import com.example.data.model.CharacterShape
import com.example.data.model.ClothingStyle
import com.example.data.model.EmotionType
import com.example.data.model.HairStyle
import com.example.data.model.VoicePreset
import org.json.JSONArray
import org.json.JSONObject

/**
 * Lightweight local library for persisting photo-derived or custom CharacterBibleEntry
 * records so creators can reuse the same characters across stories & drama series
 * without re-uploading photos.
 */
object SavedPhotoCastStore {
    private const val PREFS = "saved_photo_cast_prefs"
    private const val KEY_LIST = "saved_cast_json"
    private const val MAX_SAVED = 24

    fun loadAll(context: Context): List<CharacterBibleEntry> {
        val raw = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString(KEY_LIST, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val name = o.optString("name", "").trim()
                    if (name.isBlank()) continue
                    add(
                        CharacterBibleEntry(
                            id = o.optString("id", "saved_$i").ifBlank { "saved_$i" },
                            name = name,
                            role = o.optString("role", "মূল চরিত্র"),
                            personality = o.optString("personality", ""),
                            relationship = o.optString("relationship", ""),
                            shape = CharacterShape.fromId(o.optString("shape", "human")),
                            primaryColorHex = o.optString("primaryColorHex", "#22D3EE"),
                            secondaryColorHex = o.optString("secondaryColorHex", "#F59E0B"),
                            voiceStyle = o.optString("voiceStyle", "স্বাভাবিক ও স্পষ্ট"),
                            clothingStyle = ClothingStyle.fromId(o.optString("clothingStyle", "casual")),
                            hairStyle = HairStyle.fromId(o.optString("hairStyle", "short")),
                            hairColorHex = o.optString("hairColorHex", "#1E1B4B"),
                            skinToneHex = o.optString("skinToneHex", "#E8B88A"),
                            accessory = AccessoryStyle.fromId(o.optString("accessory", "none")),
                            defaultExpression = EmotionType.fromId(o.optString("defaultExpression", "calm")),
                            heightScale = o.optDouble("heightScale", 1.0).toFloat().coerceIn(0.7f, 1.3f),
                            voicePreset = VoicePreset.fromId(o.optString("voicePreset", "natural"))
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    fun saveAll(context: Context, entries: List<CharacterBibleEntry>) {
        if (entries.isEmpty()) return
        val existing = loadAll(context).toMutableList()
        for (entry in entries) {
            val idx = existing.indexOfFirst { it.id == entry.id || it.name.equals(entry.name, ignoreCase = true) }
            if (idx >= 0) existing[idx] = entry else existing.add(0, entry)
        }
        persist(context, existing.take(MAX_SAVED))
    }

    fun delete(context: Context, id: String) {
        val updated = loadAll(context).filterNot { it.id == id }
        persist(context, updated)
    }

    private fun persist(context: Context, list: List<CharacterBibleEntry>) {
        val arr = JSONArray()
        list.forEach { entry ->
            arr.put(
                JSONObject().apply {
                    put("id", entry.id)
                    put("name", entry.name)
                    put("role", entry.role)
                    put("personality", entry.personality)
                    put("relationship", entry.relationship)
                    put("shape", entry.shape.id)
                    put("primaryColorHex", entry.primaryColorHex)
                    put("secondaryColorHex", entry.secondaryColorHex)
                    put("voiceStyle", entry.voiceStyle)
                    put("clothingStyle", entry.clothingStyle.id)
                    put("hairStyle", entry.hairStyle.id)
                    put("hairColorHex", entry.hairColorHex)
                    put("skinToneHex", entry.skinToneHex)
                    put("accessory", entry.accessory.id)
                    put("defaultExpression", entry.defaultExpression.id)
                    put("heightScale", entry.heightScale.toDouble())
                    put("voicePreset", entry.voicePreset.id)
                }
            )
        }
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_LIST, arr.toString())
            .apply()
    }
}
