package com.kukakang.siagarujuk.data.repository

import com.kukakang.siagarujuk.data.local.AccountDao
import com.kukakang.siagarujuk.data.local.toDomain
import com.kukakang.siagarujuk.data.local.toEntity
import com.kukakang.siagarujuk.domain.model.ActivityLog
import com.kukakang.siagarujuk.domain.model.Faskes
import com.kukakang.siagarujuk.domain.model.PasswordHash
import com.kukakang.siagarujuk.domain.model.UserAccount
import com.kukakang.siagarujuk.domain.repository.AccountRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/** Implementasi [AccountRepository] berbasis Room. */
internal class RoomAccountRepository(private val dao: AccountDao) : AccountRepository {

    override fun observeUsers(): Flow<List<UserAccount>> =
        dao.observeUsers().map { list -> list.map { it.toDomain() } }

    override fun observeUser(id: String): Flow<UserAccount?> = dao.observeUser(id).map { it?.toDomain() }

    override suspend fun getUser(id: String): UserAccount? = dao.getUser(id)?.toDomain()

    override suspend fun getPassword(userId: String): PasswordHash? =
        dao.getUser(userId)?.let { PasswordHash(it.passwordHash, it.passwordSalt) }

    override suspend fun addUser(user: UserAccount, password: PasswordHash): Boolean =
        dao.insertUser(user.toEntity(password)) != -1L

    override suspend fun updateUser(user: UserAccount, password: PasswordHash?): Boolean =
        dao.updateUserKeepingAdmin(user.id) { old ->
            user.copy(createdAtEpochMs = old.createdAtEpochMs)
                .toEntity(password ?: PasswordHash(old.passwordHash, old.passwordSalt))
        }

    override fun observeFaskes(): Flow<List<Faskes>> =
        dao.observeFaskes().map { list -> list.map { it.toDomain() } }

    override suspend fun saveFaskes(faskes: Faskes) = dao.upsertFaskes(faskes.toEntity())

    override fun observeLogs(): Flow<List<ActivityLog>> =
        dao.observeLogs().map { list -> list.map { it.toDomain() } }

    override suspend fun addLog(log: ActivityLog) = dao.insertLog(log.toEntity())
}
