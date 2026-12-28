package com.kukakang.siagarujuk.domain.usecase

import com.kukakang.siagarujuk.domain.channel.ChannelResult
import com.kukakang.siagarujuk.domain.channel.ChannelType
import com.kukakang.siagarujuk.domain.channel.CommunicationChannel
import com.kukakang.siagarujuk.domain.model.ConsultationCase
import com.kukakang.siagarujuk.domain.model.ContactAttempt
import com.kukakang.siagarujuk.domain.model.ContactAttemptStatus

/** Hasil keseluruhan menjalankan rantai kontak. */
data class ContactChainResult(
    val attempts: List<ContactAttempt>,
    val succeededVia: ChannelType?,
) {
    val succeeded: Boolean get() = succeededVia != null
}

/**
 * Menjalankan daftar [CommunicationChannel] berurutan (dari terkaya ke teks) sampai satu
 * berhasil. Channel pada [skip] dilewati (tombol "Lewati tahap ini" di UI). Setiap tahap
 * dicatat sebagai [ContactAttempt].
 *
 * [now] disuntik agar waktu dapat ditentukan saat pengujian.
 */
class ContactChainUseCase(
    private val channels: List<CommunicationChannel>,
    private val now: () -> Long = System::currentTimeMillis,
) {
    /** Urutan tahap untuk ditampilkan. */
    val stages: List<ChannelType> = channels.map { it.type }

    suspend fun run(
        case: ConsultationCase,
        skip: Set<ChannelType> = emptySet(),
    ): ContactChainResult {
        val attempts = mutableListOf<ContactAttempt>()
        for (type in stages) {
            val attempt = runStage(case, type, skip = type in skip)
            attempts += attempt
            if (attempt.status == ContactAttemptStatus.BERHASIL) return ContactChainResult(attempts, type)
        }
        return ContactChainResult(attempts, succeededVia = null)
    }

    /**
     * Menjalankan SATU tahap. Dipakai layar kontak, karena klip dan voice note harus menunggu
     * petugas merekam sebelum tahapnya bisa dijalankan.
     */
    suspend fun runStage(case: ConsultationCase, type: ChannelType, skip: Boolean = false): ContactAttempt {
        if (skip) return ContactAttempt(type, ContactAttemptStatus.DILEWATI, now())
        val channel = requireNotNull(channels.firstOrNull { it.type == type }) { "Tahap $type tidak ada di rantai" }
        return when (val result = channel.send(case)) {
            is ChannelResult.Success -> ContactAttempt(type, ContactAttemptStatus.BERHASIL, now())
            is ChannelResult.Failure -> ContactAttempt(type, ContactAttemptStatus.GAGAL, now(), result.reason)
        }
    }
}
