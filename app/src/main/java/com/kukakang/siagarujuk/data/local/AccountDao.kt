package com.kukakang.siagarujuk.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import androidx.room.Upsert
import com.kukakang.siagarujuk.domain.model.UserRole
import kotlinx.coroutines.flow.Flow

@Dao
interface AccountDao {

    // --- user_account ---
    @Query("SELECT * FROM user_account ORDER BY name COLLATE NOCASE, id")
    fun observeUsers(): Flow<List<UserAccountEntity>>

    @Query("SELECT * FROM user_account WHERE id = :id")
    fun observeUser(id: String): Flow<UserAccountEntity?>

    @Query("SELECT * FROM user_account WHERE id = :id")
    suspend fun getUser(id: String): UserAccountEntity?

    /** @return -1 bila ID sudah ada. */
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertUser(user: UserAccountEntity): Long

    @Update
    suspend fun updateUser(user: UserAccountEntity): Int

    @Query("SELECT COUNT(*) FROM user_account WHERE role = 'ADMIN' AND active = 1 AND id != :exceptId")
    suspend fun countOtherActiveAdmins(exceptId: String): Int

    /** Pemeriksaan admin terakhir dan penyimpanan dalam SATU transaksi. */
    @Transaction
    suspend fun updateUserKeepingAdmin(id: String, change: (UserAccountEntity) -> UserAccountEntity): Boolean {
        val old = getUser(id) ?: return false
        val new = change(old)
        val losesAdmin = old.isActiveAdmin && !new.isActiveAdmin
        if (losesAdmin && countOtherActiveAdmins(id) == 0) return false
        return updateUser(new) == 1
    }

    // --- faskes ---
    @Query("SELECT * FROM faskes ORDER BY name COLLATE NOCASE, id")
    fun observeFaskes(): Flow<List<FaskesEntity>>

    @Upsert
    suspend fun upsertFaskes(faskes: FaskesEntity)

    // --- activity_log ---
    @Query("SELECT * FROM activity_log ORDER BY atEpochMs DESC, rowId DESC")
    fun observeLogs(): Flow<List<ActivityLogEntity>>

    @Insert
    suspend fun insertLog(log: ActivityLogEntity)
}

private val UserAccountEntity.isActiveAdmin get() = role == UserRole.ADMIN && active
