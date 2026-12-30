package com.kukakang.siagarujuk.domain.model

/**
 * Akun pengguna. [id] adalah ID Pegawai (kode internal, bukan NIK). Password sengaja tidak ada di
 * sini agar tidak ikut terbawa ke UI; lihat `AccountRepository.getPassword`.
 */
data class UserAccount(
    val id: String,
    val name: String,
    val role: UserRole,
    /** null hanya untuk admin. */
    val faskesId: String? = null,
    val active: Boolean = true,
    val createdAtEpochMs: Long,
)

/** Hasil hash password beserta salt-nya (Base64). */
data class PasswordHash(val hash: String, val salt: String)
