package com.kukakang.siagarujuk.domain.channel

import com.kukakang.siagarujuk.domain.model.ConsultationCase

/**
 * Panggilan video langsung (simulasi) — channel terkaya, dicoba pertama.
 * [transmit] menentukan hasilnya; di aplikasi hanya berhasil saat sinyal Normal
 * (lihat UI_AND_SEED.md dan `AppContainer`).
 */
class VideoCallChannel(
    private val transmit: suspend (ConsultationCase) -> ChannelResult,
) : CommunicationChannel {

    /** Hasil tetap, untuk pengujian. */
    constructor(
        succeeds: Boolean = true,
        failureReason: String = "Panggilan video gagal tersambung",
    ) : this({ if (succeeds) ChannelResult.Success else ChannelResult.Failure(failureReason) })

    override val type: ChannelType = ChannelType.VIDEO_CALL

    override suspend fun send(case: ConsultationCase): ChannelResult = transmit(case)
}
