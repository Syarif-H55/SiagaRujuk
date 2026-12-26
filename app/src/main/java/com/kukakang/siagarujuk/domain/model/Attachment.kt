package com.kukakang.siagarujuk.domain.model

/** Jenis lampiran. Disimpan di penyimpanan khusus aplikasi (tanpa izin storage). */
enum class AttachmentType {
    FOTO,
    KLIP,
    VOICE_NOTE,
}

/**
 * Lampiran milik sebuah kasus. [path] menunjuk file di penyimpanan internal aplikasi.
 */
data class Attachment(
    val id: String,
    val caseId: String,
    val type: AttachmentType,
    val path: String,
    val createdAtEpochMs: Long,
    val durationMs: Long? = null,
    val uploadState: SyncState = SyncState.MENUNGGU,
)
