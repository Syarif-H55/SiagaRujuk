package com.kukakang.siagarujuk.data

import com.kukakang.siagarujuk.data.remote.FakeNetworkConfig
import com.kukakang.siagarujuk.data.remote.FakeRemoteConsultationService
import com.kukakang.siagarujuk.data.remote.OfflineRemoteConsultationService
import com.kukakang.siagarujuk.data.remote.RemoteResult
import com.kukakang.siagarujuk.domain.model.ConsultationCase
import com.kukakang.siagarujuk.domain.model.EmergencyCategory
import com.kukakang.siagarujuk.domain.model.TriageLevel
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FakeRemoteConsultationServiceTest {

    private val case = ConsultationCase(
        id = "1",
        alias = "Pasien 1",
        category = EmergencyCategory.STROKE,
        complaint = "keluhan",
        triageLevel = TriageLevel.MERAH,
        createdAtEpochMs = 0L,
    )

    @Test
    fun fake_probabilitasGagalNol_selaluSukses() = runTest {
        val svc = FakeRemoteConsultationService(FakeNetworkConfig(failureProbability = 0.0))
        assertEquals(RemoteResult.Success, svc.sendCase(case, emptyMap()))
    }

    @Test
    fun fake_probabilitasGagalSatu_selaluGagal() = runTest {
        val svc = FakeRemoteConsultationService(FakeNetworkConfig(failureProbability = 1.0))
        assertTrue(svc.sendCase(case, emptyMap()) is RemoteResult.Failure)
    }

    @Test
    fun offline_selaluGagal() = runTest {
        val svc = OfflineRemoteConsultationService()
        assertTrue(svc.sendCase(case, emptyMap()) is RemoteResult.Failure)
    }
}
