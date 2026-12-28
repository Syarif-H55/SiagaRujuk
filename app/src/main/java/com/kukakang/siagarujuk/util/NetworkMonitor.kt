package com.kukakang.siagarujuk.util

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import com.kukakang.siagarujuk.domain.model.NetworkStatus
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.distinctUntilChanged

/** Di bawah perkiraan unduh ini jaringan dianggap lemah. Asumsi tim, bukan standar. // SIMULASI */
const val WEAK_DOWNLINK_KBPS = 500

/**
 * [validated] = Android sudah memastikan internet bisa dijangkau.
 * [downlinkKbps] ≤ 0 berarti tidak diketahui, sehingga tidak dipakai untuk menilai.
 */
fun classifyNetwork(connected: Boolean, validated: Boolean, downlinkKbps: Int): NetworkStatus = when {
    !connected -> NetworkStatus.OFFLINE
    !validated || downlinkKbps in 1 until WEAK_DOWNLINK_KBPS -> NetworkStatus.LEMAH
    else -> NetworkStatus.ONLINE
}

/** Memantau jaringan perangkat. Hanya membaca status; aplikasi tidak melakukan panggilan internet. */
class NetworkMonitor(context: Context) {

    private val manager = context.getSystemService(ConnectivityManager::class.java)

    val status: Flow<NetworkStatus> = callbackFlow {
        val callback = object : ConnectivityManager.NetworkCallback() {
            override fun onCapabilitiesChanged(network: Network, capabilities: NetworkCapabilities) {
                trySend(capabilities.toStatus())
            }

            override fun onLost(network: Network) {
                trySend(NetworkStatus.OFFLINE)
            }
        }
        // Callback tidak dipanggil bila sejak awal tidak ada jaringan, jadi kirim nilai awal.
        trySend(manager.getNetworkCapabilities(manager.activeNetwork).toStatus())
        manager.registerDefaultNetworkCallback(callback)
        awaitClose { manager.unregisterNetworkCallback(callback) }
    }.conflate().distinctUntilChanged()

    private fun NetworkCapabilities?.toStatus(): NetworkStatus = classifyNetwork(
        connected = this != null,
        validated = this?.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED) == true,
        downlinkKbps = this?.linkDownstreamBandwidthKbps ?: 0,
    )
}
