package com.example.serversimulator.ui

import androidx.compose.ui.graphics.Color
import com.example.serversimulator.model.ServerStatus

/** Цвета состояний. Общие для списка и экрана сервера. */
object ServerColors {
    val Warning = Color(0xFFE65100)
    val Error = Color(0xFFB71C1C)
    val Success = Color(0xFF2E7D32)

    private val Offline = Color(0xFFEEEEEE)
    private val Running = Color(0xFFE8F5E9)
    private val Overloaded = Color(0xFFFFF3E0)
    private val Crashed = Color(0xFFFFEBEE)

    fun backgroundFor(status: ServerStatus): Color = when (status) {
        ServerStatus.OFFLINE -> Offline
        ServerStatus.RUNNING -> Running
        ServerStatus.OVERLOADED -> Overloaded
        ServerStatus.CRASHED -> Crashed
    }

    // Особые состояния выделяются цветом текста, остальные остаются обычными
    fun labelFor(status: ServerStatus): Color = when (status) {
        ServerStatus.OVERLOADED -> Warning
        ServerStatus.CRASHED -> Error
        ServerStatus.OFFLINE, ServerStatus.RUNNING -> Color.Unspecified
    }
}
