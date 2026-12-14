package com.example.serversimulator

import com.example.serversimulator.model.Server
import com.example.serversimulator.model.ServerStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class TransferTest {
    private val source = Server(1).start()
    private val target = Server(2).start()

    @Test
    fun transfersOnlyAvailableLoad() {
        val (from, to) = requireNotNull(source.transferLoadTo(target))
        assertEquals(10, from.cpuLoad)
        assertEquals(30, to.cpuLoad)
        assertNull(from.transferLoadTo(to))
    }

    @Test
    fun balancesCpuButKeepsOverloadAt70Degrees() {
        val hot = source.addLoad().addLoad()
        val (from, to) = requireNotNull(hot.transferLoadTo(target))
        assertEquals(50, from.cpuLoad)
        assertEquals(50, to.cpuLoad)
        assertEquals(70, from.temperature)
        assertEquals(ServerStatus.OVERLOADED, from.status)
        assertEquals(ServerStatus.RUNNING, to.status)
    }

    @Test
    fun rejectsInvalidTargets() {
        assertNull(source.transferLoadTo(source))
        assertNull(source.transferLoadTo(target.reset()))
        assertNull(source.transferLoadTo(target.addLoad().addLoad()))
    }
}
