package com.example.data.local

import com.example.data.model.AspectRatioOption
import com.example.data.model.BgMusicPreset
import com.example.data.model.CinemaFilter
import com.example.data.model.CreationMode
import com.example.data.model.DramaSeries
import com.example.data.model.StudioJsonCodec
import com.example.data.model.StudioProject
import com.example.data.model.VisualMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.io.File
import java.security.MessageDigest

class StudioRepository(private val dao: StudioDao) {

    val allProjects: Flow<List<StudioProject>> = dao.observeAllProjects().map { list ->
        list.map { it.toDomain() }
    }

    val allSeries: Flow<List<DramaSeries>> = dao.observeAllSeries().map { list ->
        list.map { it.toDomain() }
    }

    suspend fun getProject(id: String): StudioProject? = dao.getProjectById(id)?.toDomain()

    suspend fun saveProject(project: StudioProject) {
        dao.upsertProject(project.copy(updatedAt = System.currentTimeMillis()).toEntity())
    }

    suspend fun deleteProject(id: String) {
        dao.deleteProjectById(id)
    }

    suspend fun getSeries(id: String): DramaSeries? = dao.getSeriesById(id)?.toDomain()

    suspend fun saveSeries(series: DramaSeries) {
        dao.upsertSeries(series.copy(updatedAt = System.currentTimeMillis()).toEntity())
    }

    suspend fun deleteSeries(id: String) {
        dao.deleteSeriesById(id)
    }

    suspend fun mergeRemoteProject(remote: StudioProject) {
        val local = dao.getProjectById(remote.id)?.toDomain()
        if (local == null) {
            dao.upsertProject(remote.toEntity())
            return
        }
        // Only overwrite if remote timestamp is newer or equal, while preserving local-only media URIs
        if (remote.updatedAt < local.updatedAt) return
        val mergedScenes = remote.scenes.map { rScene ->
            val lScene = local.scenes.firstOrNull { it.id == rScene.id }
            if (lScene != null) {
                rScene.copy(
                    imageUri = rScene.imageUri ?: lScene.imageUri,
                    voiceAudioPath = rScene.voiceAudioPath ?: lScene.voiceAudioPath,
                    voiceSource = if (rScene.voiceAudioPath != null) rScene.voiceSource else lScene.voiceSource
                )
            } else rScene
        }
        val merged = remote.copy(
            audioUri = remote.audioUri ?: local.audioUri,
            audioDurationSec = if (remote.audioDurationSec > 0.0) remote.audioDurationSec else local.audioDurationSec,
            bgMusicCustomUri = remote.bgMusicCustomUri ?: local.bgMusicCustomUri,
            cinemaFilter = local.cinemaFilter,
            cinemaLetterbox = local.cinemaLetterbox,
            scenes = mergedScenes
        )
        dao.upsertProject(merged.toEntity())
    }

    suspend fun mergeRemoteSeries(remote: DramaSeries) {
        val local = dao.getSeriesById(remote.id)?.toDomain()
        if (local == null || remote.updatedAt >= local.updatedAt) {
            dao.upsertSeries(remote.toEntity())
        }
    }

    suspend fun getCachedTtsPath(text: String, voiceStyle: String, language: String): String? {
        val key = buildTtsKey(text, voiceStyle, language)
        val cached = dao.getTtsCache(key) ?: return null
        return if (File(cached.audioPath).exists()) cached.audioPath else null
    }

    suspend fun cacheTts(text: String, voiceStyle: String, language: String, path: String, durationMs: Long, source: String) {
        val key = buildTtsKey(text, voiceStyle, language)
        dao.upsertTtsCache(
            TtsCacheEntity(
                cacheKey = key,
                audioPath = path,
                durationMs = durationMs,
                source = source,
                createdAt = System.currentTimeMillis()
            )
        )
    }

    private fun buildTtsKey(text: String, voiceStyle: String, language: String): String {
        val raw = "$language|$voiceStyle|${text.trim()}"
        val bytes = MessageDigest.getInstance("SHA-256").digest(raw.toByteArray())
        return bytes.joinToString("") { "%02x".format(it) }.take(24)
    }

    private fun ProjectEntity.toDomain(): StudioProject {
        val parsedScenes = runCatching { StudioJsonCodec.scenesFromJson(scenesJson) }.getOrDefault(emptyList())
        return StudioProject(
            id = id,
            title = title,
            mode = runCatching { CreationMode.valueOf(mode) }.getOrDefault(CreationMode.PROMPT),
            visualMode = runCatching { VisualMode.valueOf(visualMode) }.getOrDefault(VisualMode.MODE_2D),
            style = style,
            language = language,
            aspectRatio = AspectRatioOption.fromId(aspectRatio),
            totalDurationSec = totalDurationSec,
            prompt = prompt,
            audioUri = audioUri,
            audioDurationSec = audioDurationSec,
            bgMusicPreset = BgMusicPreset.fromId(bgMusicPreset),
            bgMusicCustomUri = bgMusicCustomUri,
            bgMusicVolume = bgMusicVolume,
            voiceVolume = voiceVolume,
            subtitleSizeSp = subtitleSizeSp,
            cinemaFilter = CinemaFilter.fromId(cinemaFilter),
            cinemaLetterbox = cinemaLetterbox,
            seriesId = seriesId,
            episodeNumber = episodeNumber,
            summary = summary,
            scenes = parsedScenes,
            timeline = StudioJsonCodec.timelineFromJson(timelineJson),
            createdAt = createdAt,
            updatedAt = updatedAt
        )
    }

    private fun StudioProject.toEntity(): ProjectEntity = ProjectEntity(
        id = id,
        title = title,
        mode = mode.name,
        visualMode = visualMode.name,
        style = style,
        language = language,
        aspectRatio = aspectRatio.id,
        totalDurationSec = totalDurationSec,
        prompt = prompt,
        audioUri = audioUri,
        audioDurationSec = audioDurationSec,
        bgMusicPreset = bgMusicPreset.id,
        bgMusicCustomUri = bgMusicCustomUri,
        bgMusicVolume = bgMusicVolume,
        voiceVolume = voiceVolume,
        subtitleSizeSp = subtitleSizeSp,
        cinemaFilter = cinemaFilter.id,
        cinemaLetterbox = cinemaLetterbox,
        seriesId = seriesId,
        episodeNumber = episodeNumber,
        summary = summary,
        scenesJson = StudioJsonCodec.scenesToJson(scenes),
        timelineJson = timeline?.let { StudioJsonCodec.timelineToJson(it) } ?: "",
        createdAt = createdAt,
        updatedAt = updatedAt
    )

    private fun DramaSeriesEntity.toDomain(): DramaSeries {
        val chars = runCatching { StudioJsonCodec.charactersFromJson(charactersJson) }.getOrDefault(emptyList())
        val eps = runCatching { StudioJsonCodec.episodesFromJson(episodesPlanJson) }.getOrDefault(emptyList())
        return DramaSeries(
            id = id,
            title = title,
            genre = genre,
            premise = premise,
            episodeCount = episodeCount,
            visualStyle = visualStyle,
            characters = chars,
            episodes = eps,
            createdAt = createdAt,
            updatedAt = updatedAt
        )
    }

    private fun DramaSeries.toEntity(): DramaSeriesEntity = DramaSeriesEntity(
        id = id,
        title = title,
        genre = genre,
        premise = premise,
        episodeCount = episodeCount,
        visualStyle = visualStyle,
        charactersJson = StudioJsonCodec.charactersToJson(characters),
        episodesPlanJson = StudioJsonCodec.episodesToJson(episodes),
        createdAt = createdAt,
        updatedAt = updatedAt
    )
}
