package com.winsmediatama.winsgamebooster
import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.InetSocketAddress
import java.net.Socket
import kotlin.math.abs
data class NetworkSnapshot(val latencyMs:Long?,val jitterMs:Long?,val lossPercent:Int?,val connection:String)
object NetworkMonitor {
 suspend fun measure(context:Context):NetworkSnapshot=withContext(Dispatchers.IO) {
  val cm=context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
  val caps=cm.getNetworkCapabilities(cm.activeNetwork)
  val type=when {
   caps==null -> "Offline"
   caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> "Wi-Fi"
   caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> "Mobile data"
   caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> "Ethernet"
   else -> "Connected"
  }
  val samples=mutableListOf<Long>()
  var failed=0
  repeat(5) {
   val start=System.nanoTime()
   try { Socket().use { it.connect(InetSocketAddress("1.1.1.1",443),1800) }; samples.add((System.nanoTime()-start)/1_000_000) }
   catch (_:Exception) { failed++ }
  }
  val latency=if(samples.isEmpty()) null else samples.average().toLong()
  val jitter=if(samples.size<2) null else samples.zipWithNext { a,b -> abs(b-a) }.average().toLong()
  NetworkSnapshot(latency,jitter,failed*20,type)
 }
}
