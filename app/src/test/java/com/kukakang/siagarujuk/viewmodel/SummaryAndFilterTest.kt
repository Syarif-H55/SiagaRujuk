package com.kukakang.siagarujuk.viewmodel

import com.kukakang.siagarujuk.data.DemoAccounts
import com.kukakang.siagarujuk.data.repository.InMemoryAccountRepository
import com.kukakang.siagarujuk.data.repository.InMemoryConsultationRepository
import com.kukakang.siagarujuk.domain.model.CaseStatus
import com.kukakang.siagarujuk.domain.model.ConsultationCase
import com.kukakang.siagarujuk.domain.model.DoctorDecision
import com.kukakang.siagarujuk.domain.model.DoctorReply
import com.kukakang.siagarujuk.domain.model.EmergencyCategory
import com.kukakang.siagarujuk.domain.model.TriageLevel
import com.kukakang.siagarujuk.util.PasswordHasher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/** Ringkasan, saringan, nama petugas/dokter, dan pembagian bagian formulir (M10). */
@OptIn(ExperimentalCoroutinesApi::class)
class SummaryAndFilterTest {

    private val accounts = InMemoryAccountRepository()

    private fun case(id: String, triage: TriageLevel, status: CaseStatus, by: String? = "PTG-001") = ConsultationCase(
        id = id, alias = "Pasien $id", category = EmergencyCategory.TRAUMA, complaint = "Jatuh",
        triageLevel = triage, status = status, createdAtEpochMs = 0,
        createdBy = by, faskesId = by?.let { "faskes-pkm-2" },
    )

    private val cases = InMemoryConsultationRepository(
        listOf(
            case("A", TriageLevel.MERAH, CaseStatus.DIBALAS),
            case("B", TriageLevel.MERAH, CaseStatus.TERKIRIM),
            case("C", TriageLevel.HIJAU, CaseStatus.DIBACA, by = null),
        ),
    )

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        runBlocking { DemoAccounts.seedIfEmpty(accounts, PasswordHasher(iterations = 10), now = 1) }
    }

    @After
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun beranda_jumlahTetapSaatDisaring() {
        val vm = CaseListViewModel(cases, emptyFlow(), flowOf(true)) {}
        fun visible() = vm.uiState.value.visibleCases.map { it.id }.toSet()
        assertEquals(setOf("A", "B", "C"), visible())
        vm.onEvent(CaseListEvent.FilterChanged(ReplyFilter.DIBALAS))
        assertEquals(setOf("A"), visible())
        vm.onEvent(CaseListEvent.FilterChanged(ReplyFilter.MENUNGGU))
        assertEquals(setOf("B", "C"), visible())
        assertEquals(2 to 1, vm.uiState.value.waitingCount to vm.uiState.value.repliedCount)
    }

    @Test
    fun kotakMasuk_saringanTriaseDanAsal() {
        val vm = DoctorInboxViewModel(cases, emptyFlow(), flowOf(0L), accounts.observeDirectory())
        assertEquals(
            listOf("Petugas Demo · Puskesmas Contoh Dua", "Data contoh"),
            vm.uiState.value.waiting.map { it.origin },
        )
        vm.onEvent(DoctorInboxEvent.TriageChanged(TriageLevel.HIJAU))
        assertEquals(listOf("C"), vm.uiState.value.visibleWaiting.map { it.id })
        assertTrue(vm.uiState.value.visibleReplied.isEmpty())
        assertEquals(2, vm.uiState.value.waiting.size)
    }

    @Test
    fun namaDokterPadaBalasan() = runBlocking {
        val directory = accounts.observeDirectory().first()
        fun reply(doctorId: String?) = DoctorReply("r", "A", DoctorDecision.RUJUK, "", 1, doctorId)
        assertEquals("Dokter Demo · RS Rujukan Contoh", directory.authorOf(reply("DOK-001")))
        assertEquals("Balasan simulasi", directory.authorOf(reply(null)))
        assertEquals("DOK-099", directory.authorOf(reply("DOK-099")))
        assertEquals(directory, CaseDetailViewModel("A", cases, flowOf(directory)).uiState.value.directory)
    }

    @Test
    fun formulir_tiapKategoriPunyaKetigaBagian() {
        EmergencyCategory.entries.forEach { category ->
            val sections = CaseFormFields.forCategory(category).map { it.section }.toSet()
            assertEquals(category.name, FormSection.entries.toSet(), sections)
        }
    }
}
