package com.joyalgeorge.watt.data

import android.app.AppOpsManager
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Process
import com.joyalgeorge.watt.domain.AppUse

/**
 * Foreground time per app from the phone's own usage records. Android does not expose per-app power
 * draw, so this is time, not energy, and the Use page says so.
 */
class UsageStatsReader(private val context: Context) {

    fun hasAccess(): Boolean {
        val appOps = context.getSystemService(Context.APP_OPS_SERVICE) as? AppOpsManager ?: return false
        val mode = appOps.unsafeCheckOpNoThrow(
            AppOpsManager.OPSTR_GET_USAGE_STATS,
            Process.myUid(),
            context.packageName,
        )
        return mode == AppOpsManager.MODE_ALLOWED
    }

    fun topApps(now: Long, windowMs: Long, limit: Int = 5): List<AppUse> {
        if (!hasAccess()) return emptyList()
        val manager = context.getSystemService(Context.USAGE_STATS_SERVICE) as? UsageStatsManager
            ?: return emptyList()
        val stats = manager.queryUsageStats(UsageStatsManager.INTERVAL_DAILY, now - windowMs, now)
            ?: return emptyList()
        val pm = context.packageManager
        val merged = mutableMapOf<String, Long>()
        for (stat in stats) {
            val time = stat.totalTimeInForeground
            if (time <= 0) continue
            merged[stat.packageName] = (merged[stat.packageName] ?: 0L) + time
        }
        return merged.entries
            .filter { it.value >= 60_000 }
            .sortedByDescending { it.value }
            .take(limit * 2)
            .mapNotNull { entry ->
                val label = runCatching {
                    pm.getApplicationLabel(pm.getApplicationInfo(entry.key, 0)).toString()
                }.getOrNull()
                if (label == null) null else AppUse(label, entry.key, entry.value)
            }
            .take(limit)
    }

    fun isInstalled(packageName: String): Boolean = runCatching {
        context.packageManager.getApplicationInfo(packageName, PackageManager.GET_META_DATA)
    }.isSuccess
}
