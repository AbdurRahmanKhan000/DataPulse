package com.example.data.system

import android.app.usage.NetworkStats
import android.content.Context
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.graphics.drawable.Drawable
import android.os.Process
import android.util.LruCache
import java.util.concurrent.ConcurrentHashMap

data class ResolvedAppInfo(
  val uid: Int,
  val packageName: String,
  val appName: String,
  val isSystemOrSpecial: Boolean,
)

class PackageResolver(private val context: Context) {

  private val metadataCache = ConcurrentHashMap<Int, ResolvedAppInfo>()
  private val iconCache = LruCache<Int, Drawable>(96)

  fun resolve(uid: Int): ResolvedAppInfo {
    metadataCache[uid]?.let { return it }
    val resolved = resolveUncached(uid)
    if (metadataCache.size > 512) {
      metadataCache.clear()
    }
    metadataCache[uid] = resolved
    return resolved
  }

  fun resolveIcon(uid: Int): Drawable? {
    iconCache.get(uid)?.let { return it }
    if (uid < 0 || uid == Process.ROOT_UID || uid == Process.SYSTEM_UID || uid == Process.PHONE_UID) {
      return null
    }
    val pm = context.packageManager
    val packages = runCatching { pm.getPackagesForUid(uid) }.getOrNull() ?: return null
    val primaryPkg = packages.firstOrNull() ?: return null
    val drawable =
      try {
        val appInfo = pm.getApplicationInfo(primaryPkg, 0)
        pm.getApplicationIcon(appInfo)
      } catch (_: Exception) {
        null
      }
    if (drawable != null) {
      iconCache.put(uid, drawable)
    }
    return drawable
  }

  private fun resolveUncached(uid: Int): ResolvedAppInfo {
    when (uid) {
      NetworkStats.Bucket.UID_REMOVED -> {
        return ResolvedAppInfo(
          uid = uid,
          packageName = "uid.removed",
          appName = "Removed Apps",
          isSystemOrSpecial = true,
        )
      }
      NetworkStats.Bucket.UID_TETHERING -> {
        return ResolvedAppInfo(
          uid = uid,
          packageName = "uid.tethering",
          appName = "Hotspot & Tethering",
          isSystemOrSpecial = true,
        )
      }
      NetworkStats.Bucket.UID_ALL -> {
        return ResolvedAppInfo(
          uid = uid,
          packageName = "uid.all",
          appName = "System Combined",
          isSystemOrSpecial = true,
        )
      }
      Process.ROOT_UID -> {
        return ResolvedAppInfo(
          uid = uid,
          packageName = "android.uid.root",
          appName = "OS Kernel & Root",
          isSystemOrSpecial = true,
        )
      }
      Process.SYSTEM_UID -> {
        return ResolvedAppInfo(
          uid = uid,
          packageName = "android.uid.system",
          appName = "Android OS System",
          isSystemOrSpecial = true,
        )
      }
      Process.PHONE_UID -> {
        return ResolvedAppInfo(
          uid = uid,
          packageName = "android.uid.phone",
          appName = "Phone & Cellular Services",
          isSystemOrSpecial = true,
        )
      }
    }

    val pm = context.packageManager
    val packages = runCatching { pm.getPackagesForUid(uid) }.getOrNull()
    if (packages.isNullOrEmpty()) {
      return ResolvedAppInfo(
        uid = uid,
        packageName = "uid.$uid",
        appName = if (uid < Process.FIRST_APPLICATION_UID) "System Service ($uid)" else "App UID $uid",
        isSystemOrSpecial = true,
      )
    }

    val primaryPkg = packages.first()
    return try {
      val appInfo = pm.getApplicationInfo(primaryPkg, 0)
      val label = pm.getApplicationLabel(appInfo).toString().ifBlank { primaryPkg }
      val isSystem = (appInfo.flags and ApplicationInfo.FLAG_SYSTEM) != 0
      ResolvedAppInfo(
        uid = uid,
        packageName = if (packages.size > 1) "$primaryPkg (+${packages.size - 1})" else primaryPkg,
        appName = label,
        isSystemOrSpecial = isSystem,
      )
    } catch (_: PackageManager.NameNotFoundException) {
      ResolvedAppInfo(
        uid = uid,
        packageName = primaryPkg,
        appName = primaryPkg,
        isSystemOrSpecial = uid < Process.FIRST_APPLICATION_UID,
      )
    }
  }

  fun clearCache() {
    metadataCache.clear()
    iconCache.evictAll()
  }
}
