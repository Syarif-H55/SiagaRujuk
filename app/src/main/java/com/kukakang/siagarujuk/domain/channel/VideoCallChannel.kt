package com.kukakang.siagarujuk.domain.channel

import com.kukakang.siagarujuk.domain.model.ConsultationCase

/**
 * Panggilan video langsung (simulasi) — channel terkaya, dicoba pertama.
 * Keberhasilan diatur lewat [succeeds] agar bisa diuji; pada demo nyata hanya berhasil
 * saat sinyal Normal (lihat UI_AND_SEED.md). Perilaku jaringan nyata menyusul di M2.
 */
class VideoCallChannel(
    private val succeeds: Boolean = true,
    private val failureReason: String = "Panggilan video gagal tersambung",
) : CommunicationChannel {

    override val type: ChannelType = ChannelType.VIDEO_CALL

    override suspend fun send(case: ConsultationCase): ChannelResult =
        if (succeeds) ChannelResult.Success else ChannelResult.Failure(failureReason)
}
