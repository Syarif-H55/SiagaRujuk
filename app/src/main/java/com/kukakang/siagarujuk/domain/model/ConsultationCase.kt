package com.kukakang.siagarujuk.domain.model

/**
 * Kasus konsultasi gawat darurat (simulasi). Satu kasus = satu pasien yang dikonsultasikan.
 *
 * [attachmentPath] adalah NILAI TURUNAN hanya-baca: path FOTO pertama dari tabel `attachment`,
 * diisi oleh repository saat membaca. Nilai yang diberikan saat menyimpan selalu diabaikan.
 * Untuk menambah lampiran gunakan `ConsultationRepository.addAttachment`.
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
    /** ID Pegawai pembuat; null = data contoh. */
    val createdBy: String? = null,
    /** Faskes asal saat kasus dibuat; null = data contoh. */
    val faskesId: String? = null,
    val archived: Boolean = false,
)
