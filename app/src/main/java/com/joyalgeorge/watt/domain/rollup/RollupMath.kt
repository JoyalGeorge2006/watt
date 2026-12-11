package com.joyalgeorge.watt.domain.rollup

import com.joyalgeorge.watt.domain.ChargeSession
import com.joyalgeorge.watt.domain.Estimates
import com.joyalgeorge.watt.domain.Sample
import com.joyalgeorge.watt.ui.CurvePoint
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import kotlin.math.roundToLong

/** One local day of measured battery activity, built from the samples stored for that day. */
data class DailyRollup(
    val day: String,
    val firstSampleTs: Long,
    val lastSampleTs: Long,
    val sampleCount: Int,
    val minLevel: Int?,
    val maxLevel: Int?,
    val chargedMs: Long?,
    val dischargeMs: Long?,
    val energyAddedUah: Long?,
    val peakW: Double?,
    val screenOnMs: Long?,
    val screenOffMs: Long?,
    val deepSleepMs: Long?,
    val builtAt: Long,
)

/**
 * One charge session kept after its samples are gone. [curve] is the session's own measured points,
 * so the session page still draws the real curve rather than a model of one.
 */
data class SessionSegment(
    val sessionId: Long,
    val startTs: Long,
    val endTs: Long,
    val startLevel: Int,
    val endLevel: Int,
    val addedUah: Long?,
    val peakW: Double?,
    val durationMin: Long,
    val cycles: Double?,
    val taperStartPct: Int?,
    val day: String,
    val curve: List<CurvePoint>,
)

/**
 * Builds the two derived tables from measured samples: one row per charge session segment and one
 * row per local day. Pure functions, so the maths is unit tested without a device.
 *
 * Nothing is invented. A field the phone did not report is null and the pages render "not measured".
 * Time inside a gap longer than [MAX_INTERVAL_MS] is not attributed to anything: the phone was
 * asleep or off and the interval was not measured.
 */
object RollupMath {

    /** Longer than this and the interval between two samples was not measured. */
    const val MAX_INTERVAL_MS = 30 * 60 * 1000L

    private val ISO_DAY: DateTimeFormatter = DateTimeFormatter.ISO_LOCAL_DATE

    fun dayKey(ts: Long, zone: ZoneId): String =
        ISO_DAY.format(Instant.ofEpochMilli(ts).atZone(zone).toLocalDate())

    fun dayStart(day: String, zone: ZoneId): Long =
        LocalDate.parse(day, ISO_DAY).atStartOfDay(zone).toInstant().toEpochMilli()

    /** Sessions as stored rows. Cycles are only filled in when a measured capacity is known. */
    fun segments(
        sessions: List<ChargeSession>,
        capacityMah: Double?,
        zone: ZoneId,
    ): List<SessionSegment> = sessions.map { session ->
        val cycles = if (capacityMah != null && capacityMah > 0 && session.addedUah > 0) {
            (session.addedUah / 1000.0) / capacityMah
        } else {
            null
        }
        SessionSegment(
            sessionId = session.startTs,
            startTs = session.startTs,
            endTs = session.endTs,
            startLevel = session.startLevel,
            endLevel = session.endLevel,
            addedUah = if (session.addedUah > 0) session.addedUah else null,
            peakW = session.peakW,
            durationMin = session.durationMin,
            cycles = cycles,
            taperStartPct = Estimates.taperStartPct(session),
            day = dayKey(session.startTs, zone),
            curve = session.curve.map { point ->
                CurvePoint(
                    minutes = (point.ts - session.startTs) / 60_000.0,
                    level = point.level,
                    watts = point.powerW,
                )
            },
        )
    }

    /** One rollup per local day that has at least one sample. Newest day first. */
    fun rollups(
        samples: List<Sample>,
        zone: ZoneId,
        builtAt: Long = System.currentTimeMillis(),
    ): List<DailyRollup> {
        if (samples.isEmpty()) return emptyList()
        val ordered = samples.sortedBy { it.ts }
        val days = LinkedHashMap<String, Day>()

        for (sample in ordered) {
            days.getOrPut(dayKey(sample.ts, zone)) { Day() }.addSample(sample)
        }

        for (i in 1 until ordered.size) {
            val a = ordered[i - 1]
            val b = ordered[i]
            val span = b.ts - a.ts
            if (span <= 0 || span > MAX_INTERVAL_MS) continue
            val pieces = splitAcrossMidnight(a.ts, b.ts, zone)
            val measured = pieces.sumOf { it.second }.toDouble()
            if (measured <= 0) continue
            val energy = if (a.counterKnown && b.counterKnown && b.counterUah > a.counterUah) {
                (b.counterUah - a.counterUah).toDouble()
            } else {
                null
            }
            val sleep = run {
                val elapsed = b.elapsedMs - a.elapsedMs
                val awake = b.uptimeMs - a.uptimeMs
                val asleep = elapsed - awake
                if (elapsed > 0 && awake >= 0 && asleep > 0) asleep.toDouble() else null
            }
            for ((day, ms) in pieces) {
                val share = ms / measured
                days.getOrPut(day) { Day() }.addInterval(a, ms, share, energy, sleep)
            }
        }

        return days.map { (day, bucket) -> bucket.toRollup(day, builtAt) }.sortedByDescending { it.day }
    }

    /**
     * Splits one measured interval at local midnight so a charge that runs past midnight gives each
     * day only the time that happened on that day.
     */
    private fun splitAcrossMidnight(start: Long, end: Long, zone: ZoneId): List<Pair<String, Long>> {
        val pieces = mutableListOf<Pair<String, Long>>()
        var cursor = start
        var guard = 0
        while (cursor < end && guard < 400) {
            val date = Instant.ofEpochMilli(cursor).atZone(zone).toLocalDate()
            val nextMidnight = date.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli()
            val stop = minOf(end, nextMidnight)
            if (stop <= cursor) break
            pieces += dayKey(cursor, zone) to (stop - cursor)
            cursor = stop
            guard++
        }
        return pieces
    }

    private class Day {
        private var firstTs = 0L
        private var lastTs = 0L
        private var seen = false
        private var count = 0
        private var minLevel: Int? = null
        private var maxLevel: Int? = null
        private var peakW: Double? = null

        private var chargedMs = 0.0
        private var chargedMeasured = false
        private var dischargeMs = 0.0
        private var dischargeMeasured = false
        private var screenOnMs = 0.0
        private var screenOffMs = 0.0
        private var screenMeasured = false
        private var energyUah = 0.0
        private var energyMeasured = false
        private var sleepMs = 0.0
        private var sleepMeasured = false

        fun addSample(sample: Sample) {
            if (!seen) {
                firstTs = sample.ts
                lastTs = sample.ts
                seen = true
            } else {
                firstTs = minOf(firstTs, sample.ts)
                lastTs = maxOf(lastTs, sample.ts)
            }
            count++
            minLevel = minOf(minLevel ?: sample.level, sample.level)
            maxLevel = maxOf(maxLevel ?: sample.level, sample.level)
            sample.powerW?.let { watts -> peakW = maxOf(peakW ?: watts, watts) }
        }

        fun addInterval(
            from: Sample,
            ms: Long,
            share: Double,
            energyUah: Double?,
            sleepMs: Double?,
        ) {
            if (!seen) {
                firstTs = from.ts
                lastTs = from.ts + ms
                seen = true
            } else {
                firstTs = minOf(firstTs, from.ts)
                lastTs = maxOf(lastTs, from.ts + ms)
            }
            if (from.plugged != 0) {
                chargedMs += ms
                chargedMeasured = true
            } else {
                dischargeMs += ms
                dischargeMeasured = true
            }
            if (from.screenOn) screenOnMs += ms else screenOffMs += ms
            screenMeasured = true
            if (energyUah != null) {
                this.energyUah += energyUah * share
                energyMeasured = true
            }
            if (sleepMs != null) {
                this.sleepMs += sleepMs * share
                sleepMeasured = true
            }
        }

        fun toRollup(day: String, builtAt: Long): DailyRollup = DailyRollup(
            day = day,
            firstSampleTs = firstTs,
            lastSampleTs = lastTs,
            sampleCount = count,
            minLevel = minLevel,
            maxLevel = maxLevel,
            chargedMs = if (chargedMeasured) chargedMs.roundToLong() else null,
            dischargeMs = if (dischargeMeasured) dischargeMs.roundToLong() else null,
            energyAddedUah = if (energyMeasured) energyUah.roundToLong() else null,
            peakW = peakW,
            screenOnMs = if (screenMeasured) screenOnMs.roundToLong() else null,
            screenOffMs = if (screenMeasured) screenOffMs.roundToLong() else null,
            deepSleepMs = if (sleepMeasured) sleepMs.roundToLong() else null,
            builtAt = builtAt,
        )
    }
}
