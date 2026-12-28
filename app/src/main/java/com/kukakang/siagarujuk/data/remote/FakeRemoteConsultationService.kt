package com.kukakang.siagarujuk.data.remote

import com.kukakang.siagarujuk.domain.model.Attachment
import com.kukakang.siagarujuk.domain.model.ConsultationCase
import com.kukakang.siagarujuk.domain.model.DoctorReply
import java.io.File
import kotlinx.coroutines.delay
import kotlin.random.Random

/** Konfigurasi perilaku jaringan simulasi (jeda + kegagalan acak). Lihat UI_AND_SEED.md. */
data class FakeNetworkConfig(
    val minDelayMs: Long = 500,
    val maxDelayMs: Long = 1_000,
    val failureProbability: Double = 0.0,
    /** Peluang gagal untuk lampiran di atas [LARGE_ATTACHMENT_BYTES]. */
    val largeAttachmentFailureProbability: Double = failureProbability,
    val minReplyDelayMs: Long = 10_000,
    val maxReplyDelayMs: Long = 30_000,
)

/** Batas "lampiran besar" (2 MB). Asumsi tim. // SIMULASI */
const val LARGE_ATTACHMENT_BYTES = 2_000_000L

/**
 * Layanan rujukan tiruan: memberi jeda dan kadang gagal secara acak, keduanya bisa diatur lewat
 * [config]. [random] disuntik agar hasil dapat ditentukan saat pengujian.
 */
class FakeRemoteConsultationService(
    private val config: FakeNetworkConfig = FakeNetworkConfig(),
    private val random: Random = Random.Default,
    private val sizeOf: (Attachment) -> Long = { File(it.path).length() },
    private val now: () -> Long = System::currentTimeMillis,
) : RemoteConsultationService {

    override suspend fun sendCase(case: ConsultationCase, fields: Map<String, String?>): RemoteResult =
        simulate(config.failureProbability, "Pengiriman data kasus gagal (sinyal lemah)")

    override suspend fun uploadAttachment(attachment: Attachment): RemoteResult =
        simulate(
            if (sizeOf(attachment) > LARGE_ATTACHMENT_BYTES) {
                config.largeAttachmentFailureProbability
            } else {
                config.failureProbability
            },
            "Unggah lampiran gagal (sinyal lemah)",
        )

    override suspend fun sendReply(caseId: String, reply: DoctorReply): RemoteResult =
        simulate(config.failureProbability, "Pengiriman balasan gagal (sinyal lemah)")

    override suspend fun replyDelayMs(): Long = randomBetween(config.minReplyDelayMs, config.maxReplyDelayMs)

    override suspend fun requestReply(case: ConsultationCase, fields: Map<String, String?>): ReplyResult =
        if (random.nextDouble() < config.failureProbability) {
            ReplyResult.Failure("Balasan gagal diterima (sinyal lemah)")
        } else {
            ReplyResult.Received(templateReply(case, fields, now()))
        }

    private suspend fun simulate(failureProbability: Double, failureReason: String): RemoteResult {
        delay(randomBetween(config.minDelayMs, config.maxDelayMs))
        return if (random.nextDouble() < failureProbability) {
            RemoteResult.Failure(failureReason)
        } else {
            RemoteResult.Success
        }
    }

    private fun randomBetween(minMs: Long, maxMs: Long): Long {
        val span = (maxMs - minMs).coerceAtLeast(0)
        return minMs + if (span == 0L) 0L else random.nextLong(span + 1)
    }
}
