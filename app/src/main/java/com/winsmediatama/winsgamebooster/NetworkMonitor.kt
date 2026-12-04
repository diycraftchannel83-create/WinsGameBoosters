package com.winsmediatama.winsgamebooster

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.InetSocketAddress
import java.net.Socket
import kotlin.math.abs

data class NetworkSnapshot(
    val latencyMs: Long?,
    val jitterMs: Long?,
    val lossPercent: Int?,
    val connection: String
)

object NetworkMonitor {
    private const val PROBE_HOST = "1.1.1.1"
    private const val PROBE_PORT = 443

    suspend fun measure(context: Context): NetworkSnapshot = withContext(Dispatchers.IO) {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val caps = cm.getNetworkCapabilities(cm.activeNetwork)
        val type = when {
            caps == null -> "Offline"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> "Wi-Fi"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> "Mobile data"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> "Ethernet"
            else -> "Connected"
        }
        if (caps == null) return@withContext NetworkSnapshot(null, null, null, type)

        val samples = mutableListOf<Long>()
        var failed = 0
        repeat(3) {
            val start = System.nanoTime()
            try {
                Socket().use { it.connect(InetSocketAddress(PROBE_HOST, PROBE_PORT), 1200) }
                samples += (System.nanoTime() - start) / 1_000_000
            } catch (_: Exception) {
                failed++
            }
        }
        val latency = samples.takeIf { it.isNotEmpty() }?.average()?.toLong()
        val jitter = samples.zipWithNext { a, b -> abs(b - a) }
            .takeIf { it.isNotEmpty() }?.average()?.toLong()
        NetworkSnapshot(latency, jitter, failed * 100 / 3, type)
    }
}
