package com.kukakang.siagarujuk.domain.channel

import com.kukakang.siagarujuk.domain.model.ConsultationCase

/**
 * Pengiriman klip video rekaman (simulasi) — fallback setelah panggilan video gagal.
 * [succeeds] mengatur keberhasilan untuk keperluan uji.
 */
class VideoClipChannel(
    private val succeeds: Boolean = true,
    private val failureReason: String = "Pengiriman klip video gagal",
) : CommunicationChannel {

    override val type: ChannelType = ChannelType.VIDEO_CLIP

    override suspend fun send(case: ConsultationCase): ChannelResult =
        if (succeeds) ChannelResult.Success else ChannelResult.Failure(failureReason)
}
