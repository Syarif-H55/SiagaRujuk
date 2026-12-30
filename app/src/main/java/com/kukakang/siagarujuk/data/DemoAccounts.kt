package com.kukakang.siagarujuk.data

import com.kukakang.siagarujuk.domain.model.Faskes
import com.kukakang.siagarujuk.domain.model.FaskesType
import com.kukakang.siagarujuk.domain.model.UserAccount
import com.kukakang.siagarujuk.domain.model.UserRole
import com.kukakang.siagarujuk.domain.repository.AccountRepository
import com.kukakang.siagarujuk.util.PasswordHasher
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext

/** Akun demo; password-nya memang ditampilkan di layar masuk untuk penguji. // SIMULASI */
data class DemoAccount(
    val id: String,
    val name: String,
    val role: UserRole,
    val faskesId: String?,
    val password: String,
)

/** Akun dan faskes fiktif dari UI_AND_SEED.md. */
object DemoAccounts {
    val faskes = listOf(
        Faskes("faskes-pkm-1", "Puskesmas Contoh Satu", FaskesType.PUSKESMAS, "Alamat simulasi 1"),
        Faskes("faskes-pkm-2", "Puskesmas Contoh Dua", FaskesType.PUSKESMAS, "Alamat simulasi 2"),
        Faskes("faskes-rs-1", "RS Rujukan Contoh", FaskesType.RUMAH_SAKIT, "Alamat simulasi 3"),
    )

    val accounts = listOf(
        DemoAccount("PTG-001", "Petugas Demo", UserRole.PETUGAS, "faskes-pkm-1", "petugas123"),
        DemoAccount("DOK-001", "Dokter Demo", UserRole.DOKTER, "faskes-rs-1", "dokter123"),
        DemoAccount("ADM-001", "Admin Demo", UserRole.ADMIN, null, "admin123"),
    )

    /**
     * Mengisi database yang masih kosong. Admin dibuat terakhir dan menjadi penanda selesai, sehingga
     * pengisian yang terputus dilanjutkan saat aplikasi dibuka lagi.
     */
    suspend fun seedIfEmpty(
        repository: AccountRepository,
        hasher: PasswordHasher,
        now: Long,
        dispatcher: CoroutineDispatcher = Dispatchers.Default,
    ) {
        if (repository.observeUsers().first().any { it.role == UserRole.ADMIN }) return
        faskes.forEach { repository.saveFaskes(it) }
        accounts.forEach { demo ->
            val password = withContext(dispatcher) { hasher.hash(demo.password) }
            repository.addUser(UserAccount(demo.id, demo.name, demo.role, demo.faskesId, createdAtEpochMs = now), password)
        }
    }
}
