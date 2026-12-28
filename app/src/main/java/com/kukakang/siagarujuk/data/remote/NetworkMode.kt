package com.kukakang.siagarujuk.data.remote

/** Mode jaringan SIMULASI untuk demo (UI_AND_SEED.md). Pilihan di layar Pengaturan menyusul di M6. */
enum class NetworkMode {
    NORMAL,
    LEMAH,
    OFFLINE,
}

/** Layanan rujukan simulasi yang sesuai dengan mode. */
fun NetworkMode.createService(): RemoteConsultationService = when (this) {
    NetworkMode.NORMAL -> FakeRemoteConsultationService(FakeNetworkConfig())
    NetworkMode.LEMAH -> FakeRemoteConsultationService(
        FakeNetworkConfig(minDelayMs = 3_000, maxDelayMs = 6_000, failureProbability = 0.4),
    )
    NetworkMode.OFFLINE -> OfflineRemoteConsultationService()
}
