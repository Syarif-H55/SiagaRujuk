package com.kukakang.siagarujuk.worker

import com.kukakang.siagarujuk.data.remote.FakeNetworkConfig
import com.kukakang.siagarujuk.data.remote.FakeRemoteConsultationService
import com.kukakang.siagarujuk.data.remote.OfflineRemoteConsultationService
import com.kukakang.siagarujuk.data.remote.RemoteConsultationService
import com.kukakang.siagarujuk.data.repository.InMemoryConsultationRepository
import com.kukakang.siagarujuk.domain.model.CaseStatus
import com.kukakang.siagarujuk.domain.model.ConsultationCase
import com.kukakang.siagarujuk.domain.model.DoctorDecision
import com.kukakang.siagarujuk.domain.model.EmergencyCategory
import com.kukakang.siagarujuk.domain.model.TriageLevel
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DoctorReplySenderTest {

    private val repo = InMemoryConsultationRepository(
        listOf(
            ConsultationCase(
                id = "1",
                alias = "1",
                category = EmergencyCategory.TRAUMA,
                complaint = "",
                triageLevel = TriageLevel.MERAH,
                status = CaseStatus.DIBACA,
                createdAtEpochMs = 0,
            ),
        ),
    )
    private val log = mutableListOf<String>()
    private val notifier = object : SyncNotifier {
        override fun caseSent(case: ConsultationCase) = Unit
        override fun caseFailed(case: ConsultationCase) = Unit
        override fun caseReplied(case: ConsultationCase) { log += "notif ${case.id}" }
    }
    private val goodRemote = FakeRemoteConsultationService(FakeNetworkConfig(failureProbability = 0.0))

    private fun sender(remote: RemoteConsultationService = goodRemote, offline: Boolean = false) = DoctorReplySender(
        repository = repo,
        remote = remote,
        notifier = notifier,
        isOffline = { offline },
        cancelSimulatedReply = { log += "batal $it" },
        currentDoctorId = { "DOK-001" },
        now = { 7 },
    )

    @Test
    fun berhasil_membatalkanSimulasi_menyimpan_memberiTahuPetugas() = runTest {
        assertEquals(SendReplyOutcome.TERKIRIM, sender().send("1", DoctorDecision.OBSERVASI, " Pantau GCS "))
        assertEquals(CaseStatus.DIBALAS, repo.getCase("1")?.status)
        val reply = repo.getDoctorReplies("1").single()
        assertEquals(DoctorDecision.OBSERVASI to "Pantau GCS", reply.decision to reply.advice)
        assertEquals("DOK-001", reply.doctorId)
        assertEquals(listOf("batal 1", "notif 1"), log)
    }

    @Test
    fun gagalAtauOffline_tidakMengubahApaPun() = runTest {
        assertEquals(SendReplyOutcome.GAGAL, sender(offline = true).send("1", DoctorDecision.RUJUK, ""))
        assertEquals(
            SendReplyOutcome.GAGAL,
            sender(OfflineRemoteConsultationService()).send("1", DoctorDecision.RUJUK, ""),
        )
        assertEquals(CaseStatus.DIBACA, repo.getCase("1")?.status)
        assertTrue(log.isEmpty())
    }

    @Test
    fun setelahManual_balasanSimulasiDitolak() = runTest {
        sender().send("1", DoctorDecision.RUJUK, "Saran dokter")
        assertTrue(DoctorReplyFetcher(repo, goodRemote, notifier).fetch("1"))
        assertEquals("Saran dokter", repo.getDoctorReplies("1").single().advice)
        assertEquals(1, log.count { it == "notif 1" })
    }

    /** Simulasi tersimpan tepat saat balasan dokter sedang dikirim. */
    @Test
    fun simulasiMendahuluiSaatMengirim_tetapSatuBalasan() = runTest {
        val racing = object : RemoteConsultationService by goodRemote {
            override suspend fun sendReply(caseId: String, reply: com.kukakang.siagarujuk.domain.model.DoctorReply) =
                goodRemote.sendReply(caseId, reply).also {
                    repo.saveDoctorReply(reply.copy(id = "simulasi", advice = "(Simulasi)"))
                }
        }
        assertEquals(SendReplyOutcome.SUDAH_DIBALAS, sender(racing).send("1", DoctorDecision.RUJUK, "x"))
        assertEquals("(Simulasi)", repo.getDoctorReplies("1").single().advice)
        assertTrue("notif 1" !in log)
        assertEquals(SendReplyOutcome.SUDAH_DIBALAS, sender().send("1", DoctorDecision.RUJUK, "x"))
    }
}
