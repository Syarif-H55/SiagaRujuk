package com.kukakang.siagarujuk.data.remote

import com.kukakang.siagarujuk.domain.model.Attachment
import com.kukakang.siagarujuk.domain.model.ConsultationCase

/** Hasil pengiriman ke layanan rujukan (simulasi). */
sealed interface RemoteResult {
    data object Success : RemoteResult
    data class Failure(val reason: String) : RemoteResult
}

/**
 * Pengiriman kasus & lampiran ke dokter rujukan. TIDAK ada jaringan nyata (aturan keras #5):
 * semua implementasi adalah simulasi. Pengiriman data kecil didahulukan, lampiran menyusul (M4).
 */
interface RemoteConsultationService {
    /** [fields] = isian kategori. Pengiriman ulang dengan id kasus yang sama harus aman. */
    suspend fun sendCase(case: ConsultationCase, fields: Map<String, String?>): RemoteResult
    suspend fun uploadAttachment(attachment: Attachment): RemoteResult
}
