package com.example.serversimulator.data.db

import android.content.Context
import androidx.room3.AutoMigration
import androidx.room3.Database
import androidx.room3.Room
import androidx.room3.RoomDatabase
import androidx.room3.migration.Migration
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.execSQL
import com.example.serversimulator.data.startServerEntities

@Database(
    entities = [ServerEntity::class, WeatherCacheEntity::class],
    version = 3,
    autoMigrations = [AutoMigration(from = 1, to = 2)],
)
abstract class ServerDatabase : RoomDatabase() {
    abstract fun serverDao(): ServerDao
}

private val migration2To3 = Migration(2, 3) { connection ->
    connection.execSQL(
        """CREATE TABLE weather_cache_new (
            dataCenter TEXT NOT NULL PRIMARY KEY,
            temperature REAL NOT NULL,
            updatedAtMillis INTEGER NOT NULL
        )"""
    )
    connection.execSQL(
        """INSERT INTO weather_cache_new (dataCenter, temperature, updatedAtMillis)
           SELECT dataCenter, temperature, updatedAtMillis FROM weather_cache"""
    )
    connection.execSQL("DROP TABLE weather_cache")
    connection.execSQL("ALTER TABLE weather_cache_new RENAME TO weather_cache")
}

private object InitialServers : RoomDatabase.Callback() {
    override suspend fun onCreate(connection: SQLiteConnection) {
        connection.prepare(
            """INSERT INTO servers (name, status, cpuLoad, temperature, version, dataCenter, isPinned)
               VALUES (?, ?, ?, ?, ?, ?, ?)"""
        ).use { statement ->
            for (server in startServerEntities()) {
                statement.bindText(1, server.name)
                statement.bindText(2, server.status)
                statement.bindLong(3, server.cpuLoad.toLong())
                statement.bindLong(4, server.temperature.toLong())
                statement.bindLong(5, server.version.toLong())
                statement.bindText(6, server.dataCenter)
                statement.bindLong(7, if (server.isPinned) 1L else 0L)
                statement.step()
                statement.reset()
            }
        }
    }
}

fun buildServerDatabase(context: Context, name: String = "server_simulator.db"): ServerDatabase =
    Room.databaseBuilder<ServerDatabase>(context, name)
        .addCallback(InitialServers)
        .addMigrations(migration2To3)
        .build()
