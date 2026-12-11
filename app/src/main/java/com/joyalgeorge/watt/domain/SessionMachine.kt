package com.joyalgeorge.watt.domain

import kotlin.math.max

/** How a charge session ended. */
enum class SessionEnd {
    /** The charger went away and stayed away for longer than a pause. */
    UNPLUGGED,

    /** The charger paused for longer than [SessionConfig.pauseSplitMs] and came back. */
    PAUSE_SPLIT,

    /** The phone held at a charge ceiling instead of charging on. */
    LIMIT_HOLD,

    /** No sample arrived in time, so the session stops at the last measurement. */
    SAMPLE_GAP,

    /** The recording ended while the phone was still charging. */
    END_OF_DATA,
}

/** Thresholds for the session state machine. Defaults are the app's rules. */
data class SessionConfig(
    /** A charger that comes back inside this window is the same session; past it the session splits. */
    val pauseSplitMs: Long = 60_000L,
    /** Plugged in, level not rising, for this long: the phone is holding at a charge limit. */
    val limitHoldMs: Long = 20 * 60_000L,
    /** Plugged samples further apart than this cannot describe one continuous charge. */
    val sampleGapMs: Long = 30 * 60_000L,
    /** A session that ends at or above this level covered the top of the curve. */
    val fullCoveragePct: Int = 98,
    /** Two points are the minimum that measures anything. */
    val minPoints: Int = 2,
)

/**
 * Splits a measured sample stream into charge sessions.
 *
 * The phone is plugged in or not, and nothing else is assumed. A session starts on the first plugged
 * sample, survives charger blips of [SessionConfig.pauseSplitMs] or less, and ends when:
 *
 *  - the charger goes away for longer than that pause ([SessionEnd.UNPLUGGED]);
 *  - the charger comes back after such a pause, which starts a new session ([SessionEnd.PAUSE_SPLIT]);
 *  - the level stops rising while plugged for [SessionConfig.limitHoldMs], which is a charge-limit
 *    hold; the session stops where the hold began ([SessionEnd.LIMIT_HOLD]);
 *  - plugged samples are further apart than [SessionConfig.sampleGapMs] ([SessionEnd.SAMPLE_GAP]);
 *  - the recording ends ([SessionEnd.END_OF_DATA]).
 *
 * A session's last point is the sample where charging stopped, so its end level is the level the
 * phone was actually at when it stopped charging.
 */
object SessionMachine {

    /** A charge that ends at or above this level covered the top of the curve. */
    const val FULL_COVERAGE_PCT = 98

    fun sessions(samples: List<Sample>, config: SessionConfig = SessionConfig()): List<ChargeSession> {
        val result = mutableListOf<ChargeSession>()
        val points = mutableListOf<Sample>()
        var open = false
        var tail: Sample? = null
        var holdStartTs: Long? = null
        var holdStartIndex = -1
        var holdLevel: Int? = null
        var holding = false
        var pauses = 0

        fun close(end: Sample, endedBy: SessionEnd, limitHold: Boolean = false) {
            if (points.size >= config.minPoints) {
                result += build(points, end, endedBy, limitHold, pauses)
            }
            points.clear()
            tail = null
            holdStartTs = null
            holdStartIndex = -1
            pauses = 0
            open = false
        }

        fun start(sample: Sample) {
            points.clear()
            points += sample
            tail = null
            holdStartTs = null
            holdStartIndex = -1
            holdLevel = null
            pauses = 0
            open = true
        }

        for (s in samples.sortedBy { it.ts }) {
            if (s.plugged != 0) {
                if (holding) {
                    val ceiling = holdLevel
                    if (ceiling != null && s.level > ceiling) {
                        // The hold ended: the phone is charging again, so this is a new session.
                        holding = false
                        start(s)
                    }
                    continue
                }
                if (!open) {
                    start(s)
                    continue
                }
                val last = points.last()
                val pending = tail
                if (pending != null) {
                    if (s.ts - pending.ts > config.pauseSplitMs) {
                        // The charger was away too long: close here and begin again.
                        close(pending, SessionEnd.PAUSE_SPLIT)
                        start(s)
                    } else {
                        // A blip: the charge never really stopped.
                        pauses += 1
                        points += pending
                        points += s
                        tail = null
                        holdStartTs = null
                        holdStartIndex = -1
                    }
                    continue
                }
                if (s.ts - last.ts > config.sampleGapMs) {
                    close(last, SessionEnd.SAMPLE_GAP)
                    start(s)
                    continue
                }
                if (s.level <= last.level) {
                    val since = holdStartTs ?: last.ts
                    if (holdStartTs == null) {
                        holdStartTs = since
                        holdStartIndex = points.size - 1
                    }
                    if (s.ts - since >= config.limitHoldMs) {
                        // The phone stopped charging at a ceiling: the session ends where the hold
                        // began, so the plateau is not counted as charging time.
                        while (points.size > holdStartIndex + 1) points.removeAt(points.size - 1)
                        close(points.last(), SessionEnd.LIMIT_HOLD, limitHold = true)
                        holding = true
                        holdLevel = last.level
                        continue
                    }
                } else {
                    holdStartTs = null
                    holdStartIndex = -1
                }
                points += s
            } else {
                // Unplugged. Hold the first such sample as the session's closing point; a charger
                // that returns inside the pause window folds it back in.
                if (open && tail == null) tail = s
            }
        }

        if (open) {
            val pending = tail
            val end = pending ?: points.lastOrNull()
            if (end != null) {
                close(end, if (pending != null) SessionEnd.UNPLUGGED else SessionEnd.END_OF_DATA)
            }
        }
        return result.sortedByDescending { it.startTs }
    }

    private fun build(
        points: List<Sample>,
        end: Sample,
        endedBy: SessionEnd,
        limitHold: Boolean,
        pauseCount: Int,
    ): ChargeSession {
        val first = points.first()
        val last = if (end.ts >= points.last().ts) end else points.last()
        val added = if (first.counterKnown && last.counterKnown && last.ts >= first.ts) {
            max(0L, last.counterUah - first.counterUah)
        } else {
            0L
        }
        val curve = if (last.ts > points.last().ts) points + last else points.toList()
        val peak = curve.mapNotNull { it.powerW }.maxOrNull()
        return ChargeSession(
            startTs = first.ts,
            endTs = last.ts,
            startLevel = first.level,
            endLevel = last.level,
            addedUah = added,
            peakW = peak,
            curve = curve,
            endedBy = endedBy,
            limitHold = limitHold,
            pauseCount = pauseCount,
        )
    }
}
