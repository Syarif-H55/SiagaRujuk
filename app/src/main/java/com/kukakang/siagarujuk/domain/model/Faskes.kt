package com.kukakang.siagarujuk.domain.model

enum class FaskesType {
    PUSKESMAS,
    RUMAH_SAKIT,
}

/** Fasilitas kesehatan (fiktif). */
data class Faskes(
    val id: String,
    val name: String,
    val type: FaskesType,
    val address: String = "",
    val active: Boolean = true,
)
