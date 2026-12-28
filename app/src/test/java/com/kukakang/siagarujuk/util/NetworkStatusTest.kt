package com.kukakang.siagarujuk.util

import com.kukakang.siagarujuk.data.remote.FakeRemoteConsultationService
import com.kukakang.siagarujuk.data.remote.NetworkMode
import com.kukakang.siagarujuk.data.remote.OfflineRemoteConsultationService
import com.kukakang.siagarujuk.data.remote.createService
import com.kukakang.siagarujuk.domain.model.NetworkStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class NetworkStatusTest {

    @Test
    fun tidakTersambung_offline() {
        assertEquals(NetworkStatus.OFFLINE, classifyNetwork(connected = false, validated = false, downlinkKbps = 0))
    }

    @Test
    fun belumTervalidasiAtauLambat_lemah() {
        assertEquals(NetworkStatus.LEMAH, classifyNetwork(connected = true, validated = false, downlinkKbps = 50_000))
        assertEquals(NetworkStatus.LEMAH, classifyNetwork(connected = true, validated = true, downlinkKbps = 499))
    }

    @Test
    fun tervalidasiDanCukupCepatAtauTidakDiketahui_online() {
        assertEquals(NetworkStatus.ONLINE, classifyNetwork(connected = true, validated = true, downlinkKbps = 500))
        assertEquals(NetworkStatus.ONLINE, classifyNetwork(connected = true, validated = true, downlinkKbps = 0))
    }

    @Test
    fun modeSimulasi_dipetakanKeLayanan() {
        assertTrue(NetworkMode.NORMAL.createService() is FakeRemoteConsultationService)
        assertTrue(NetworkMode.LEMAH.createService() is FakeRemoteConsultationService)
        assertTrue(NetworkMode.OFFLINE.createService() is OfflineRemoteConsultationService)
    }
}
