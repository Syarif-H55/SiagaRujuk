package com.kukakang.siagarujuk.viewmodel

import com.kukakang.siagarujuk.data.repository.InMemoryConsultationRepository
import com.kukakang.siagarujuk.domain.model.CaseStatus
import com.kukakang.siagarujuk.domain.model.ConsultationCase
import com.kukakang.siagarujuk.domain.model.EmergencyCategory
import com.kukakang.siagarujuk.domain.model.SyncState
import com.kukakang.siagarujuk.domain.model.TriageLevel
import com.kukakang.siagarujuk.domain.model.UserAccount
import com.kukakang.siagarujuk.domain.model.UserRole
import com.kukakang.siagarujuk.domain.repository.ConsultationRepository
import java.time.Clock
import java.time.LocalDateTime
import java.time.ZoneOffset
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class CaseFormViewModelTest {

    private val now = LocalDateTime.of(2026, 12, 27, 10, 0)
    private val clock = Clock.fixed(now.toInstant(ZoneOffset.UTC), ZoneOffset.UTC)
    private lateinit var repo: InMemoryConsultationRepository

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        repo = InMemoryConsultationRepository()
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun vm(category: EmergencyCategory) =
        CaseFormViewModel(category, repo, clock, newId = { "kasus-1" })

    private fun CaseFormViewModel.set(key: String, value: String?) =
        onEvent(CaseFormEvent.FieldChanged(key, value))

    @Test
    fun formKosong_hijauTapiDataBelumLengkap() {
        val state = vm(EmergencyCategory.NYERI_DADA).uiState.value
        assertEquals(TriageLevel.HIJAU, state.triageLevel)
        assertTrue(state.isDataIncomplete)
        assertTrue(state.missingFieldLabels.contains("SpO2 (%)"))
        assertFalse(state.hasBlockingErrors)
    }

    @Test
    fun triaseHidup_berubahSaatIsianBerubah() {
        val vm = vm(EmergencyCategory.NYERI_DADA)
        vm.set("sbp", "85")
        assertEquals(TriageLevel.MERAH, vm.uiState.value.triageLevel)
        vm.set("sbp", "120")
        assertEquals(TriageLevel.HIJAU, vm.uiState.value.triageLevel)
    }

    @Test
    fun stroke_jamDikonversiDiViewModel() {
        val vm = vm(EmergencyCategory.STROKE)
        vm.set("facialDroop", "true")
        // Onset tidak diketahui + CPSS positif ⇒ KUNING.
        assertEquals(TriageLevel.KUNING, vm.uiState.value.triageLevel)
        assertTrue(vm.uiState.value.missingFieldLabels.contains("Jam terakhir terlihat normal"))

        vm.set(CaseFormFields.KEY_LKW_TIME, "08:00") // 2 jam lalu ⇒ MERAH (kasus uji #1)
        assertEquals(TriageLevel.MERAH, vm.uiState.value.triageLevel)
        assertFalse(vm.uiState.value.isDataIncomplete)

        vm.set(CaseFormFields.KEY_LKW_PREVIOUS_DAY, "true") // 26 jam ⇒ KUNING (kasus uji #2)
        assertEquals(TriageLevel.KUNING, vm.uiState.value.triageLevel)
    }

    @Test
    fun stroke_formatJamSalah_errorDanMemblokir() {
        val vm = vm(EmergencyCategory.STROKE)
        vm.set(CaseFormFields.KEY_LKW_TIME, "jam 8")
        assertNotNull(vm.uiState.value.fieldErrors[CaseFormFields.KEY_LKW_TIME])
        assertTrue(vm.uiState.value.hasBlockingErrors)
    }

    @Test
    fun angkaTidakValid_errorFormat() {
        val vm = vm(EmergencyCategory.TRAUMA)
        vm.set("gcs", "dua belas")
        assertEquals("Harus berupa bilangan bulat", vm.uiState.value.fieldErrors["gcs"])
    }

    @Test
    fun diLuarRentang_ditolakSaatSimpan() = runTest {
        val vm = vm(EmergencyCategory.TRAUMA)
        vm.set("sbp", "400")
        assertTrue(vm.uiState.value.vitalErrors.any { it.startsWith("SBP") })
        vm.onEvent(CaseFormEvent.Submit)
        assertNull(vm.uiState.value.savedCaseId)
        assertNull(repo.getCase("kasus-1"))
    }

    @Test
    fun simpan_statusAntreDanIsianTersimpan() = runTest {
        val vm = vm(EmergencyCategory.TRAUMA)
        vm.onEvent(CaseFormEvent.AliasChanged("Pasien C-01"))
        vm.onEvent(CaseFormEvent.ComplaintChanged("KLL motor"))
        vm.set("mechanism", "KLL_MOTOR")
        vm.set("gcs", "12")

        vm.onEvent(CaseFormEvent.Submit)

        assertEquals("kasus-1", vm.uiState.value.savedCaseId)
        val saved = repo.getCase("kasus-1")
        assertNotNull(saved)
        assertEquals("Pasien C-01", saved?.alias)
        assertEquals(CaseStatus.ANTRE, saved?.status)
        assertEquals(SyncState.MENUNGGU, saved?.syncState)
        assertEquals(TriageLevel.MERAH, saved?.triageLevel)
        assertEquals(now.toInstant(ZoneOffset.UTC).toEpochMilli(), saved?.createdAtEpochMs)
        val fields = repo.getAssessmentFields("kasus-1")
        assertEquals("KLL_MOTOR", fields["mechanism"])
        assertEquals("12", fields["gcs"])
        assertNull(fields["sbp"])
    }

    @Test
    fun simpanDenganIsianKosong_tetapBoleh() = runTest {
        val vm = vm(EmergencyCategory.IBU_BAYI)
        vm.onEvent(CaseFormEvent.Submit)
        val saved = repo.getCase("kasus-1")
        assertEquals(CaseFormViewModel.DEFAULT_ALIAS, saved?.alias)
        assertEquals(CaseStatus.ANTRE, saved?.status)
    }

    @Test
    fun stroke_yangDisimpanJamSejakBukanJamDinding() = runTest {
        val vm = vm(EmergencyCategory.STROKE)
        vm.set(CaseFormFields.KEY_LKW_TIME, "08:30")
        vm.onEvent(CaseFormEvent.Submit)
        val fields = repo.getAssessmentFields("kasus-1")
        assertEquals("1.5", fields[CaseFormFields.KEY_HOURS_SINCE_LKW])
        assertFalse(fields.containsKey(CaseFormFields.KEY_LKW_TIME))
        assertFalse(fields.containsKey(CaseFormFields.KEY_LKW_PREVIOUS_DAY))
    }

    @Test
    fun simpanGagalLaluDiulang_satuKasusDenganIdSama() = runTest {
        var failNext = true
        val flaky = object : ConsultationRepository by repo {
            override suspend fun saveCaseWithFields(case: ConsultationCase, fields: Map<String, String?>) {
                if (failNext) {
                    failNext = false
                    throw IllegalStateException("disk penuh")
                }
                repo.saveCaseWithFields(case, fields)
            }
        }
        var counter = 0
        val vm = CaseFormViewModel(EmergencyCategory.TRAUMA, flaky, clock, newId = { "kasus-${++counter}" })
        vm.set("gcs", "12")

        vm.onEvent(CaseFormEvent.Submit)
        assertTrue(vm.uiState.value.saveError.orEmpty().contains("disk penuh"))
        assertNull(vm.uiState.value.savedCaseId)
        assertFalse(vm.uiState.value.isSaving)
        assertTrue(repo.observeCases().first().isEmpty())

        vm.onEvent(CaseFormEvent.Submit)
        assertEquals("kasus-1", vm.uiState.value.savedCaseId)
        assertNull(vm.uiState.value.saveError)
        assertEquals(listOf("kasus-1"), repo.observeCases().first().map { it.id })
        assertEquals("12", repo.getAssessmentFields("kasus-1")["gcs"])
    }

    @Test
    fun simpan_mencatatPembuatDanFaskesAsal() = runTest {
        val petugas = UserAccount("PTG-001", "Petugas", UserRole.PETUGAS, "pkm-1", createdAtEpochMs = 0)
        val created = mutableListOf<String>()
        val vm = CaseFormViewModel(
            EmergencyCategory.TRAUMA, repo, clock,
            currentUser = { petugas }, onCreated = { created += it.id }, newId = { "kasus-1" },
        )
        vm.onEvent(CaseFormEvent.Submit)
        val saved = repo.getCase("kasus-1")
        assertEquals("PTG-001" to "pkm-1", saved?.createdBy to saved?.faskesId)
        assertEquals(listOf("kasus-1"), created)
    }

    @Test
    fun pengirimanDijadwalkanHanyaSetelahTersimpan() = runTest {
        var requests = 0
        val vm = CaseFormViewModel(EmergencyCategory.TRAUMA, repo, clock, requestSync = { requests++ })
        vm.set("sbp", "400")
        vm.onEvent(CaseFormEvent.Submit)
        assertEquals(0, requests)
        vm.set("sbp", "120")
        vm.onEvent(CaseFormEvent.Submit)
        assertEquals(1, requests)
    }
}
