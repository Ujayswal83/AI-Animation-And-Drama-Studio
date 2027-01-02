package com.example.data.local

import android.content.Context
import com.example.data.model.StudioJsonCodec
import com.example.data.model.StudioProject
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

data class ProjectSnapshot(
    val id: String,
    val label: String,
    val createdAt: Long,
    val sceneCount: Int,
    val backupJson: String
)

/**
 * Lightweight zero-migration snapshot store keeping up to 5 restore points per project.
 * Each snapshot stores the exact backup JSON schema accepted by VideoExporter.parseProjectJsonBackup.
 */
object ProjectSnapshotStore {
    private const val PREFS = "project_snapshots_prefs"
    private const val MAX_SNAPSHOTS_PER_PROJECT = 5

    fun list(context: Context, projectId: String): List<ProjectSnapshot> {
        val raw = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString("snap_$projectId", null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val json = o.optString("backupJson")
                    if (json.isBlank()) continue
                    add(
                        ProjectSnapshot(
                            id = o.optString("id", UUID.randomUUID().toString()),
                            label = o.optString("label", "স্ন্যাপশট ${i + 1}"),
                            createdAt = o.optLong("createdAt", System.currentTimeMillis()),
                            sceneCount = o.optInt("sceneCount", 0),
                            backupJson = json
                        )
                    )
                }
            }.sortedByDescending { it.createdAt }
        }.getOrDefault(emptyList())
    }

    fun saveSnapshot(context: Context, project: StudioProject, customLabel: String = ""): List<ProjectSnapshot> {
        val backupJson = JSONObject().apply {
            put("schemaVersion", 1)
            put("title", "${project.title} (স্ন্যাপশট)")
            put("mode", project.mode.name)
            put("visualMode", project.visualMode.name)
            put("style", project.style)
            put("language", project.language)
            put("aspectRatio", project.aspectRatio.id)
            put("totalDurationSec", project.totalDurationSec)
            put("prompt", project.prompt)
            put("bgMusicPreset", project.bgMusicPreset.id)
            put("bgMusicVolume", project.bgMusicVolume.toDouble())
            put("voiceVolume", project.voiceVolume.toDouble())
            put("subtitleSizeSp", project.subtitleSizeSp.toDouble())
            put("cinemaFilter", project.cinemaFilter.id)
            put("cinemaLetterbox", project.cinemaLetterbox)
            put("summary", project.summary)
            put("scenesJson", StudioJsonCodec.scenesToJson(project.scenes))
            if (project.timeline != null) {
                put("timelineJson", StudioJsonCodec.timelineToJson(project.timeline))
            }
        }.toString()

        val existing = list(context, project.id)
        val newSnap = ProjectSnapshot(
            id = UUID.randomUUID().toString(),
            label = customLabel.trim().ifBlank { "স্ন্যাপশট #${existing.size + 1}" },
            createdAt = System.currentTimeMillis(),
            sceneCount = project.scenes.size,
            backupJson = backupJson
        )
        val updated = (listOf(newSnap) + existing).take(MAX_SNAPSHOTS_PER_PROJECT)
        persist(context, project.id, updated)
        return updated
    }

    fun deleteSnapshot(context: Context, projectId: String, snapshotId: String): List<ProjectSnapshot> {
        val updated = list(context, projectId).filterNot { it.id == snapshotId }
        persist(context, projectId, updated)
        return updated
    }

    private fun persist(context: Context, projectId: String, list: List<ProjectSnapshot>) {
        val arr = JSONArray()
        list.forEach { s ->
            arr.put(
                JSONObject().apply {
                    put("id", s.id)
                    put("label", s.label)
                    put("createdAt", s.createdAt)
                    put("sceneCount", s.sceneCount)
                    put("backupJson", s.backupJson)
                }
            )
        }
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .putString("snap_$projectId", arr.toString())
            .apply()
    }
}
