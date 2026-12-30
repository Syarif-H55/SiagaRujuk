package com.kukakang.siagarujuk.data

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.kukakang.siagarujuk.data.local.AppDatabase
import com.kukakang.siagarujuk.data.repository.RoomAccountRepository
import com.kukakang.siagarujuk.domain.usecase.LoginResult
import com.kukakang.siagarujuk.domain.usecase.LoginUseCase
import com.kukakang.siagarujuk.util.PasswordHasher
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class RoomAccountRepositoryTest {

    private lateinit var db: AppDatabase
    private lateinit var repo: RoomAccountRepository
    private val hasher = PasswordHasher()

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).build()
        repo = RoomAccountRepository(db.accountDao())
        runBlocking { DemoAccounts.seedIfEmpty(repo, hasher, now = 1) }
    }

    @After
    fun tearDown() = db.close()

    @Test
    fun akunDemo_tersimpanDanBisaMasuk() = runBlocking {
        assertEquals(3, repo.observeFaskes().first().size)
        val result = LoginUseCase(repo, hasher)("dok-001", "dokter123")
        assertEquals("faskes-rs-1", (result as LoginResult.Success).user.faskesId)
    }

    @Test
    fun adminTerakhirTerlindungi_danIdGandaDitolak() = runBlocking {
        val admin = requireNotNull(repo.getUser("ADM-001"))
        assertFalse(repo.updateUser(admin.copy(active = false)))
        assertTrue(requireNotNull(repo.getUser("ADM-001")).active)
        assertFalse(repo.addUser(admin.copy(name = "Lain"), hasher.hash("x")))
        assertEquals("Admin Demo", repo.getUser("ADM-001")?.name)
    }

    @Test
    fun ubahFaskes_tidakMemutusAkun() = runBlocking {
        val faskes = repo.observeFaskes().first().first { it.id == "faskes-pkm-1" }
        repo.saveFaskes(faskes.copy(name = "Nama Baru", active = false))
        assertEquals("faskes-pkm-1", repo.getUser("PTG-001")?.faskesId)
    }
}
