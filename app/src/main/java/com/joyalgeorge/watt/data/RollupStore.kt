package com.joyalgeorge.watt.data

import android.content.ContentValues
import android.content.Context
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import com.joyalgeorge.watt.domain.Estimates
import com.joyalgeorge.watt.domain.rollup.CurveCodec
import com.joyalgeorge.watt.domain.rollup.DailyRollup
import com.joyalgeorge.watt.domain.rollup.RollupMath
import com.joyalgeorge.watt.domain.rollup.SessionSegment
import java.time.ZoneId

/**
 * Keeps the two derived tables current, on the same SQLite file the samples live in.
 *
 * This is the same idea as the lane's Room store, written as plain SQL because KSP cannot run under
 * AGP 9's built-in Kotlin. It runs before samples are pruned and from the daily worker, so a session
 * and its day are written down while the samples behind them still exist. It only ever upserts: a
 * row is replaced by a fresher row for the same session or day, never dropped.
 */
class RollupStore(
    private val db: WattDb,
    private val zone: ZoneId = ZoneId.systemDefault(),
) {

    /** Rebuilds both tables from the samples that are still stored. Call off the main thread. */
    fun rebuild(now: Long = System.currentTimeMillis()) {
        val samples = db.samplesSince(0)
        if (samples.isEmpty()) return
        val sessions = Estimates.sessions(samples)
        val capacityMah = Estimates.capacityEstimate(sessions)?.mah
        val segments = RollupMath.segments(sessions, capacityMah, zone)
        val days = RollupMath.rollups(samples, zone, now)
        val write = db.writableDatabase
        write.beginTransaction()
        try {
            segments.forEach { writeSegment(write, it) }
            days.forEach { writeDay(write, it) }
            write.setTransactionSuccessful()
        } finally {
            write.endTransaction()
        }
    }

    /** Newest first. Call off the main thread. */
    fun segments(limit: Int = 500): List<SessionSegment> {
        val out = mutableListOf<SessionSegment>()
        db.readableDatabase.rawQuery(
            "SELECT session_id, start_ts, end_ts, start_level, end_level, added_uah, peak_w, duration_min, " +
                "cycles, taper_start_pct, day, curve FROM segments ORDER BY start_ts DESC LIMIT ?",
            arrayOf(limit.toString()),
        ).use { cursor ->
            while (cursor.moveToNext()) out += cursor.toSegment()
        }
        return out
    }

    /** Newest day first. Call off the main thread. */
    fun rollups(limit: Int = 400): List<DailyRollup> {
        val out = mutableListOf<DailyRollup>()
        db.readableDatabase.rawQuery(
            "SELECT day, first_ts, last_ts, sample_count, min_level, max_level, charged_ms, discharge_ms, " +
                "energy_uah, peak_w, screen_on_ms, screen_off_ms, deep_sleep_ms, built_at FROM daily_rollups " +
                "ORDER BY day DESC LIMIT ?",
            arrayOf(limit.toString()),
        ).use { cursor ->
            while (cursor.moveToNext()) out += cursor.toDay()
        }
        return out
    }

    fun segmentCount(): Int = db.readableDatabase.rawQuery("SELECT COUNT(*) FROM segments", null).use {
        if (it.moveToFirst()) it.getInt(0) else 0
    }

    private fun writeSegment(db: SQLiteDatabase, segment: SessionSegment) {
        val values = ContentValues().apply {
            put("session_id", segment.sessionId)
            put("start_ts", segment.startTs)
            put("end_ts", segment.endTs)
            put("start_level", segment.startLevel)
            put("end_level", segment.endLevel)
            segment.addedUah?.let { put("added_uah", it) } ?: putNull("added_uah")
            segment.peakW?.let { put("peak_w", it) } ?: putNull("peak_w")
            put("duration_min", segment.durationMin)
            segment.cycles?.let { put("cycles", it) } ?: putNull("cycles")
            segment.taperStartPct?.let { put("taper_start_pct", it) } ?: putNull("taper_start_pct")
            put("day", segment.day)
            put("curve", CurveCodec.encode(segment.curve))
        }
        db.insertWithOnConflict("segments", null, values, SQLiteDatabase.CONFLICT_REPLACE)
    }

    private fun writeDay(db: SQLiteDatabase, day: DailyRollup) {
        val values = ContentValues().apply {
            put("day", day.day)
            put("first_ts", day.firstSampleTs)
            put("last_ts", day.lastSampleTs)
            put("sample_count", day.sampleCount)
            day.minLevel?.let { put("min_level", it) } ?: putNull("min_level")
            day.maxLevel?.let { put("max_level", it) } ?: putNull("max_level")
            day.chargedMs?.let { put("charged_ms", it) } ?: putNull("charged_ms")
            day.dischargeMs?.let { put("discharge_ms", it) } ?: putNull("discharge_ms")
            day.energyAddedUah?.let { put("energy_uah", it) } ?: putNull("energy_uah")
            day.peakW?.let { put("peak_w", it) } ?: putNull("peak_w")
            day.screenOnMs?.let { put("screen_on_ms", it) } ?: putNull("screen_on_ms")
            day.screenOffMs?.let { put("screen_off_ms", it) } ?: putNull("screen_off_ms")
            day.deepSleepMs?.let { put("deep_sleep_ms", it) } ?: putNull("deep_sleep_ms")
            put("built_at", day.builtAt)
        }
        db.insertWithOnConflict("daily_rollups", null, values, SQLiteDatabase.CONFLICT_REPLACE)
    }

    private fun Cursor.toSegment() = SessionSegment(
        sessionId = getLong(0),
        startTs = getLong(1),
        endTs = getLong(2),
        startLevel = getInt(3),
        endLevel = getInt(4),
        addedUah = if (isNull(5)) null else getLong(5),
        peakW = if (isNull(6)) null else getDouble(6),
        durationMin = getLong(7),
        cycles = if (isNull(8)) null else getDouble(8),
        taperStartPct = if (isNull(9)) null else getInt(9),
        day = getString(10),
        curve = CurveCodec.decode(getString(11)),
    )

    private fun Cursor.toDay() = DailyRollup(
        day = getString(0),
        firstSampleTs = getLong(1),
        lastSampleTs = getLong(2),
        sampleCount = getInt(3),
        minLevel = if (isNull(4)) null else getInt(4),
        maxLevel = if (isNull(5)) null else getInt(5),
        chargedMs = if (isNull(6)) null else getLong(6),
        dischargeMs = if (isNull(7)) null else getLong(7),
        energyAddedUah = if (isNull(8)) null else getLong(8),
        peakW = if (isNull(9)) null else getDouble(9),
        screenOnMs = if (isNull(10)) null else getLong(10),
        screenOffMs = if (isNull(11)) null else getLong(11),
        deepSleepMs = if (isNull(12)) null else getLong(12),
        builtAt = getLong(13),
    )
}
