package com.example.serversimulator.data.db

import androidx.room3.Dao
import androidx.room3.Insert
import androidx.room3.Query
import androidx.room3.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface ServerDao {

    @Query(
        """
        SELECT * FROM servers
        WHERE (:status IS NULL OR status = :status)
          AND (:onlyPinned = 0 OR isPinned = 1)
        ORDER BY
          CASE WHEN :sortBy = 'TEMP_DESC' THEN temperature END DESC,
          CASE WHEN :sortBy = 'CPU_DESC' THEN cpuLoad END DESC,
          CASE WHEN :sortBy = 'NAME_ASC' THEN name END ASC,
          id DESC
        """
    )
    fun observeServers(
        status: String?,
        onlyPinned: Boolean,
        sortBy: String,
    ): Flow<List<ServerEntity>>

    @Query("SELECT * FROM servers WHERE id = :id")
    fun observeServer(id: Int): Flow<ServerEntity?>

    @Query("SELECT * FROM servers WHERE id = :id")
    suspend fun serverById(id: Int): ServerEntity?

    @Query(
        """
        SELECT * FROM servers
        WHERE id != :excludeId AND status = 'RUNNING'
        ORDER BY (dataCenter = :dataCenter) DESC, cpuLoad ASC, temperature ASC
        LIMIT 1
        """
    )
    fun observeTransferTarget(excludeId: Int, dataCenter: String): Flow<ServerEntity?>

    @Query("SELECT EXISTS(SELECT 1 FROM servers WHERE name = :name AND id != :id)")
    suspend fun nameTaken(name: String, id: Int): Boolean

    @Upsert
    suspend fun upsertServer(server: ServerEntity)

    @Insert
    suspend fun insertServer(server: ServerEntity): Long

    @Query("DELETE FROM servers WHERE id = :id")
    suspend fun deleteServer(id: Int)

    @Query("SELECT * FROM weather_cache WHERE dataCenter = :dataCenter")
    fun observeWeather(dataCenter: String): Flow<WeatherCacheEntity?>

    @Upsert
    suspend fun upsertWeather(weather: WeatherCacheEntity)
}
