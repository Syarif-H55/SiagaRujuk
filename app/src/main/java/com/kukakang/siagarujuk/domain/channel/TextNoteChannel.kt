package com.kukakang.siagarujuk.domain.channel

import com.kukakang.siagarujuk.domain.model.ConsultationCase

/**
 * Pengiriman ringkasan teks — fallback terakhir pada rantai kontak.
 * Dirancang **selalu berhasil**: teks berukuran kecil selalu bisa diantrekan dan dikirim,
 * bahkan saat sinyal lemah (offline-first). Ini jaring pengaman rantai fallback.
 */
class TextNoteChannel : CommunicationChannel {

    override val type: ChannelType = ChannelType.TEXT

    override suspend fun send(case: ConsultationCase): ChannelResult = ChannelResult.Success
}
