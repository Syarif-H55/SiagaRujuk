package com.kukakang.siagarujuk.account

import com.kukakang.siagarujuk.data.DemoAccounts
import com.kukakang.siagarujuk.data.repository.InMemoryAccountRepository
import com.kukakang.siagarujuk.domain.model.ActivityLog
import com.kukakang.siagarujuk.domain.model.LogAction
import com.kukakang.siagarujuk.domain.model.UserRole
import com.kukakang.siagarujuk.domain.usecase.LoginResult
import com.kukakang.siagarujuk.domain.usecase.LoginUseCase
import com.kukakang.siagarujuk.util.PasswordHasher
import com.kukakang.siagarujuk.viewmodel.LoginEvent
import com.kukakang.siagarujuk.viewmodel.LoginViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class AccountTest {

    private val hasher = PasswordHasher(iterations = 10)
    private val repo = InMemoryAccountRepository()
    private val login = LoginUseCase(repo, hasher)

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        runBlocking { DemoAccounts.seedIfEmpty(repo, hasher, now = 1) }
    }

    @After
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun hash_cocokHanyaUntukPasswordYangSama_danSaltBerbeda() {
        val first = hasher.hash("rahasia")
        assertTrue(hasher.verify("rahasia", first))
        assertFalse(hasher.verify("Rahasia", first))
        assertNotEquals(first, hasher.hash("rahasia"))
        assertFalse(first.hash.contains("rahasia"))
    }

    @Test
    fun akunDemo_ketigaPeranBisaMasuk() = runBlocking {
        DemoAccounts.accounts.forEach { demo ->
            val result = login(" ${demo.id.lowercase()} ", demo.password)
            assertEquals(demo.role, (result as LoginResult.Success).user.role)
        }
    }

    @Test
    fun isiAwal_tidakMenimpaPerubahan() = runBlocking {
        val petugas = requireNotNull(repo.getUser("PTG-001"))
        repo.updateUser(petugas.copy(name = "Nama Baru"))
        DemoAccounts.seedIfEmpty(repo, hasher, now = 2)
        assertEquals("Nama Baru", repo.getUser("PTG-001")?.name)
        assertEquals(3, repo.observeUsers().first().size)
    }

    @Test
    fun kredensialSalahDanIdTidakDikenal_hasilnyaSama() = runBlocking {
        assertEquals(LoginResult.WrongCredentials, login("PTG-001", "salah"))
        assertEquals(LoginResult.WrongCredentials, login("XXX-999", "petugas123"))
    }

    @Test
    fun akunNonaktif_ditolak_tanpaMembocorkanStatus() = runBlocking {
        val petugas = requireNotNull(repo.getUser("PTG-001"))
        assertTrue(repo.updateUser(petugas.copy(active = false)))
        assertEquals(LoginResult.Inactive, login("PTG-001", "petugas123"))
        assertEquals(LoginResult.WrongCredentials, login("PTG-001", "salah"))
    }

    @Test
    fun adminAktifTerakhir_tidakBisaDihilangkan() = runBlocking {
        val admin = requireNotNull(repo.getUser("ADM-001"))
        assertFalse(repo.updateUser(admin.copy(active = false)))
        assertFalse(repo.updateUser(admin.copy(role = UserRole.DOKTER)))
        assertTrue(repo.updateUser(admin.copy(name = "Admin Baru")))

        assertTrue(repo.addUser(admin.copy(id = "ADM-002"), hasher.hash("x")))
        assertTrue(repo.updateUser(admin.copy(active = false)))
    }

    @Test
    fun ubahAkun_passwordLamaBertahanKecualiDiganti() = runBlocking {
        val dokter = requireNotNull(repo.getUser("DOK-001"))
        repo.updateUser(dokter.copy(name = "Dokter Baru"))
        assertTrue(login("DOK-001", "dokter123") is LoginResult.Success)
        repo.updateUser(dokter, hasher.hash("baru456"))
        assertEquals(LoginResult.WrongCredentials, login("DOK-001", "dokter123"))
        assertTrue(login("DOK-001", "baru456") is LoginResult.Success)
        assertFalse(repo.addUser(dokter, hasher.hash("x")))
    }

    @Test
    fun log_terbaruDulu() = runBlocking {
        repo.addLog(ActivityLog(1, "A", LogAction.MASUK))
        repo.addLog(ActivityLog(5, "B", LogAction.KELUAR))
        repo.addLog(ActivityLog(5, "C", LogAction.MASUK))
        assertEquals(listOf("C", "B", "A"), repo.observeLogs().first().map { it.actorId })
    }

    @Test
    fun loginViewModel_pesanGagal_laluDibersihkanSaatBerhasil() {
        var result: LoginResult = LoginResult.WrongCredentials
        val vm = LoginViewModel { _, _ -> result }
        vm.onEvent(LoginEvent.Submit)
        assertEquals(null, vm.uiState.value.error)

        vm.onEvent(LoginEvent.DemoChosen("PTG-001", "x"))
        vm.onEvent(LoginEvent.Submit)
        assertEquals("ID Pegawai atau password salah", vm.uiState.value.error)
        assertEquals("PTG-001", vm.uiState.value.userId)

        result = LoginResult.Success(runBlocking { requireNotNull(repo.getUser("PTG-001")) })
        vm.onEvent(LoginEvent.Submit)
        assertEquals("", vm.uiState.value.password)
    }
}
