package com.kukakang.siagarujuk.domain.model

/** Status siklus hidup kasus. Lihat UI_AND_SEED.md. */
enum class CaseStatus {
    DRAFT,
    ANTRE,
    TERKIRIM,
    DIBACA,
    DIBALAS,
}

/** Status pengiriman data/lampiran ke layanan rujukan. */
enum class SyncState {
    MENUNGGU,
    MENGIRIM,
    BERHASIL,
    GAGAL,
}
