package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "projects")
data class ProjectEntity(
    @PrimaryKey val id: String,
    val title: String,
    val mode: String,
    val visualMode: String,
    val style: String,
    val language: String,
    val aspectRatio: String,
    val totalDurationSec: Int,
    val prompt: String,
    val audioUri: String?,
    val audioDurationSec: Double,
    val bgMusicPreset: String,
    val bgMusicCustomUri: String?,
    val bgMusicVolume: Float,
    val voiceVolume: Float,
    val subtitleSizeSp: Float,
    val cinemaFilter: String = "normal",
    val cinemaLetterbox: Boolean = false,
    val seriesId: String?,
    val episodeNumber: Int?,
    val summary: String,
    val scenesJson: String,
    val timelineJson: String = "",
    val createdAt: Long,
    val updatedAt: Long
)

@Entity(tableName = "drama_series")
data class DramaSeriesEntity(
    @PrimaryKey val id: String,
    val title: String,
    val genre: String,
    val premise: String,
    val episodeCount: Int,
    val visualStyle: String,
    val charactersJson: String,
    val episodesPlanJson: String,
    val createdAt: Long,
    val updatedAt: Long
)

@Entity(tableName = "tts_cache")
data class TtsCacheEntity(
    @PrimaryKey val cacheKey: String,
    val audioPath: String,
    val durationMs: Long,
    val source: String,
    val createdAt: Long
)
