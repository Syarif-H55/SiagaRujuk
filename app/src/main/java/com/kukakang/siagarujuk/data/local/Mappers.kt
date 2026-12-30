package com.kukakang.siagarujuk.data.local

import com.kukakang.siagarujuk.domain.model.Attachment
import com.kukakang.siagarujuk.domain.model.AttachmentType
import com.kukakang.siagarujuk.domain.model.ConsultationCase
import com.kukakang.siagarujuk.domain.model.ContactAttempt
import com.kukakang.siagarujuk.domain.model.DoctorReply

// --- Lampiran utama (nilai turunan) ---

/**
 * Lampiran utama sebuah kasus = FOTO pertama (paling awal dibuat), atau null bila belum ada
 * foto. Tabel `attachment` adalah sumber kebenaran; `ConsultationCase.attachmentPath` HANYA
 * diisi lewat fungsi ini dan tidak pernah disimpan.
 */
fun primaryAttachmentPath(attachments: List<Attachment>): String? =
    attachments
        .filter { it.type == AttachmentType.FOTO }
        .minByOrNull { it.createdAtEpochMs }
        ?.path

// --- ConsultationCase ---
fun CaseWithAttachments.toDomain(): ConsultationCase = ConsultationCase(
    id = consultation.id,
    alias = consultation.alias,
    category = consultation.category,
    complaint = consultation.complaint,
    triageLevel = consultation.triageLevel,
    status = consultation.status,
    syncState = consultation.syncState,
    attachmentPath = primaryAttachmentPath(attachments.map { it.toDomain() }),
    createdAtEpochMs = consultation.createdAtEpochMs,
    createdBy = consultation.createdBy,
    faskesId = consultation.faskesId,
    archived = consultation.archived,
)

/** [ConsultationCase.attachmentPath] sengaja diabaikan: nilainya turunan dari tabel attachment. */
fun ConsultationCase.toEntity() = ConsultationEntity(
    id = id,
    alias = alias,
    category = category,
    complaint = complaint,
    triageLevel = triageLevel,
    status = status,
    syncState = syncState,
    createdAtEpochMs = createdAtEpochMs,
    createdBy = createdBy,
    faskesId = faskesId,
    archived = archived,
)

// --- Attachment ---
fun AttachmentEntity.toDomain() = Attachment(
    id = id,
    caseId = caseId,
    type = type,
    path = path,
    createdAtEpochMs = createdAtEpochMs,
    durationMs = durationMs,
    uploadState = uploadState,
)

fun Attachment.toEntity() = AttachmentEntity(
    id = id,
    caseId = caseId,
    type = type,
    path = path,
    createdAtEpochMs = createdAtEpochMs,
    durationMs = durationMs,
    uploadState = uploadState,
)

// --- DoctorReply ---
fun DoctorReplyEntity.toDomain() = DoctorReply(
    id = id,
    caseId = caseId,
    decision = decision,
    advice = advice,
    createdAtEpochMs = createdAtEpochMs,
    doctorId = doctorId,
)

fun DoctorReply.toEntity() = DoctorReplyEntity(
    id = id,
    caseId = caseId,
    decision = decision,
    advice = advice,
    createdAtEpochMs = createdAtEpochMs,
    doctorId = doctorId,
)

// --- ContactAttempt (caseId tidak ada di model domain, disuntik saat memetakan) ---
fun ContactAttemptEntity.toDomain() = ContactAttempt(
    channel = channel,
    status = status,
    startedAtEpochMs = startedAtEpochMs,
    reason = reason,
)

fun ContactAttempt.toEntity(caseId: String) = ContactAttemptEntity(
    caseId = caseId,
    channel = channel,
    status = status,
    startedAtEpochMs = startedAtEpochMs,
    reason = reason,
)
