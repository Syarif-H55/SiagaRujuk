package com.kukakang.siagarujuk.data.local

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Relation
import com.kukakang.siagarujuk.domain.channel.ChannelType
import com.kukakang.siagarujuk.domain.model.AttachmentType
import com.kukakang.siagarujuk.domain.model.CaseStatus
import com.kukakang.siagarujuk.domain.model.ContactAttemptStatus
import com.kukakang.siagarujuk.domain.model.DoctorDecision
import com.kukakang.siagarujuk.domain.model.EmergencyCategory
import com.kukakang.siagarujuk.domain.model.SyncState
import com.kukakang.siagarujuk.domain.model.TriageLevel

/**
 * Tabel utama kasus konsultasi.
 *
 * Sengaja TIDAK punya kolom attachmentPath: tabel `attachment` adalah satu-satunya sumber
 * kebenaran lampiran. `ConsultationCase.attachmentPath` diturunkan di mapper (lihat
 * [primaryAttachmentPath]) sehingga tidak mungkin ditulis langsung.
 */
@Entity(tableName = "consultation")
data class ConsultationEntity(
    @PrimaryKey val id: String,
    val alias: String,
    val category: EmergencyCategory,
    val complaint: String,
    val triageLevel: TriageLevel,
    val status: CaseStatus,
    val syncState: SyncState,
    val createdAtEpochMs: Long,
    val createdBy: String?,
    val faskesId: String?,
    val archived: Boolean,
)

/** Kasus beserta seluruh lampirannya (relasi 1-n ke tabel `attachment`). */
data class CaseWithAttachments(
    @Embedded val consultation: ConsultationEntity,
    @Relation(parentColumn = "id", entityColumn = "caseId")
    val attachments: List<AttachmentEntity>,
)

/** Isian per-kategori disimpan sebagai pasangan kunci/nilai milik satu kasus. */
@Entity(
    tableName = "assessment_field",
    foreignKeys = [
        ForeignKey(
            entity = ConsultationEntity::class,
            parentColumns = ["id"],
            childColumns = ["caseId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("caseId")],
)
data class AssessmentFieldEntity(
    @PrimaryKey(autoGenerate = true) val rowId: Long = 0,
    val caseId: String,
    val key: String,
    val value: String?,
)

@Entity(
    tableName = "attachment",
    foreignKeys = [
        ForeignKey(
            entity = ConsultationEntity::class,
            parentColumns = ["id"],
            childColumns = ["caseId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("caseId")],
)
data class AttachmentEntity(
    @PrimaryKey val id: String,
    val caseId: String,
    val type: AttachmentType,
    val path: String,
    val createdAtEpochMs: Long,
    val durationMs: Long?,
    val uploadState: SyncState,
)

@Entity(
    tableName = "doctor_reply",
    foreignKeys = [
        ForeignKey(
            entity = ConsultationEntity::class,
            parentColumns = ["id"],
            childColumns = ["caseId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("caseId")],
)
data class DoctorReplyEntity(
    @PrimaryKey val id: String,
    val caseId: String,
    val decision: DoctorDecision,
    val advice: String,
    val createdAtEpochMs: Long,
    val doctorId: String?,
)

@Entity(
    tableName = "contact_attempt",
    foreignKeys = [
        ForeignKey(
            entity = ConsultationEntity::class,
            parentColumns = ["id"],
            childColumns = ["caseId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("caseId")],
)
data class ContactAttemptEntity(
    @PrimaryKey(autoGenerate = true) val rowId: Long = 0,
    val caseId: String,
    val channel: ChannelType,
    val status: ContactAttemptStatus,
    val startedAtEpochMs: Long,
    val reason: String?,
)
