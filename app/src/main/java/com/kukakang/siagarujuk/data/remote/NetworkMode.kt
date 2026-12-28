package com.kukakang.siagarujuk.data.remote

import com.kukakang.siagarujuk.domain.model.Attachment
import com.kukakang.siagarujuk.domain.model.ConsultationCase
import com.kukakang.siagarujuk.domain.model.DoctorReply
import com.kukakang.siagarujuk.domain.model.NetworkStatus

/** Mode jaringan SIMULASI untuk demo (UI_AND_SEED.md), dipilih di layar Pengaturan. */
enum class NetworkMode {
    NORMAL,
    LEMAH,
    OFFLINE,
}

fun NetworkMode.toStatus(): NetworkStatus = when (this) {
    NetworkMode.NORMAL -> NetworkStatus.ONLINE
    NetworkMode.LEMAH -> NetworkStatus.LEMAH
    NetworkMode.OFFLINE -> NetworkStatus.OFFLINE
}

/** Layanan rujukan simulasi yang sesuai dengan mode. */
fun NetworkMode.createService(): RemoteConsultationService = when (this) {
    NetworkMode.NORMAL -> FakeRemoteConsultationService(FakeNetworkConfig())
    NetworkMode.LEMAH -> FakeRemoteConsultationService(
        FakeNetworkConfig(
            minDelayMs = 3_000,
            maxDelayMs = 6_000,
            failureProbability = 0.4,
            // "Lampiran besar sering gagal": angkanya asumsi tim. // SIMULASI
            largeAttachmentFailureProbability = 0.8,
        ),
    )
    NetworkMode.OFFLINE -> OfflineRemoteConsultationService()
}

/** Membaca mode pada setiap panggilan, sehingga pergantian di Pengaturan langsung berlaku. */
class ModeAwareRemoteConsultationService(
    private val currentMode: suspend () -> NetworkMode,
    private val serviceFor: (NetworkMode) -> RemoteConsultationService = NetworkMode::createService,
) : RemoteConsultationService {

    override suspend fun sendCase(case: ConsultationCase, fields: Map<String, String?>): RemoteResult =
        serviceFor(currentMode()).sendCase(case, fields)

    override suspend fun uploadAttachment(attachment: Attachment): RemoteResult =
        serviceFor(currentMode()).uploadAttachment(attachment)

    override suspend fun sendReply(caseId: String, reply: DoctorReply): RemoteResult =
        serviceFor(currentMode()).sendReply(caseId, reply)

    override suspend fun replyDelayMs(): Long = serviceFor(currentMode()).replyDelayMs()

    override suspend fun requestReply(case: ConsultationCase, fields: Map<String, String?>): ReplyResult =
        serviceFor(currentMode()).requestReply(case, fields)
}
