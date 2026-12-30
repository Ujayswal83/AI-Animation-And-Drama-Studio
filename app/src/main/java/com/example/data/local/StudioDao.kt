package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface StudioDao {
    @Query("SELECT * FROM projects ORDER BY updatedAt DESC")
    fun observeAllProjects(): Flow<List<ProjectEntity>>

    @Query("SELECT * FROM projects WHERE id = :id LIMIT 1")
    suspend fun getProjectById(id: String): ProjectEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProject(project: ProjectEntity)

    @Query("DELETE FROM projects WHERE id = :id")
    suspend fun deleteProjectById(id: String)

    @Query("SELECT * FROM drama_series ORDER BY updatedAt DESC")
    fun observeAllSeries(): Flow<List<DramaSeriesEntity>>

    @Query("SELECT * FROM drama_series WHERE id = :id LIMIT 1")
    suspend fun getSeriesById(id: String): DramaSeriesEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSeries(series: DramaSeriesEntity)

    @Query("DELETE FROM drama_series WHERE id = :id")
    suspend fun deleteSeriesById(id: String)

    @Query("SELECT * FROM tts_cache WHERE cacheKey = :key LIMIT 1")
    suspend fun getTtsCache(key: String): TtsCacheEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTtsCache(entry: TtsCacheEntity)
}
