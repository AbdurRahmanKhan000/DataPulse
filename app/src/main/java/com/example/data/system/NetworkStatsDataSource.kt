package com.example.data.system

import android.app.usage.NetworkStats
import android.app.usage.NetworkStatsManager
import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.RemoteException
import com.example.model.ActiveNetworkType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class RawTrafficPair(
  val rxBytes: Long = 0L,
  val txBytes: Long = 0L,
) {
  val totalBytes: Long get() = rxBytes + txBytes
}

data class RawDeviceTraffic(
  val mobileRxBytes: Long = 0L,
  val mobileTxBytes: Long = 0L,
  val wifiRxBytes: Long = 0L,
  val wifiTxBytes: Long = 0L,
)

data class RawUidTraffic(
  val uid: Int,
  val mobileRxBytes: Long = 0L,
  val mobileTxBytes: Long = 0L,
  val wifiRxBytes: Long = 0L,
  val wifiTxBytes: Long = 0L,
)

class NetworkStatsDataSource(context: Context) {

  private val networkStatsManager =
    context.getSystemService(Context.NETWORK_STATS_SERVICE) as? NetworkStatsManager

  private val connectivityManager =
    context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager

  fun getActiveNetworkType(): ActiveNetworkType {
    val cm = connectivityManager ?: return ActiveNetworkType.OFFLINE
    val network = cm.activeNetwork ?: return ActiveNetworkType.OFFLINE
    val caps = cm.getNetworkCapabilities(network) ?: return ActiveNetworkType.OFFLINE
    return when {
      caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> ActiveNetworkType.WIFI
      caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> ActiveNetworkType.MOBILE
      else -> ActiveNetworkType.OFFLINE
    }
  }

  suspend fun queryDeviceTraffic(startMs: Long, endMs: Long): RawDeviceTraffic =
    withContext(Dispatchers.IO) {
      if (endMs <= startMs || networkStatsManager == null) return@withContext RawDeviceTraffic()
      @Suppress("DEPRECATION")
      val mobile = queryDeviceBucket(ConnectivityManager.TYPE_MOBILE, startMs, endMs)
      @Suppress("DEPRECATION")
      val wifi = queryDeviceBucket(ConnectivityManager.TYPE_WIFI, startMs, endMs)
      RawDeviceTraffic(
        mobileRxBytes = mobile.rxBytes,
        mobileTxBytes = mobile.txBytes,
        wifiRxBytes = wifi.rxBytes,
        wifiTxBytes = wifi.txBytes,
      )
    }

  suspend fun queryPerUidTraffic(startMs: Long, endMs: Long): List<RawUidTraffic> =
    withContext(Dispatchers.IO) {
      if (endMs <= startMs || networkStatsManager == null) return@withContext emptyList()

      val aggregated = HashMap<Int, MutableUidTraffic>()

      @Suppress("DEPRECATION")
      accumulateNetworkSummary(
        networkType = ConnectivityManager.TYPE_MOBILE,
        startMs = startMs,
        endMs = endMs,
        target = aggregated,
        isMobile = true,
      )

      @Suppress("DEPRECATION")
      accumulateNetworkSummary(
        networkType = ConnectivityManager.TYPE_WIFI,
        startMs = startMs,
        endMs = endMs,
        target = aggregated,
        isMobile = false,
      )

      aggregated.values
        .map {
          RawUidTraffic(
            uid = it.uid,
            mobileRxBytes = it.mobileRx,
            mobileTxBytes = it.mobileTx,
            wifiRxBytes = it.wifiRx,
            wifiTxBytes = it.wifiTx,
          )
        }
        .filter { (it.mobileRxBytes + it.mobileTxBytes + it.wifiRxBytes + it.wifiTxBytes) > 0L }
    }

  suspend fun querySingleUidDeviceTraffic(uid: Int, startMs: Long, endMs: Long): RawDeviceTraffic =
    withContext(Dispatchers.IO) {
      if (endMs <= startMs || networkStatsManager == null) return@withContext RawDeviceTraffic()
      @Suppress("DEPRECATION")
      val mobile = queryUidBucket(ConnectivityManager.TYPE_MOBILE, uid, startMs, endMs)
      @Suppress("DEPRECATION")
      val wifi = queryUidBucket(ConnectivityManager.TYPE_WIFI, uid, startMs, endMs)
      RawDeviceTraffic(
        mobileRxBytes = mobile.rxBytes,
        mobileTxBytes = mobile.txBytes,
        wifiRxBytes = wifi.rxBytes,
        wifiTxBytes = wifi.txBytes,
      )
    }

  private fun queryDeviceBucket(networkType: Int, startMs: Long, endMs: Long): RawTrafficPair {
    val manager = networkStatsManager ?: return RawTrafficPair()
    return try {
      val bucket = manager.querySummaryForDevice(networkType, null, startMs, endMs)
      if (bucket != null) {
        RawTrafficPair(
          rxBytes = bucket.rxBytes.coerceAtLeast(0L),
          txBytes = bucket.txBytes.coerceAtLeast(0L),
        )
      } else {
        RawTrafficPair()
      }
    } catch (_: SecurityException) {
      RawTrafficPair()
    } catch (_: RemoteException) {
      RawTrafficPair()
    } catch (_: Exception) {
      RawTrafficPair()
    }
  }

  private fun queryUidBucket(
    networkType: Int,
    uid: Int,
    startMs: Long,
    endMs: Long,
  ): RawTrafficPair {
    val manager = networkStatsManager ?: return RawTrafficPair()
    var stats: NetworkStats? = null
    return try {
      stats = manager.queryDetailsForUid(networkType, null, startMs, endMs, uid)
      val bucket = NetworkStats.Bucket()
      var rx = 0L
      var tx = 0L
      while (stats.hasNextBucket()) {
        if (stats.getNextBucket(bucket)) {
          rx += bucket.rxBytes.coerceAtLeast(0L)
          tx += bucket.txBytes.coerceAtLeast(0L)
        }
      }
      RawTrafficPair(rxBytes = rx, txBytes = tx)
    } catch (_: SecurityException) {
      RawTrafficPair()
    } catch (_: RemoteException) {
      RawTrafficPair()
    } catch (_: Exception) {
      RawTrafficPair()
    } finally {
      runCatching { stats?.close() }
    }
  }

  private fun accumulateNetworkSummary(
    networkType: Int,
    startMs: Long,
    endMs: Long,
    target: MutableMap<Int, MutableUidTraffic>,
    isMobile: Boolean,
  ) {
    val manager = networkStatsManager ?: return
    var stats: NetworkStats? = null
    try {
      stats = manager.querySummary(networkType, null, startMs, endMs)
      val bucket = NetworkStats.Bucket()
      while (stats.hasNextBucket()) {
        if (stats.getNextBucket(bucket)) {
          val rx = bucket.rxBytes.coerceAtLeast(0L)
          val tx = bucket.txBytes.coerceAtLeast(0L)
          if (rx == 0L && tx == 0L) continue
          val entry = target.getOrPut(bucket.uid) { MutableUidTraffic(bucket.uid) }
          if (isMobile) {
            entry.mobileRx += rx
            entry.mobileTx += tx
          } else {
            entry.wifiRx += rx
            entry.wifiTx += tx
          }
        }
      }
    } catch (_: SecurityException) {
      // Permission revoked or unavailable
    } catch (_: RemoteException) {
      // System service error
    } catch (_: Exception) {
      // Defensive fallback
    } finally {
      runCatching { stats?.close() }
    }
  }

  private class MutableUidTraffic(
    val uid: Int,
    var mobileRx: Long = 0L,
    var mobileTx: Long = 0L,
    var wifiRx: Long = 0L,
    var wifiTx: Long = 0L,
  )
}
