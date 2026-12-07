package com.example.serversimulator.data.network

import kotlinx.coroutines.flow.StateFlow

enum class MockNetworkMode(val label: String) {
    NORMAL("Обычный"),
    SLOW("Медленно (3с)"),
    SERVER_ERROR("Ошибка 503"),
    OFFLINE("Нет сети"),
}

interface NetworkModeController {
    val isTestMode: Boolean
    val currentMode: StateFlow<MockNetworkMode>
    fun setMode(mode: MockNetworkMode)
}
