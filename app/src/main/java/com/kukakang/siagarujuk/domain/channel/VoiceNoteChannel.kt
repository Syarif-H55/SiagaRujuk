package com.kukakang.siagarujuk.domain.channel

import com.kukakang.siagarujuk.domain.model.ConsultationCase

/**
 * Pengiriman pesan suara (simulasi) — fallback setelah klip video gagal.
 * [succeeds] mengatur keberhasilan untuk keperluan uji.
 */
class VoiceNoteChannel(
    private val succeeds: Boolean = true,
    private val failureReason: String = "Pengiriman voice note gagal",
) : CommunicationChannel {

    override val type: ChannelType = ChannelType.VOICE_NOTE

    override suspend fun send(case: ConsultationCase): ChannelResult =
        if (succeeds) ChannelResult.Success else ChannelResult.Failure(failureReason)
}
