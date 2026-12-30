package com.kukakang.siagarujuk.viewmodel

import com.kukakang.siagarujuk.data.DemoAccounts
import com.kukakang.siagarujuk.data.repository.InMemoryAccountRepository
import com.kukakang.siagarujuk.data.repository.InMemoryConsultationRepository
import com.kukakang.siagarujuk.domain.model.CaseStatus
import com.kukakang.siagarujuk.domain.model.ConsultationCase
import com.kukakang.siagarujuk.domain.model.EmergencyCategory
import com.kukakang.siagarujuk.domain.model.FaskesType
import com.kukakang.siagarujuk.domain.model.LogAction
import com.kukakang.siagarujuk.domain.model.NetworkCondition
import com.kukakang.siagarujuk.domain.model.NetworkStatus
import com.kukakang.siagarujuk.domain.model.TriageLevel
import com.kukakang.siagarujuk.domain.model.UserRole
import com.kukakang.siagarujuk.ui.navigation.Routes
import com.kukakang.siagarujuk.ui.navigation.isAllowed
import com.kukakang.siagarujuk.util.PasswordHasher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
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
class AdminViewModelsTest {

    private val hasher = PasswordHasher(iterations = 10)
    private val accounts = InMemoryAccountRepository()
    private val logs = mutableListOf<Pair<LogAction, String>>()
    private val log: suspend (LogAction, String) -> Unit = { action, detail -> logs += action to detail }

    private fun case(id: String, triage: TriageLevel, status: CaseStatus) = ConsultationCase(
        id = id, alias = "Pasien $id", category = EmergencyCategory.TRAUMA, complaint = "Jatuh",
        triageLevel = triage, status = status, createdAtEpochMs = 0, createdBy = "PTG-001", faskesId = "faskes-pkm-1",
    )

    private val cases = InMemoryConsultationRepository(
        listOf(
            case("A", TriageLevel.MERAH, CaseStatus.DIBALAS),
            case("B", TriageLevel.MERAH, CaseStatus.TERKIRIM),
            case("C", TriageLevel.HIJAU, CaseStatus.ANTRE),
        ),
    )

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        runBlocking { DemoAccounts.seedIfEmpty(accounts, hasher, now = 1) }
    }

    @After
    fun tearDown() = Dispatchers.resetMain()

    private fun userForm(id: String?) =
        UserFormViewModel(id, accounts, hasher, log, now = { 5 }, hashDispatcher = UnconfinedTestDispatcher())

    @Test
    fun pengguna_cariDanSaring() {
        val vm = UserManagementViewModel(accounts)
        assertEquals(3, vm.uiState.value.users.size)
        vm.onEvent(UserManagementEvent.QueryChanged(" dok-0 "))
        assertEquals(listOf("DOK-001"), vm.uiState.value.users.map { it.user.id })
        assertEquals("RS Rujukan Contoh", vm.uiState.value.users.single().faskesName)
        vm.onEvent(UserManagementEvent.RoleChanged(UserRole.ADMIN))
        assertTrue(vm.uiState.value.users.isEmpty())
    }

    @Test
    fun tambahPengguna_validasiLaluTersimpan() {
        val vm = userForm(null)
        vm.onEvent(UserFormEvent.UserIdChanged("a!"))
        vm.onEvent(UserFormEvent.PasswordChanged("12345"))
        vm.onEvent(UserFormEvent.Submit)
        with(vm.uiState.value) {
            listOf(userIdError, nameError, faskesError, passwordError).forEach { assertNotNull(it) }
            assertFalse(isSaved)
        }
        vm.onEvent(UserFormEvent.UserIdChanged("ptg-002"))
        vm.onEvent(UserFormEvent.NameChanged(" Budi "))
        vm.onEvent(UserFormEvent.FaskesChanged("faskes-rs-1"))
        vm.onEvent(UserFormEvent.PasswordChanged("rahasia1"))
        vm.onEvent(UserFormEvent.Submit)
        assertEquals("Pilih faskes", vm.uiState.value.faskesError) // petugas tidak boleh di rumah sakit

        vm.onEvent(UserFormEvent.FaskesChanged("faskes-pkm-2"))
        vm.onEvent(UserFormEvent.Submit)
        assertTrue(vm.uiState.value.isSaved)
        assertEquals("Budi", runBlocking { accounts.getUser("PTG-002") }?.name)
        assertEquals(LogAction.PENGGUNA_DITAMBAH, logs.single().first)
        assertFalse(logs.single().second.contains("rahasia1"))
    }

    @Test
    fun idGanda_ditolak() {
        val vm = userForm(null)
        vm.onEvent(UserFormEvent.RoleChanged(UserRole.ADMIN))
        vm.onEvent(UserFormEvent.UserIdChanged("PTG-001"))
        vm.onEvent(UserFormEvent.NameChanged("X"))
        vm.onEvent(UserFormEvent.PasswordChanged("rahasia1"))
        vm.onEvent(UserFormEvent.Submit)
        assertEquals("ID Pegawai sudah dipakai", vm.uiState.value.userIdError)
        assertTrue(logs.isEmpty())
    }

    @Test
    fun ubahPengguna_idTetap_passwordKosongDipertahankan() = runBlocking {
        val before = accounts.getPassword("DOK-001")
        val vm = userForm("DOK-001")
        vm.onEvent(UserFormEvent.UserIdChanged("LAIN"))
        vm.onEvent(UserFormEvent.NameChanged("Dokter Baru"))
        vm.onEvent(UserFormEvent.ActiveChanged(false))
        vm.onEvent(UserFormEvent.Submit)
        val saved = accounts.getUser("DOK-001")
        assertEquals("Dokter Baru" to false, saved?.name to saved?.active)
        assertEquals(before, accounts.getPassword("DOK-001"))
        assertEquals("DOK-001 (DOKTER, nonaktif)", logs.single().second)
    }

    @Test
    fun adminTerakhir_ditolakDenganPesan() {
        val vm = userForm("ADM-001")
        vm.onEvent(UserFormEvent.ActiveChanged(false))
        vm.onEvent(UserFormEvent.Submit)
        assertTrue(vm.uiState.value.message.orEmpty().startsWith("Admin aktif terakhir"))
        assertFalse(vm.uiState.value.isSaved)
        assertTrue(logs.isEmpty())
    }

    @Test
    fun faskes_tambahUbahDanJenisTerkunciBilaDipakai() {
        val vm = FaskesManagementViewModel(accounts, log, newId = { "baru" })
        vm.onEvent(FaskesManagementEvent.AddClicked)
        vm.onEvent(FaskesManagementEvent.SaveClicked)
        assertEquals("Nama wajib diisi", vm.uiState.value.draft?.error)
        vm.onEvent(FaskesManagementEvent.DraftChanged(FaskesDraft(name = "puskesmas contoh satu")))
        vm.onEvent(FaskesManagementEvent.SaveClicked)
        assertEquals("Nama sudah dipakai", vm.uiState.value.draft?.error)
        vm.onEvent(FaskesManagementEvent.DraftChanged(FaskesDraft(name = "Puskesmas Tiga")))
        vm.onEvent(FaskesManagementEvent.SaveClicked)
        assertNull(vm.uiState.value.draft)
        assertEquals(4, vm.uiState.value.rows.size)

        val used = vm.uiState.value.rows.first { it.faskes.id == "faskes-pkm-1" }
        assertEquals(1, used.userCount)
        vm.onEvent(FaskesManagementEvent.EditClicked(used.faskes))
        val draft = requireNotNull(vm.uiState.value.draft)
        vm.onEvent(FaskesManagementEvent.DraftChanged(draft.copy(type = FaskesType.RUMAH_SAKIT)))
        vm.onEvent(FaskesManagementEvent.SaveClicked)
        assertNotNull(vm.uiState.value.draft?.error)
        vm.onEvent(FaskesManagementEvent.DraftChanged(draft.copy(active = false)))
        vm.onEvent(FaskesManagementEvent.SaveClicked)
        assertEquals(listOf(LogAction.FASKES_DITAMBAH, LogAction.FASKES_DIUBAH), logs.map { it.first })
    }

    @Test
    fun arsip_hanyaKasusDibalas_danHilangDariBerandaSertaKotakMasuk() = runBlocking {
        val network = flowOf(NetworkCondition(NetworkStatus.ONLINE))
        val vm = AdminCaseViewModel(cases, accounts, log)
        val home = CaseListViewModel(cases, network, flowOf(true)) {}
        val inbox = DoctorInboxViewModel(cases, network, flowOf(0L))
        val before = requireNotNull(cases.getCase("A"))
        assertEquals("Petugas Demo · Puskesmas Contoh Satu", vm.uiState.value.rows.first().origin)

        vm.onEvent(AdminCaseEvent.ArchiveChanged(requireNotNull(cases.getCase("B")), true))
        assertTrue(logs.isEmpty())
        vm.onEvent(AdminCaseEvent.ArchiveChanged(before, true))
        assertEquals(before.copy(archived = true), cases.getCase("A")) // isi klinis tidak berubah
        assertEquals(setOf("B", "C"), home.uiState.value.cases.map { it.id }.toSet())
        assertTrue(inbox.uiState.value.replied.isEmpty())

        vm.onEvent(AdminCaseEvent.FilterChanged(CaseFilter(showArchived = true)))
        assertEquals(listOf("A"), vm.uiState.value.rows.map { it.case.id })
        vm.onEvent(AdminCaseEvent.ArchiveChanged(before, false))
        assertEquals(3, home.uiState.value.cases.size)
        assertEquals(listOf(LogAction.KASUS_DIARSIPKAN, LogAction.KASUS_DIPULIHKAN), logs.map { it.first })
    }

    @Test
    fun kelolaKasus_saringanDigabung() {
        val vm = AdminCaseViewModel(cases, accounts, log)
        vm.onEvent(AdminCaseEvent.FilterChanged(CaseFilter(query = "pasien", triage = TriageLevel.MERAH, status = CaseStatus.TERKIRIM)))
        assertEquals(listOf("B"), vm.uiState.value.rows.map { it.case.id })
    }

    @Test
    fun dasbor_menghitungKasusAktif_danHapusPerluKonfirmasi() = runBlocking {
        cases.setArchived("A", true)
        var deletes = 0
        var load: suspend () -> Int = { 10 }
        val vm = AdminDashboardViewModel(cases, TestDataActions({ load() }, { deletes++ }))
        with(vm.uiState.value) {
            assertEquals(2 to 1, total to archived)
            assertEquals(mapOf(TriageLevel.MERAH to 1, TriageLevel.HIJAU to 1), byTriage)
        }
        vm.onEvent(AdminDashboardEvent.DeleteConfirmed)
        assertEquals(0, deletes)
        vm.onEvent(AdminDashboardEvent.DeleteRequested)
        vm.onEvent(AdminDashboardEvent.DeleteConfirmed)
        assertEquals(1, deletes)
        vm.onEvent(AdminDashboardEvent.LoadSamples)
        assertEquals("10 kasus contoh ditambahkan", vm.uiState.value.message)
        load = { error("penuh") }
        vm.onEvent(AdminDashboardEvent.LoadSamples)
        assertEquals("Gagal, silakan coba lagi", vm.uiState.value.message)
    }

    @Test
    fun log_menampilkanNamaPelaku() = runBlocking {
        accounts.addLog(com.kukakang.siagarujuk.domain.model.ActivityLog(1, "ADM-001", LogAction.MASUK))
        assertEquals("Admin Demo", ActivityLogViewModel(accounts).uiState.first().rows.single().actorName)
    }

    @Test
    fun layar_dibatasiPerPeran() {
        assertTrue(isAllowed(Routes.ADMIN_USER_FORM, UserRole.ADMIN))
        assertFalse(isAllowed(Routes.ADMIN_CASES, UserRole.DOKTER))
        assertFalse(isAllowed(Routes.DOCTOR_CASE, UserRole.PETUGAS))
        assertTrue(isAllowed(Routes.CASE_DETAIL, UserRole.PETUGAS))
        assertFalse(isAllowed(Routes.HOME, UserRole.ADMIN))
        UserRole.entries.forEach { assertTrue(isAllowed(Routes.SETTINGS, it)) }
    }
}
