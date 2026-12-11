package com.joyalgeorge.watt.domain

import kotlin.math.abs
import kotlin.math.max

/** One stretch of time an app was in the foreground, from the phone's own usage records. */
data class ForegroundSpan(val packageName: String, val startTs: Long, val endTs: Long)

/** What one app is answerable for in the measured window. */
data class AppDrain(
    val packageName: String,
    val label: String,
    /** Foreground time inside the window. */
    val foregroundMs: Long,
    /** Battery percentage points that fell while this app was in front. */
    val dropPct: Double,
    /** Share of the drop that was attributed to any app at all. */
    val sharePct: Double,
    /** The same drop in charge, when the phone measured charge moving. */
    val attributedMah: Double?,
)

/**
 * The measured window: what the battery did, and how much of it any app can be held to.
 * [unattributedDropPct] is the part of the drop that happened with no app in front.
 */
data class Attribution(
    val apps: List<AppDrain>,
    val totalDropPct: Double,
    val attributedDropPct: Double,
    val unattributedDropPct: Double,
    val hoursObserved: Double,
    /** Start of the measured window. */
    val windowStartTs: Long = 0L,
    /** True when the window starts where the phone came off the charger. */
    val sinceUnplug: Boolean = false,
) {
    val hasMeasurement: Boolean get() = totalDropPct > 0.0
}

/**
 * Attributes measured battery drop to the app that was in front while it happened.
 *
 * Android does not expose per-app power, so this does not pretend to. It takes the drop the phone
 * actually measured between two samples, and splits it by foreground time from the usage records.
 * Time with no app in front stays unattributed and is reported as such. When the charge counter
 * moved, the same split is applied to that charge in mAh, which is a measurement rather than a
 * conversion from percentage.
 */
object AppAttribution {

    /** An interval longer than this is a recording gap, not a measured drain. */
    const val MAX_GAP_MS = 120 * 60_000L

    fun attribute(
        samples: List<Sample>,
        spans: List<ForegroundSpan>,
        now: Long,
        windowMs: Long,
        labels: Map<String, String> = emptyMap(),
        capacityMah: Double? = null,
        limit: Int = 8,
    ): Attribution {
        val from = now - windowMs
        val ordered = samples.filter { it.ts in from..now }.sortedBy { it.ts }
        val clipped = spans.mapNotNull { span ->
            val start = max(span.startTs, from)
            val end = minOf(span.endTs, now)
            if (end <= start) null else ForegroundSpan(span.packageName, start, end)
        }

        var totalDrop = 0.0
        var attributedDrop = 0.0
        var observedHours = 0.0
        val dropByPackage = mutableMapOf<String, Double>()
        val mahByPackage = mutableMapOf<String, Double>()
        var counterMeasured = false

        for (i in 1 until ordered.size) {
            val a = ordered[i - 1]
            val b = ordered[i]
            if (a.plugged != 0 || b.plugged != 0) continue
            val dtMs = b.ts - a.ts
            if (dtMs <= 0 || dtMs > MAX_GAP_MS) continue
            val drop = (a.level - b.level).toDouble()
            if (drop < 0.0) continue
            totalDrop += drop
            observedHours += dtMs / 3_600_000.0

            val overlap = mutableMapOf<String, Long>()
            for (span in clipped) {
                val start = max(span.startTs, a.ts)
                val end = minOf(span.endTs, b.ts)
                if (end > start) overlap[span.packageName] = (overlap[span.packageName] ?: 0L) + (end - start)
            }
            val totalOverlapMs = overlap.values.sum()
            if (totalOverlapMs <= 0L) continue
            val coveredMs = totalOverlapMs.coerceAtMost(dtMs)

            val mah = if (a.counterKnown && b.counterKnown && b.counterUah <= a.counterUah) {
                (a.counterUah - b.counterUah) / 1000.0
            } else {
                null
            }
            if (mah != null && mah > 0.0) counterMeasured = true

            val share = coveredMs.toDouble() / dtMs.toDouble()
            attributedDrop += drop * share
            for ((pkg, ms) in overlap) {
                val weight = ms.toDouble() / totalOverlapMs.toDouble()
                dropByPackage[pkg] = (dropByPackage[pkg] ?: 0.0) + drop * share * weight
                if (mah != null) {
                    mahByPackage[pkg] = (mahByPackage[pkg] ?: 0.0) + mah * share * weight
                }
            }
        }

        val foreground = mutableMapOf<String, Long>()
        for (span in clipped) {
            foreground[span.packageName] = (foreground[span.packageName] ?: 0L) + (span.endTs - span.startTs)
        }

        val apps = dropByPackage.entries
            .sortedByDescending { it.value }
            .take(limit)
            .map { (pkg, drop) ->
                val mah = when {
                    mahByPackage.containsKey(pkg) -> mahByPackage[pkg]
                    counterMeasured -> null
                    capacityMah != null && capacityMah > 0.0 -> capacityMah * drop / 100.0
                    else -> null
                }
                AppDrain(
                    packageName = pkg,
                    label = labels[pkg] ?: pkg,
                    foregroundMs = foreground[pkg] ?: 0L,
                    dropPct = drop,
                    sharePct = if (attributedDrop > 0.0) drop / attributedDrop * 100.0 else 0.0,
                    attributedMah = mah,
                )
            }

        return Attribution(
            apps = apps,
            totalDropPct = totalDrop,
            attributedDropPct = attributedDrop,
            unattributedDropPct = (totalDrop - attributedDrop).coerceAtLeast(0.0),
            hoursObserved = observedHours,
            windowStartTs = from,
        )
    }

    /** "3 hr 12 min" of foreground time, for the app row's caption. */
    fun foregroundLabel(ms: Long): String {
        val minutes = ms / 60_000L
        val hours = minutes / 60
        val rest = minutes % 60
        return when {
            hours <= 0L -> "$rest min"
            rest == 0L -> "$hours hr"
            else -> "$hours hr $rest min"
        }
    }

    /** True when the two samples describe a real measured drain interval. */
    fun measurableInterval(a: Sample, b: Sample): Boolean {
        if (a.plugged != 0 || b.plugged != 0) return false
        val dtMs = b.ts - a.ts
        if (dtMs <= 0 || dtMs > MAX_GAP_MS) return false
        return b.level <= a.level
    }

    /** Absolute size of a drop, used by tests and callers that only want the magnitude. */
    fun magnitude(drop: Double): Double = abs(drop)
}
