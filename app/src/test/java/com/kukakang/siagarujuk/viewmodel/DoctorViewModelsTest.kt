package com.kukakang.siagarujuk.viewmodel

import com.kukakang.siagarujuk.data.repository.InMemoryConsultationRepository
import com.kukakang.siagarujuk.domain.model.Attachment
import com.kukakang.siagarujuk.domain.model.AttachmentType
import com.kukakang.siagarujuk.domain.model.CaseStatus
import com.kukakang.siagarujuk.domain.model.ConsultationCase
import com.kukakang.siagarujuk.domain.model.DoctorDecision
import com.kukakang.siagarujuk.domain.model.EmergencyCategory
import com.kukakang.siagarujuk.domain.model.SyncState
import com.kukakang.siagarujuk.domain.model.TriageLevel
import com.kukakang.siagarujuk.worker.SendReplyOutcome
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class DoctorViewModelsTest {

    @Before
    fun setup() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After
    fun tearDown() = Dispatchers.resetMain()

    private fun case(id: String, level: TriageLevel, createdAt: Long, status: CaseStatus = CaseStatus.TERKIRIM) =
        ConsultationCase(
            id = id,
            alias = id,
            category = EmergencyCategory.TRAUMA,
            complaint = "",
            triageLevel = level,
            status = status,
            createdAtEpochMs = createdAt,
        )

    @Test
    fun kotakMasuk_urutTriaseLaluTerlama_tanpaYangBelumTerkirim() = runTest {
        val repo = InMemoryConsultationRepository(
            listOf(
                case("hijau-lama", TriageLevel.HIJAU, 0),
                case("merah-baru", TriageLevel.MERAH, 120_000),
                case("kuning", TriageLevel.KUNING, 60_000, CaseStatus.DIBACA),
                case("merah-lama", TriageLevel.MERAH, 60_000),
                case("antre", TriageLevel.MERAH, 0, CaseStatus.ANTRE),
                case("draf", TriageLevel.MERAH, 0, CaseStatus.DRAFT),
                case("dibalas", TriageLevel.MERAH, 0, CaseStatus.DIBALAS),
            ),
        )
        val state = DoctorInboxViewModel(repo, emptyFlow(), flowOf(180_000L)).uiState.value
        assertEquals(listOf("merah-lama", "merah-baru", "kuning", "hijau-lama"), state.waiting.map { it.id })
        assertEquals(listOf(2L, 1L, 2L, 3L), state.waiting.map { it.waitingMinutes })
        assertEquals(listOf(true, true, false, true), state.waiting.map { it.isNew })
        assertEquals(listOf("dibalas"), state.replied.map { it.id })
    }

    @Test
    fun membukaKasus_menandaiDibaca_hanyaLampiranYangSampai() = runTest {
        val repo = InMemoryConsultationRepository(listOf(case("1", TriageLevel.MERAH, 0)))
        repo.addAttachment(Attachment("a", "1", AttachmentType.FOTO, "/a", 1, uploadState = SyncState.BERHASIL))
        repo.addAttachment(Attachment("b", "1", AttachmentType.KLIP, "/b", 1))
        val vm = DoctorCaseViewModel("1", repo) { _, _, _ -> SendReplyOutcome.TERKIRIM }
        assertEquals(CaseStatus.DIBACA, repo.getCase("1")?.status)
        assertEquals(listOf("a"), vm.uiState.value.attachments.map { it.id })
        assertEquals(1, vm.uiState.value.pendingAttachments)
    }

    @Test
    fun kirim_butuhKeputusan_gagalMempertahankanIsian() = runTest {
        val repo = InMemoryConsultationRepository(listOf(case("1", TriageLevel.MERAH, 0)))
        val sent = mutableListOf<Pair<DoctorDecision, String>>()
        val vm = DoctorCaseViewModel("1", repo) { _, decision, advice ->
            sent += decision to advice
            SendReplyOutcome.GAGAL
        }
        vm.onEvent(DoctorCaseEvent.AdviceChanged("Pasang infus"))
        assertFalse(vm.uiState.value.canSend)
        vm.onEvent(DoctorCaseEvent.Send)
        assertTrue(sent.isEmpty())

        vm.onEvent(DoctorCaseEvent.DecisionChanged(DoctorDecision.RUJUK))
        vm.onEvent(DoctorCaseEvent.Send)
        assertEquals(listOf(DoctorDecision.RUJUK to "Pasang infus"), sent)
        assertEquals("Pasang infus", vm.uiState.value.advice)
        assertTrue(vm.uiState.value.canSend)
        assertTrue(vm.uiState.value.message.orEmpty().contains("gagal"))
    }
}
