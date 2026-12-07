package com.example.serversimulator.data.db

import android.content.Context
import androidx.room3.AutoMigration
import androidx.room3.Database
import androidx.room3.Room
import androidx.room3.RoomDatabase

@Database(
    entities = [ServerEntity::class, WeatherCacheEntity::class],
    version = 2,
    autoMigrations = [AutoMigration(from = 1, to = 2)],
)
abstract class ServerDatabase : RoomDatabase() {
    abstract fun serverDao(): ServerDao
}

fun buildServerDatabase(context: Context): ServerDatabase =
    Room.databaseBuilder<ServerDatabase>(context, "server_simulator.db").build()
