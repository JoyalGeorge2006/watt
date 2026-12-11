package com.joyalgeorge.watt.data

import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context
import com.joyalgeorge.watt.domain.ForegroundSpan

/**
 * Which app was in front, and when, from the phone's own usage records.
 *
 * Android does not publish per-app power, so this is the signal that does exist: foreground time.
 * [com.joyalgeorge.watt.domain.AppAttribution] turns it into a share of the drop the phone actually
 * measured, and leaves the rest unattributed.
 */
class UsageEventsReader(private val context: Context) {

    private val access = UsageStatsReader(context)

    fun hasAccess(): Boolean = access.hasAccess()

    /** Foreground spans in the window, oldest first. Empty without usage access. */
    fun spans(now: Long, windowMs: Long): List<ForegroundSpan> {
        if (!hasAccess()) return emptyList()
        val manager = context.getSystemService(Context.USAGE_STATS_SERVICE) as? UsageStatsManager
            ?: return emptyList()
        val events = runCatching { manager.queryEvents(now - windowMs, now) }.getOrNull()
            ?: return emptyList()
        val out = mutableListOf<ForegroundSpan>()
        val event = UsageEvents.Event()
        var current: String? = null
        var startedAt = 0L
        while (events.hasNextEvent()) {
            if (!events.getNextEvent(event)) break
            val pkg = event.packageName ?: continue
            when (event.eventType) {
                UsageEvents.Event.ACTIVITY_RESUMED -> {
                    if (current != null && current != pkg) {
                        add(out, current, startedAt, event.timeStamp)
                        current = null
                    }
                    if (current == null) {
                        current = pkg
                        startedAt = event.timeStamp
                    }
                }

                UsageEvents.Event.ACTIVITY_PAUSED, UsageEvents.Event.ACTIVITY_STOPPED -> {
                    if (current == pkg) {
                        add(out, pkg, startedAt, event.timeStamp)
                        current = null
                    }
                }
            }
        }
        val last = current
        if (last != null) add(out, last, startedAt, now)
        return out
    }

    fun labels(packages: Collection<String>): Map<String, String> {
        val pm = context.packageManager
        return packages.mapNotNull { pkg ->
            val label = runCatching {
                pm.getApplicationLabel(pm.getApplicationInfo(pkg, 0)).toString()
            }.getOrNull()
            if (label.isNullOrBlank()) null else pkg to label
        }.toMap()
    }

    private fun add(out: MutableList<ForegroundSpan>, pkg: String, start: Long, end: Long) {
        if (end > start) out += ForegroundSpan(pkg, start, end)
    }
}
