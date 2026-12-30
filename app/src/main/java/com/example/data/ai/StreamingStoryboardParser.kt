package com.example.data.ai

import com.example.data.model.SceneSpec
import org.json.JSONObject

data class PartialStoryboardSnapshot(
    val partialTitle: String = "",
    val partialSummary: String = "",
    val scenes: List<SceneSpec> = emptyList(),
    val charsReceived: Int = 0
)

/**
 * Incrementally extracts completed title, summary, and scene objects from an in-flight
 * Firebase AI JSON stream so the 2D/3D studio preview updates in real time as each scene arrives.
 */
object StreamingStoryboardParser {

    fun extractPartialStoryboard(
        partialJson: String,
        sceneParser: (JSONObject, Int) -> SceneSpec
    ): PartialStoryboardSnapshot {
        if (partialJson.isBlank()) return PartialStoryboardSnapshot()

        val title = extractCompletedStringField(partialJson, "title").orEmpty()
        val summary = extractCompletedStringField(partialJson, "summary").orEmpty()
        val scenes = extractCompletedSceneObjects(partialJson).mapIndexedNotNull { idx, rawObj ->
            runCatching { sceneParser(JSONObject(rawObj), idx + 1) }.getOrNull()
        }

        return PartialStoryboardSnapshot(
            partialTitle = title,
            partialSummary = summary,
            scenes = scenes,
            charsReceived = partialJson.length
        )
    }

    private fun extractCompletedStringField(json: String, fieldName: String): String? {
        val needle = "\"$fieldName\""
        var searchFrom = 0
        while (searchFrom < json.length) {
            val keyIdx = json.indexOf(needle, searchFrom)
            if (keyIdx < 0) return null
            var i = keyIdx + needle.length
            while (i < json.length && json[i].isWhitespace()) i++
            if (i >= json.length || json[i] != ':') {
                searchFrom = keyIdx + needle.length
                continue
            }
            i++
            while (i < json.length && json[i].isWhitespace()) i++
            if (i >= json.length || json[i] != '"') return null
            val valueStart = i
            i++
            var escaped = false
            while (i < json.length) {
                val c = json[i]
                if (escaped) {
                    escaped = false
                } else if (c == '\\') {
                    escaped = true
                } else if (c == '"') {
                    val literal = json.substring(valueStart, i + 1)
                    return runCatching {
                        JSONObject("{\"v\":$literal}").getString("v")
                    }.getOrNull()
                }
                i++
            }
            return null
        }
        return null
    }

    private fun extractCompletedSceneObjects(json: String): List<String> {
        val needle = "\"scenes\""
        val keyIdx = json.indexOf(needle)
        if (keyIdx < 0) return emptyList()
        var i = keyIdx + needle.length
        while (i < json.length && json[i].isWhitespace()) i++
        if (i >= json.length || json[i] != ':') return emptyList()
        i++
        while (i < json.length && json[i].isWhitespace()) i++
        if (i >= json.length || json[i] != '[') return emptyList()
        i++

        val completed = mutableListOf<String>()
        var depth = 0
        var inString = false
        var escaped = false
        var objStart = -1

        while (i < json.length) {
            val c = json[i]
            if (inString) {
                if (escaped) {
                    escaped = false
                } else if (c == '\\') {
                    escaped = true
                } else if (c == '"') {
                    inString = false
                }
            } else {
                when (c) {
                    '"' -> inString = true
                    '{' -> {
                        if (depth == 0) objStart = i
                        depth++
                    }
                    '}' -> {
                        if (depth > 0) {
                            depth--
                            if (depth == 0 && objStart >= 0) {
                                completed.add(json.substring(objStart, i + 1))
                                objStart = -1
                            }
                        }
                    }
                    ']' -> {
                        if (depth == 0) break
                    }
                }
            }
            i++
        }
        return completed
    }
}
