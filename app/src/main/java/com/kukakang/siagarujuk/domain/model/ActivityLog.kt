package com.kukakang.siagarujuk.domain.model

enum class LogAction {
    MASUK,
    KELUAR,
    KASUS_DIBUAT,
    BALASAN_DIKIRIM,
    KASUS_DIARSIPKAN,
    KASUS_DIPULIHKAN,
    PENGGUNA_DITAMBAH,
    PENGGUNA_DIUBAH,
    FASKES_DITAMBAH,
    FASKES_DIUBAH,
    DATA_CONTOH_DIMUAT,
    DATA_UJI_DIHAPUS,
}

/** Satu kejadian. [detail] tidak boleh memuat password atau isi klinis. */
data class ActivityLog(
    val atEpochMs: Long,
    val actorId: String,
    val action: LogAction,
    val detail: String = "",
    val id: Long = 0,
)
