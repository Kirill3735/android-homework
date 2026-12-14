package com.example.serversimulator.model

enum class ServerSort(val label: String) {
    ID_DESC("Сначала новые"),
    TEMP_DESC("Горячие"),
    CPU_DESC("Высокий CPU"),
    NAME_ASC("По имени"),
}

data class CachedWeather(
    val temperature: Double,
    val updatedAtMillis: Long,
)

data class ServerSummary(val total: Int, val running: Int, val pinned: Int)
