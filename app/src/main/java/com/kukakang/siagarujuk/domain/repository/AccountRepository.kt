package com.kukakang.siagarujuk.domain.repository

import com.kukakang.siagarujuk.domain.model.ActivityLog
import com.kukakang.siagarujuk.domain.model.Faskes
import com.kukakang.siagarujuk.domain.model.PasswordHash
import com.kukakang.siagarujuk.domain.model.UserAccount
import kotlinx.coroutines.flow.Flow

/** Akun, faskes, dan log aktivitas. Akun dan faskes tidak bisa dihapus, hanya dinonaktifkan. */
interface AccountRepository {

    fun observeUsers(): Flow<List<UserAccount>>

    fun observeUser(id: String): Flow<UserAccount?>

    suspend fun getUser(id: String): UserAccount?

    suspend fun getPassword(userId: String): PasswordHash?

    /** @return false bila ID sudah dipakai (tidak ada yang diubah). */
    suspend fun addUser(user: UserAccount, password: PasswordHash): Boolean

    /**
     * [password] null = password lama dipertahankan.
     * @return false bila akun tidak ada, atau perubahan ini menghilangkan admin aktif terakhir.
     */
    suspend fun updateUser(user: UserAccount, password: PasswordHash? = null): Boolean

    fun observeFaskes(): Flow<List<Faskes>>

    /** Tambah atau perbarui. */
    suspend fun saveFaskes(faskes: Faskes)

    /** Terbaru dulu. */
    fun observeLogs(): Flow<List<ActivityLog>>

    suspend fun addLog(log: ActivityLog)
}
