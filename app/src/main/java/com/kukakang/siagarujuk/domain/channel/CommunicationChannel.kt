package com.kukakang.siagarujuk.domain.channel

import com.kukakang.siagarujuk.domain.model.ConsultationCase

/** Jenis channel komunikasi ke dokter rujukan, dari paling kaya ke paling ringan. */
enum class ChannelType {
    VIDEO_CALL,
    VIDEO_CLIP,
    VOICE_NOTE,
    TEXT,
}

/** Hasil satu percobaan pengiriman lewat channel. */
sealed interface ChannelResult {
    data object Success : ChannelResult
    data class Failure(val reason: String) : ChannelResult
}

/**
 * Saluran untuk menghubungi dokter rujukan. Implementasi di M1 adalah simulasi
 * (tanpa jaringan nyata). [ContactChainUseCase] menjalankan daftar channel berurutan.
 */
interface CommunicationChannel {
    val type: ChannelType

    /** Mencoba mengirim [case] lewat channel ini. */
    suspend fun send(case: ConsultationCase): ChannelResult
}
