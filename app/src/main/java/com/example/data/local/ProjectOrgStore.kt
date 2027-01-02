package com.example.data.local

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

data class ProjectOrgState(
    val pinnedIds: Set<String> = emptySet(),
    val foldersByProjectId: Map<String, String> = emptyMap(),
    val availableFolders: List<String> = DEFAULT_FOLDERS
) {
    companion object {
        val DEFAULT_FOLDERS = listOf(
            "পারিবারিক নাটক",
            "গ্রামের গল্প",
            "কমেডি",
            "স্কুল-কলেজ",
            "উৎসব ও বিশেষ"
        )
    }
}

/**
 * Lightweight zero-migration SharedPreferences store for pinning favorite projects
 * and grouping them into Bengali series folders on the Home screen.
 */
object ProjectOrgStore {
    private const val PREFS = "project_org_prefs"
    private const val KEY_STATE = "org_state_json"

    fun load(context: Context): ProjectOrgState {
        val raw = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString(KEY_STATE, null) ?: return ProjectOrgState()
        return runCatching {
            val obj = JSONObject(raw)
            val pinned = mutableSetOf<String>()
            obj.optJSONArray("pinnedIds")?.let { arr ->
                for (i in 0 until arr.length()) {
                    arr.optString(i).takeIf { it.isNotBlank() }?.let(pinned::add)
                }
            }
            val foldersMap = mutableMapOf<String, String>()
            obj.optJSONObject("foldersByProjectId")?.let { fo ->
                fo.keys().forEach { key ->
                    fo.optString(key).takeIf { it.isNotBlank() }?.let { foldersMap[key] = it }
                }
            }
            ProjectOrgState(
                pinnedIds = pinned,
                foldersByProjectId = foldersMap
            )
        }.getOrDefault(ProjectOrgState())
    }

    private fun save(context: Context, state: ProjectOrgState) {
        val obj = JSONObject().apply {
            put("pinnedIds", JSONArray().apply {
                state.pinnedIds.forEach { put(it) }
            })
            put("foldersByProjectId", JSONObject().apply {
                state.foldersByProjectId.forEach { (k, v) -> put(k, v) }
            })
        }
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putString(KEY_STATE, obj.toString())
            .apply()
    }

    fun togglePin(context: Context, projectId: String): ProjectOrgState {
        val current = load(context)
        val nextPinned = current.pinnedIds.toMutableSet()
        if (!nextPinned.add(projectId)) {
            nextPinned.remove(projectId)
        }
        val next = current.copy(pinnedIds = nextPinned)
        save(context, next)
        return next
    }

    fun setFolder(context: Context, projectId: String, folderName: String?): ProjectOrgState {
        val current = load(context)
        val nextMap = current.foldersByProjectId.toMutableMap()
        val clean = folderName?.trim().orEmpty()
        if (clean.isEmpty()) {
            nextMap.remove(projectId)
        } else {
            nextMap[projectId] = clean.take(28)
        }
        val next = current.copy(foldersByProjectId = nextMap)
        save(context, next)
        return next
    }
}
