package com.kukakang.siagarujuk.data.remote

import com.kukakang.siagarujuk.domain.model.Attachment
import com.kukakang.siagarujuk.domain.model.ConsultationCase
import com.kukakang.siagarujuk.domain.model.DoctorReply

/**
 * Layanan rujukan saat Offline: selalu gagal, sehingga kasus tetap tersimpan di antrean lokal
 * (offline-first). Dipakai pada mode simulasi "Offline".
 */
class OfflineRemoteConsultationService : RemoteConsultationService {

    override suspend fun sendCase(case: ConsultationCase, fields: Map<String, String?>): RemoteResult =
        RemoteResult.Failure("Offline: data diantrekan, akan dicoba lagi")

    override suspend fun uploadAttachment(attachment: Attachment): RemoteResult =
        RemoteResult.Failure("Offline: lampiran diantrekan, akan dicoba lagi")

    override suspend fun sendReply(caseId: String, reply: DoctorReply): RemoteResult =
        RemoteResult.Failure("Offline: balasan belum terkirim")

    override suspend fun replyDelayMs(): Long = 0

    override suspend fun requestReply(case: ConsultationCase, fields: Map<String, String?>): ReplyResult =
        ReplyResult.Failure("Offline: balasan belum bisa diterima")
}
