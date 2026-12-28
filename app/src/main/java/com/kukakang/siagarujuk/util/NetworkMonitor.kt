package com.kukakang.siagarujuk.util

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import com.kukakang.siagarujuk.domain.model.NetworkStatus
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch

/** Di bawah perkiraan unduh ini jaringan dianggap lemah. Asumsi tim, bukan standar. // SIMULASI */
const val WEAK_DOWNLINK_KBPS = 500

/** Android melaporkan jaringan yang ada hampir seketika; lebih lama dari ini berarti tidak ada. */
private const val FIRST_REPORT_WAIT_MS = 500L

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
        val lock = Any()
        var reported = false
        fun report(status: NetworkStatus) = synchronized(lock) {
            reported = true
            trySend(status)
        }
        val callback = object : ConnectivityManager.NetworkCallback() {
            override fun onCapabilitiesChanged(network: Network, capabilities: NetworkCapabilities) {
                report(capabilities.toStatus())
            }

            override fun onLost(network: Network) {
                report(NetworkStatus.OFFLINE)
            }
        }
        manager.registerDefaultNetworkCallback(callback)
        // Callback tidak dipanggil bila sejak awal tidak ada jaringan. `activeNetwork` tidak bisa
        // dipakai untuk nilai awal: selalu null karena aplikasi ini tanpa izin INTERNET.
        launch {
            delay(FIRST_REPORT_WAIT_MS)
            synchronized(lock) { if (!reported) trySend(NetworkStatus.OFFLINE) }
        }
        awaitClose { manager.unregisterNetworkCallback(callback) }
    }.conflate().distinctUntilChanged()

    private fun NetworkCapabilities.toStatus(): NetworkStatus = classifyNetwork(
        connected = true,
        validated = hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED),
        downlinkKbps = linkDownstreamBandwidthKbps,
    )
}
