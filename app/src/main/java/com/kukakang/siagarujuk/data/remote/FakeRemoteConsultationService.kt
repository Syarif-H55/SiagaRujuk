package com.kukakang.siagarujuk.data.remote

import com.kukakang.siagarujuk.domain.model.Attachment
import com.kukakang.siagarujuk.domain.model.ConsultationCase
import kotlinx.coroutines.delay
import kotlin.random.Random

/** Konfigurasi perilaku jaringan simulasi (jeda + kegagalan acak). Lihat UI_AND_SEED.md. */
data class FakeNetworkConfig(
    val minDelayMs: Long = 500,
    val maxDelayMs: Long = 1_000,
    val failureProbability: Double = 0.0,
)

/**
 * Layanan rujukan tiruan: memberi jeda dan kadang gagal secara acak, keduanya bisa diatur lewat
 * [config]. [random] disuntik agar hasil dapat ditentukan saat pengujian.
 */
class FakeRemoteConsultationService(
    private val config: FakeNetworkConfig = FakeNetworkConfig(),
    private val random: Random = Random.Default,
) : RemoteConsultationService {

    override suspend fun sendCase(case: ConsultationCase, fields: Map<String, String?>): RemoteResult =
        simulate("Pengiriman data kasus gagal (sinyal lemah)")

    override suspend fun uploadAttachment(attachment: Attachment): RemoteResult =
        simulate("Unggah lampiran gagal (sinyal lemah)")

    private suspend fun simulate(failureReason: String): RemoteResult {
        val span = (config.maxDelayMs - config.minDelayMs).coerceAtLeast(0)
        val jitter = if (span == 0L) 0L else random.nextLong(span + 1)
        delay(config.minDelayMs + jitter)
        return if (random.nextDouble() < config.failureProbability) {
            RemoteResult.Failure(failureReason)
        } else {
            RemoteResult.Success
        }
    }
}
