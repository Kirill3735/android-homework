package com.example.serversimulator

import android.content.Context
import androidx.test.platform.app.InstrumentationRegistry
import com.example.serversimulator.data.RoomServerRepository
import com.example.serversimulator.data.db.ServerDatabase
import com.example.serversimulator.data.db.buildServerDatabase
import com.example.serversimulator.data.network.CurrentWeatherDto
import com.example.serversimulator.data.network.WeatherApi
import com.example.serversimulator.data.network.WeatherDto
import com.example.serversimulator.model.DataCenter
import com.example.serversimulator.model.ServerSort
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test

class ServerDatabaseTest {
    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val context = instrumentation.targetContext
    private val name = "migration-test.db"
    private val api = object : WeatherApi {
        override suspend fun currentWeather(latitude: Double, longitude: Double) =
            WeatherDto(CurrentWeatherDto(5.4))
    }

    @Before
    @After
    fun clean() {
        context.deleteDatabase(name)
    }

    private suspend fun withRepository(block: suspend (RoomServerRepository) -> Unit) {
        val db = buildServerDatabase(context, name)
        try {
            block(RoomServerRepository(api, db, db.serverDao()))
        } finally {
            db.close()
        }
    }

    @Test
    fun emptyListAndFractionalWeatherSurviveReopen() = runBlocking {
        withRepository { repo ->
            val list = repo.observeServers(null, false, ServerSort.ID_DESC)
            assertEquals(36, list.first().size)
            repo.remove(1)
            repo.add()
            val servers = list.first()
            assertEquals("Backend-37", servers.first().name)
            assertEquals(36, servers.map { it.name }.distinct().size)
            servers.forEach { repo.remove(it.id) }
            repo.refreshWeather(DataCenter.MOSCOW)
        }
        withRepository { repo ->
            assertTrue(repo.observeServers(null, false, ServerSort.ID_DESC).first().isEmpty())
            assertEquals(5.4, repo.observeWeather(DataCenter.MOSCOW).first()!!.temperature, 0.0)
        }
    }

    @Test
    fun transferPersistsBothChangesAndRejectsAnInvalidTarget() = runBlocking {
        withRepository { repo ->
            repo.reset(1)
            repo.reset(2)
            repo.start(1)
            assertFalse(repo.transferLoad(1, 2))
            assertEquals(20, repo.observeServer(1).first()!!.cpuLoad)
            repo.start(2)
            assertTrue(repo.transferLoad(1, 2))
        }
        withRepository { repo ->
            assertEquals(10, repo.observeServer(1).first()!!.cpuLoad)
            assertEquals(30, repo.observeServer(2).first()!!.cpuLoad)
        }
    }

    @Test
    fun summaryAndFilteredSearchFollowChanges() = runBlocking {
        withRepository { repo ->
            val summary = repo.observeSummary()
            val before = summary.first()
            repo.togglePinned(1)
            assertEquals(before.pinned + 1, summary.first().pinned)
            repo.rename(1, "Test-node")
            val matches = repo.observeServers(null, true, ServerSort.NAME_ASC, "test-N")
            assertEquals(1, matches.first().single().id)
            repo.remove(1)
            assertTrue(matches.first().isEmpty())
            assertNull(repo.observeServer(1).first())
            assertEquals(before.total - 1, summary.first().total)
        }
    }

    @Test
    fun migrateFromV1() = runBlocking { checkMigration(1) }

    @Test
    fun migrateFromV2() = runBlocking { checkMigration(2) }

    private suspend fun checkMigration(version: Int) {
        val asset = "${ServerDatabase::class.java.name}/$version.json"
        val json = instrumentation.context.assets.open(asset).bufferedReader().use { it.readText() }
        val schema = JSONObject(json).getJSONObject("database")
        context.openOrCreateDatabase(name, Context.MODE_PRIVATE, null).use { db ->
            val tables = schema.getJSONArray("entities")
            for (i in 0 until tables.length()) {
                val table = tables.getJSONObject(i)
                db.execSQL(table.getString("createSql").replace("\${TABLE_NAME}", table.getString("tableName")))
            }
            val setup = schema.getJSONArray("setupQueries")
            for (i in 0 until setup.length()) db.execSQL(setup.getString(i))
            db.execSQL(
                """INSERT INTO servers (id, name, status, cpuLoad, temperature, version, dataCenter)
                   VALUES (42, 'Saved', 'OFFLINE', 0, 30, 7, 'MOSCOW')"""
            )
            if (version == 2) db.execSQL("UPDATE servers SET isPinned = 1")
            db.execSQL("INSERT INTO weather_cache VALUES ('MOSCOW', -3, 123456)")
            db.version = version
        }
        withRepository { repo ->
            val server = repo.observeServers(null, false, ServerSort.ID_DESC).first().single()
            assertEquals("Saved", server.name)
            assertEquals(7, server.version)
            assertEquals(version == 2, server.isPinned)
            val weather = repo.observeWeather(DataCenter.MOSCOW).first()!!
            assertEquals(-3.0, weather.temperature, 0.0)
            assertEquals(123456L, weather.updatedAtMillis)
        }
    }
}
