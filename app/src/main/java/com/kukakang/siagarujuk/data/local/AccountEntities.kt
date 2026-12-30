package com.kukakang.siagarujuk.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.kukakang.siagarujuk.domain.model.ActivityLog
import com.kukakang.siagarujuk.domain.model.Faskes
import com.kukakang.siagarujuk.domain.model.FaskesType
import com.kukakang.siagarujuk.domain.model.LogAction
import com.kukakang.siagarujuk.domain.model.PasswordHash
import com.kukakang.siagarujuk.domain.model.UserAccount
import com.kukakang.siagarujuk.domain.model.UserRole

@Entity(tableName = "faskes")
data class FaskesEntity(
    @PrimaryKey val id: String,
    val name: String,
    val type: FaskesType,
    val address: String,
    val active: Boolean,
)

@Entity(
    tableName = "user_account",
    foreignKeys = [
        ForeignKey(entity = FaskesEntity::class, parentColumns = ["id"], childColumns = ["faskesId"]),
    ],
    indices = [Index("faskesId")],
)
data class UserAccountEntity(
    @PrimaryKey val id: String,
    val name: String,
    val role: UserRole,
    val faskesId: String?,
    val passwordHash: String,
    val passwordSalt: String,
    val active: Boolean,
    val createdAtEpochMs: Long,
)

@Entity(tableName = "activity_log", indices = [Index("atEpochMs")])
data class ActivityLogEntity(
    @PrimaryKey(autoGenerate = true) val rowId: Long = 0,
    val atEpochMs: Long,
    val actorId: String,
    val action: LogAction,
    val detail: String,
)

fun FaskesEntity.toDomain() = Faskes(id, name, type, address, active)

fun Faskes.toEntity() = FaskesEntity(id, name, type, address, active)

fun UserAccountEntity.toDomain() = UserAccount(id, name, role, faskesId, active, createdAtEpochMs)

fun UserAccount.toEntity(password: PasswordHash) = UserAccountEntity(
    id = id,
    name = name,
    role = role,
    faskesId = faskesId,
    passwordHash = password.hash,
    passwordSalt = password.salt,
    active = active,
    createdAtEpochMs = createdAtEpochMs,
)

fun ActivityLogEntity.toDomain() = ActivityLog(atEpochMs, actorId, action, detail, rowId)

fun ActivityLog.toEntity() = ActivityLogEntity(atEpochMs = atEpochMs, actorId = actorId, action = action, detail = detail)
