package com.kukakang.siagarujuk.domain.channel

import com.kukakang.siagarujuk.domain.model.ConsultationCase

/**
 * Pengiriman pesan suara (simulasi) — fallback setelah klip video gagal.
 * [transmit] mengirim rekaman yang sudah diambil petugas.
 */
class VoiceNoteChannel(
    private val transmit: suspend (ConsultationCase) -> ChannelResult,
) : CommunicationChannel {

    /** Hasil tetap, untuk pengujian. */
    constructor(
        succeeds: Boolean = true,
        failureReason: String = "Pengiriman voice note gagal",
    ) : this({ if (succeeds) ChannelResult.Success else ChannelResult.Failure(failureReason) })

    override val type: ChannelType = ChannelType.VOICE_NOTE

    override suspend fun send(case: ConsultationCase): ChannelResult = transmit(case)
}
