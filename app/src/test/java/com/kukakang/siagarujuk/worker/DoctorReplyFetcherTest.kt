package com.kukakang.siagarujuk.worker

import com.kukakang.siagarujuk.data.remote.FakeNetworkConfig
import com.kukakang.siagarujuk.data.remote.FakeRemoteConsultationService
import com.kukakang.siagarujuk.data.remote.OfflineRemoteConsultationService
import com.kukakang.siagarujuk.data.remote.RemoteConsultationService
import com.kukakang.siagarujuk.data.repository.InMemoryConsultationRepository
import com.kukakang.siagarujuk.domain.model.CaseStatus
import com.kukakang.siagarujuk.domain.model.ConsultationCase
import com.kukakang.siagarujuk.domain.model.EmergencyCategory
import com.kukakang.siagarujuk.domain.model.TriageLevel
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DoctorReplyFetcherTest {

    private fun case(id: String, status: CaseStatus = CaseStatus.TERKIRIM) = ConsultationCase(
        id = id,
        alias = id,
        category = EmergencyCategory.TRAUMA,
        complaint = "",
        triageLevel = TriageLevel.MERAH,
        status = status,
        createdAtEpochMs = 0,
    )

    private val repo = InMemoryConsultationRepository(listOf(case("1"), case("contoh-1"), case("antre", CaseStatus.ANTRE)))
    private val log = mutableListOf<String>()
    private val notifier = object : SyncNotifier {
        override fun caseSent(case: ConsultationCase) = Unit
        override fun caseFailed(case: ConsultationCase) = Unit
        override fun caseReplied(case: ConsultationCase) { log += "balas ${case.id}" }
        override fun samplesChanged(samples: List<ConsultationCase>) { log += "ringkasan ${samples.size}" }
    }

    private fun fetcher(remote: RemoteConsultationService = FakeRemoteConsultationService()) =
        DoctorReplyFetcher(repo, remote, notifier)

    @Test
    fun balasan_statusDibalas_hanyaSekali() = runTest {
        assertTrue(fetcher().fetch("1"))
        assertEquals(CaseStatus.DIBALAS, repo.getCase("1")?.status)

        assertTrue(fetcher().fetch("1"))
        assertEquals(1, repo.getDoctorReplies("1").size)
        assertEquals(listOf("balas 1"), log)
    }

    @Test
    fun jeda10Sampai30Detik_bisaDiatur() = runTest {
        assertEquals(5L, FakeRemoteConsultationService(FakeNetworkConfig(minReplyDelayMs = 5, maxReplyDelayMs = 5)).replyDelayMs())
        val delays = List(500) { FakeRemoteConsultationService().replyDelayMs() }
        assertTrue(delays.all { it in 10_000..30_000 })
        assertTrue(delays.max() - delays.min() > 10_000)
    }

    @Test
    fun peranDokterAktif_simulasiDijeda() = runTest {
        assertTrue(DoctorReplyFetcher(repo, FakeRemoteConsultationService(), notifier, isPaused = { true }).fetch("1"))
        assertEquals(CaseStatus.TERKIRIM, repo.getCase("1")?.status)
        assertTrue(log.isEmpty())
    }

    @Test
    fun offline_dicobaLagi_statusTetap() = runTest {
        assertFalse(fetcher(OfflineRemoteConsultationService()).fetch("1"))
        assertEquals(CaseStatus.TERKIRIM, repo.getCase("1")?.status)
    }

    @Test
    fun dataContoh_memakaiRingkasan() = runTest {
        fetcher().fetch("contoh-1")
        assertEquals(listOf("ringkasan 1"), log)
    }

    @Test
    fun kasusDihapusSaatMengambil_tanpaBalasanDanNotifikasi() = runTest {
        val fake = FakeRemoteConsultationService()
        val remote = object : RemoteConsultationService by fake {
            override suspend fun requestReply(case: ConsultationCase, fields: Map<String, String?>) =
                fake.requestReply(case, fields).also { repo.deleteAllCases() }
        }
        assertTrue(fetcher(remote).fetch("1"))
        assertTrue(repo.getDoctorReplies("1").isEmpty())
        assertTrue(log.isEmpty())
    }

    @Test
    fun kasusBelumTerkirim_tidakDibalas() = runTest {
        assertTrue(fetcher().fetch("antre"))
        assertTrue(repo.getDoctorReplies("antre").isEmpty())
    }
}
