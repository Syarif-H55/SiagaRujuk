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
    suspend fun run(
        case: ConsultationCase,
        skip: Set<ChannelType> = emptySet(),
    ): ContactChainResult {
        val attempts = mutableListOf<ContactAttempt>()
        for (channel in channels) {
            if (channel.type in skip) {
                attempts += ContactAttempt(channel.type, ContactAttemptStatus.DILEWATI, now())
                continue
            }
            when (val result = channel.send(case)) {
                is ChannelResult.Success -> {
                    attempts += ContactAttempt(channel.type, ContactAttemptStatus.BERHASIL, now())
                    return ContactChainResult(attempts, channel.type)
                }
                is ChannelResult.Failure -> {
                    attempts += ContactAttempt(
                        channel.type,
                        ContactAttemptStatus.GAGAL,
                        now(),
                        result.reason,
                    )
                }
            }
        }
        return ContactChainResult(attempts, succeededVia = null)
    }
}
