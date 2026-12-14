package com.example.serversimulator.data

import com.example.serversimulator.model.CachedWeather
import com.example.serversimulator.model.DataCenter
import com.example.serversimulator.model.Server
import com.example.serversimulator.model.ServerSort
import com.example.serversimulator.model.ServerStatus
import com.example.serversimulator.model.ServerSummary
import kotlinx.coroutines.flow.Flow

interface ServerRepository {
    fun checkExternalWrites()

    fun observeSummary(): Flow<ServerSummary>

    fun observeAllWeather(): Flow<Map<DataCenter, CachedWeather>>

    fun observeServers(
        status: ServerStatus?,
        onlyPinned: Boolean,
        sort: ServerSort,
        search: String = "",
    ): Flow<List<Server>>

    fun observeServer(id: Int): Flow<Server?>

    fun observeTransferTarget(excludeId: Int, dataCenter: DataCenter): Flow<Server?>

    fun observeWeather(dataCenter: DataCenter): Flow<CachedWeather?>

    suspend fun add()

    suspend fun remove(id: Int)

    suspend fun rename(id: Int, name: String)

    suspend fun start(id: Int)

    suspend fun addLoad(id: Int)

    suspend fun coolDown(id: Int, airTemp: Double?)

    suspend fun updateVersion(id: Int)

    suspend fun togglePinned(id: Int)

    suspend fun reset(id: Int)

    suspend fun transferLoad(fromId: Int, toId: Int): Boolean

    suspend fun refreshWeather(dataCenter: DataCenter)
}
