package com.kukakang.siagarujuk.data.repository

import com.kukakang.siagarujuk.domain.model.ActivityLog
import com.kukakang.siagarujuk.domain.model.Faskes
import com.kukakang.siagarujuk.domain.model.PasswordHash
import com.kukakang.siagarujuk.domain.model.UserAccount
import com.kukakang.siagarujuk.domain.model.UserRole
import com.kukakang.siagarujuk.domain.repository.AccountRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update

/** Implementasi [AccountRepository] di memori untuk unit test dan Preview. */
class InMemoryAccountRepository : AccountRepository {

    private data class Stored(val user: UserAccount, val password: PasswordHash)

    private val users = MutableStateFlow<Map<String, Stored>>(emptyMap())
    private val faskes = MutableStateFlow<Map<String, Faskes>>(emptyMap())
    private val logs = MutableStateFlow<List<ActivityLog>>(emptyList())

    override fun observeUsers(): Flow<List<UserAccount>> =
        users.map { map -> map.values.map { it.user }.sortedWith(compareBy({ it.name.lowercase() }, { it.id })) }

    override fun observeUser(id: String): Flow<UserAccount?> = users.map { it[id]?.user }.distinctUntilChanged()

    override suspend fun getUser(id: String): UserAccount? = users.value[id]?.user

    override suspend fun getPassword(userId: String): PasswordHash? = users.value[userId]?.password

    override suspend fun addUser(user: UserAccount, password: PasswordHash): Boolean {
        if (user.id in users.value) return false
        users.update { it + (user.id to Stored(user, password)) }
        return true
    }

    override suspend fun updateUser(user: UserAccount, password: PasswordHash?): Boolean {
        val old = users.value[user.id] ?: return false
        val otherAdmins = users.value.values.count { it.user.id != user.id && it.user.isActiveAdmin }
        if (old.user.isActiveAdmin && !user.isActiveAdmin && otherAdmins == 0) return false
        val updated = Stored(user.copy(createdAtEpochMs = old.user.createdAtEpochMs), password ?: old.password)
        users.update { it + (user.id to updated) }
        return true
    }

    override fun observeFaskes(): Flow<List<Faskes>> =
        faskes.map { map -> map.values.sortedWith(compareBy({ it.name.lowercase() }, { it.id })) }

    override suspend fun saveFaskes(faskes: Faskes) = this.faskes.update { it + (faskes.id to faskes) }

    override fun observeLogs(): Flow<List<ActivityLog>> =
        logs.map { list -> list.sortedWith(compareByDescending<ActivityLog> { it.atEpochMs }.thenByDescending { it.id }) }

    override suspend fun addLog(log: ActivityLog) = logs.update { it + log.copy(id = it.size + 1L) }

    private val UserAccount.isActiveAdmin get() = role == UserRole.ADMIN && active
}
