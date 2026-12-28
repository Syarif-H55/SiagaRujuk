package com.kukakang.siagarujuk.domain.channel

import com.kukakang.siagarujuk.domain.model.ConsultationCase

/**
 * Pengiriman klip video rekaman (simulasi) — fallback setelah panggilan video gagal.
 * [transmit] mengirim rekaman yang sudah diambil petugas.
 */
class VideoClipChannel(
    private val transmit: suspend (ConsultationCase) -> ChannelResult,
) : CommunicationChannel {

    /** Hasil tetap, untuk pengujian. */
    constructor(
        succeeds: Boolean = true,
        failureReason: String = "Pengiriman klip video gagal",
    ) : this({ if (succeeds) ChannelResult.Success else ChannelResult.Failure(failureReason) })

    override val type: ChannelType = ChannelType.VIDEO_CLIP

    override suspend fun send(case: ConsultationCase): ChannelResult = transmit(case)
}
