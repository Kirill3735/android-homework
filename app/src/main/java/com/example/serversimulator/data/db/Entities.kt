package com.example.serversimulator.data.db

import androidx.room3.ColumnInfo
import androidx.room3.Entity
import androidx.room3.PrimaryKey

@Entity(tableName = "servers")
data class ServerEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val name: String,
    val status: String,
    val cpuLoad: Int,
    val temperature: Int,
    val version: Int,
    val dataCenter: String,
    @ColumnInfo(defaultValue = "0")
    val isPinned: Boolean = false,
)

@Entity(tableName = "weather_cache")
data class WeatherCacheEntity(
    @PrimaryKey val dataCenter: String,
    val temperature: Double,
    val updatedAtMillis: Long,
)
