package com.kukakang.siagarujuk.domain.model

/**
 * Kasus konsultasi gawat darurat (simulasi). Satu kasus = satu pasien yang dikonsultasikan.
 * Field dapat bertambah pada milestone data (Room, M2).
 */
data class ConsultationCase(
    val id: String,
    val alias: String,
    val category: EmergencyCategory,
    val complaint: String,
    val triageLevel: TriageLevel,
    val status: CaseStatus = CaseStatus.DRAFT,
    val syncState: SyncState = SyncState.MENUNGGU,
    val attachmentPath: String? = null,
    val createdAtEpochMs: Long,
)
