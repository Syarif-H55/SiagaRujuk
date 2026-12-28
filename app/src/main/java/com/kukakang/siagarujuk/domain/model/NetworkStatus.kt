package com.kukakang.siagarujuk.domain.model

/** Kondisi jaringan yang ditampilkan di layar, dari terbaik ke terburuk. Lihat UI_AND_SEED.md. */
enum class NetworkStatus {
    ONLINE,
    LEMAH,
    OFFLINE,
}

/** [simulated] = kondisi ini berasal dari pilihan mode di Pengaturan, bukan dari perangkat. */
data class NetworkCondition(val status: NetworkStatus, val simulated: Boolean = false)

/** Yang terburuk antara jaringan perangkat dan mode simulasi. */
fun worstNetwork(device: NetworkStatus, simulation: NetworkStatus): NetworkCondition =
    if (simulation > device) NetworkCondition(simulation, simulated = true) else NetworkCondition(device)
