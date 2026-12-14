package com.example.serversimulator.data

import android.util.Log
import androidx.room3.withWriteTransaction
import com.example.serversimulator.data.db.ServerDao
import com.example.serversimulator.data.db.ServerDatabase
import com.example.serversimulator.data.db.ServerEntity
import com.example.serversimulator.data.db.WeatherCacheEntity
import com.example.serversimulator.data.network.WeatherApi
import com.example.serversimulator.data.network.retryIO
import com.example.serversimulator.model.CachedWeather
import com.example.serversimulator.model.DataCenter
import com.example.serversimulator.model.Server
import com.example.serversimulator.model.ServerRules
import com.example.serversimulator.model.ServerSort
import com.example.serversimulator.model.ServerStatus
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.SerializationException
import retrofit2.HttpException

private const val LOG_TAG = "RoomServerRepository"

@Singleton
class RoomServerRepository @Inject constructor(
    private val api: WeatherApi,
    private val db: ServerDatabase,
    private val dao: ServerDao,
) : ServerRepository {

    override fun checkExternalWrites() {
        db.invalidationTracker.refreshAsync()
    }

    override fun observeSummary() = dao.observeSummary()

    override fun observeAllWeather() = dao.observeAllWeather().map { rows ->
        rows.associate { DataCenter.valueOf(it.dataCenter) to it.toModel() }
    }

    override fun observeServers(
        status: ServerStatus?,
        onlyPinned: Boolean,
        sort: ServerSort,
        search: String,
    ): Flow<List<Server>> = dao
        .observeServers(status = status?.name, onlyPinned = onlyPinned, sortBy = sort.name, search = search)
        .map { list -> list.map { it.toModel() } }

    override fun observeServer(id: Int): Flow<Server?> =
        dao.observeServer(id).map { it?.toModel() }

    override fun observeTransferTarget(excludeId: Int, dataCenter: DataCenter): Flow<Server?> =
        dao.observeTransferTarget(excludeId, dataCenter.name).map { it?.toModel() }

    override fun observeWeather(dataCenter: DataCenter): Flow<CachedWeather?> =
        dao.observeWeather(dataCenter.name).map { it?.toModel() }

    override suspend fun add() {
        db.withWriteTransaction {
            val id = dao.insertServer(Server(id = 0).toEntity()).toInt()
            var number = id
            while (dao.nameTaken(ServerRules.defaultName(number), id)) number++
            dao.upsertServer(Server(id = id, name = ServerRules.defaultName(number)).toEntity())
        }
    }

    override suspend fun remove(id: Int) {
        dao.deleteServer(id)
    }

    override suspend fun rename(id: Int, name: String) = update(id) { it.rename(name) }

    override suspend fun start(id: Int) = update(id) { it.start() }

    override suspend fun addLoad(id: Int) = update(id) { it.addLoad() }

    override suspend fun coolDown(id: Int, airTemp: Double?) = update(id) { it.coolDown(airTemp) }

    override suspend fun updateVersion(id: Int) = update(id) { it.updateVersion() }

    override suspend fun togglePinned(id: Int) = update(id) { it.togglePinned() }

    override suspend fun reset(id: Int) = update(id) { it.reset() }

    override suspend fun transferLoad(fromId: Int, toId: Int): Boolean {
        if (fromId == toId) return false
        return db.withWriteTransaction {
            val source = dao.serverById(fromId)?.toModel() ?: return@withWriteTransaction false
            val target = dao.serverById(toId)?.toModel() ?: return@withWriteTransaction false
            val (updatedSource, updatedTarget) = source.transferLoadTo(target)
                ?: return@withWriteTransaction false

            dao.upsertServer(updatedSource.toEntity())
            dao.upsertServer(updatedTarget.toEntity())
            true
        }
    }

    override suspend fun refreshWeather(dataCenter: DataCenter) {
        val temp = try {
            retryIO {
                Log.i("ServerSync", "request ${dataCenter.name}")
                api.currentWeather(dataCenter.latitude, dataCenter.longitude)
            }
                .current.temperature
        } catch (e: CancellationException) {
            throw e
        } catch (e: IOException) {
            throw WeatherLoadException(e)
        } catch (e: HttpException) {
            throw WeatherLoadException(e)
        } catch (e: SerializationException) {
            Log.e(LOG_TAG, "Ответ сервиса погоды не совпал с DTO", e)
            throw WeatherLoadException(e)
        }

        dao.upsertWeather(
            WeatherCacheEntity(
                dataCenter = dataCenter.name,
                temperature = temp,
                updatedAtMillis = System.currentTimeMillis(),
            )
        )
    }

    private suspend fun update(id: Int, transform: (Server) -> Server) {
        db.withWriteTransaction {
            val current = dao.serverById(id)?.toModel() ?: return@withWriteTransaction
            val updated = transform(current)
            if (updated != current) {
                dao.upsertServer(updated.toEntity())
            }
        }
    }
}

private fun ServerEntity.toModel(): Server = Server(
    id = id,
    name = name,
    status = ServerStatus.valueOf(status),
    cpuLoad = cpuLoad,
    temperature = temperature,
    version = version,
    dataCenter = DataCenter.valueOf(dataCenter),
    isPinned = isPinned,
)

private fun Server.toEntity(id: Int = this.id): ServerEntity = ServerEntity(
    id = id,
    name = name,
    status = status.name,
    cpuLoad = cpuLoad,
    temperature = temperature,
    version = version,
    dataCenter = dataCenter.name,
    isPinned = isPinned,
)

private fun WeatherCacheEntity.toModel(): CachedWeather = CachedWeather(
    temperature = temperature,
    updatedAtMillis = updatedAtMillis,
)

internal fun startServerEntities(): List<ServerEntity> {
    val scenarios: List<(Server) -> Server> = listOf(
        { it },
        { it.start() },
        { it.start().addLoad() },
        { it.start().addLoad().addLoad() },
        { it.start().addLoad().addLoad().addLoad() },
        { it.start().addLoad().addLoad().addLoad().coolDown() },
        { it.start().addLoad().addLoad().addLoad().coolDown().coolDown() },
        { it.start().updateVersion() },
        { it.start().updateVersion().updateVersion() },
        { it.start().updateVersion().updateVersion().updateVersion() },
        { it.start().addLoad().addLoad().coolDown() },
        { it.start().togglePinned() },
    )
    return List(36) { index ->
        val num = index + 1
        val base = Server(id = num, name = ServerRules.defaultName(num))
        scenarios[index % scenarios.size](base).toEntity(id = 0)
    }
}
