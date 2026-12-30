package com.kukakang.siagarujuk.domain.model

/** Keputusan dokter rujukan atas sebuah kasus. */
enum class DoctorDecision {
    RUJUK,
    OBSERVASI,
    PERLU_DATA_TAMBAHAN,
}

/** Balasan dokter (simulasi) untuk sebuah kasus. */
data class DoctorReply(
    val id: String,
    val caseId: String,
    val decision: DoctorDecision,
    val advice: String,
    val createdAtEpochMs: Long,
    /** ID Pegawai dokter; null = balasan simulasi. */
    val doctorId: String? = null,
)
