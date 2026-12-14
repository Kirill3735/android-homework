package com.example.serversimulator

import com.example.serversimulator.model.Server
import com.example.serversimulator.model.ServerStatus
import org.junit.Assert.assertEquals
import org.junit.Test

class CoolingTest {
    @Test
    fun airTemperatureIsComparedBeforeRounding() {
        val server = Server(1).start().addLoad().addLoad()
        assertEquals(60, server.coolDown(5.4).temperature)
        assertEquals(50, server.coolDown(5.0).temperature)
        assertEquals(60, server.coolDown().temperature)
    }

    @Test
    fun cpuCrashBelow75NeverHeatsServer() {
        val crashed = Server(1, status = ServerStatus.CRASHED, temperature = 65)
        assertEquals(45, crashed.coolDown(5.4).temperature)
        assertEquals(35, crashed.coolDown(5.0).temperature)
        assertEquals(ServerStatus.OFFLINE, crashed.coolDown().status)
        assertEquals(30, crashed.copy(temperature = 40).coolDown(0.0).temperature)
    }
}
