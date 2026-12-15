package com.ttop.audiodeck.playback.cast

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class LocalCastMediaServerTest {

    @Test
    fun `prefers wlan over other LAN interfaces and ignores VPN or cellular`() {
        val selected = LocalCastMediaServer.selectCastIpv4Host(
            listOf(
                "tun0" to "10.8.0.2",
                "rmnet_data0" to "10.120.1.5",
                "eth0" to "192.168.1.20",
                "wlan0" to "192.168.1.42"
            )
        )
        assertEquals("192.168.1.42", selected)
    }

    @Test
    fun `falls back to ethernet when wlan is unavailable`() {
        val selected = LocalCastMediaServer.selectCastIpv4Host(
            listOf(
                "wg0" to "10.0.0.2",
                "eth0" to "192.168.0.15"
            )
        )
        assertEquals("192.168.0.15", selected)
    }

    @Test
    fun `returns null when only VPN or cellular interfaces exist`() {
        val selected = LocalCastMediaServer.selectCastIpv4Host(
            listOf(
                "tun0" to "10.8.0.2",
                "wg0" to "10.0.0.2",
                "rmnet_data1" to "10.100.2.3",
                "p2p-wlan0-0" to "192.168.49.1"
            )
        )
        assertNull(selected)
    }
}
