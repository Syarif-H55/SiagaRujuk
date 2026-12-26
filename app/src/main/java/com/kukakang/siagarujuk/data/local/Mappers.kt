package com.kukakang.siagarujuk.data.local

import com.kukakang.siagarujuk.domain.model.Attachment
import com.kukakang.siagarujuk.domain.model.ConsultationCase
import com.kukakang.siagarujuk.domain.model.ContactAttempt
import com.kukakang.siagarujuk.domain.model.DoctorReply

// --- ConsultationCase ---
fun ConsultationEntity.toDomain() = ConsultationCase(
    id = id,
    alias = alias,
    category = category,
    complaint = complaint,
    triageLevel = triageLevel,
    status = status,
    syncState = syncState,
    attachmentPath = attachmentPath,
    createdAtEpochMs = createdAtEpochMs,
)

fun ConsultationCase.toEntity() = ConsultationEntity(
    id = id,
    alias = alias,
    category = category,
    complaint = complaint,
    triageLevel = triageLevel,
    status = status,
    syncState = syncState,
    attachmentPath = attachmentPath,
    createdAtEpochMs = createdAtEpochMs,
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
)

fun DoctorReply.toEntity() = DoctorReplyEntity(
    id = id,
    caseId = caseId,
    decision = decision,
    advice = advice,
    createdAtEpochMs = createdAtEpochMs,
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
