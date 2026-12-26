package com.kukakang.siagarujuk.domain.model

import com.kukakang.siagarujuk.domain.channel.ChannelType

/** Hasil satu tahap pada rantai kontak (satu per [ChannelType] yang dicoba). */
enum class ContactAttemptStatus {
    BERHASIL,
    GAGAL,
    DILEWATI,
}

/** Catatan satu percobaan menghubungi dokter lewat sebuah channel. */
data class ContactAttempt(
    val channel: ChannelType,
    val status: ContactAttemptStatus,
    val startedAtEpochMs: Long,
    val reason: String? = null,
)
