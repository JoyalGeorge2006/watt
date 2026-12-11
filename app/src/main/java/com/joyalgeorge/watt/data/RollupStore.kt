package com.joyalgeorge.watt.data

import com.joyalgeorge.watt.data.room.WattDatabase
import com.joyalgeorge.watt.data.room.toDomain
import com.joyalgeorge.watt.data.room.toEntity
import com.joyalgeorge.watt.domain.Estimates
import com.joyalgeorge.watt.domain.rollup.DailyRollup
import com.joyalgeorge.watt.domain.rollup.RollupMath
import com.joyalgeorge.watt.domain.rollup.SessionSegment
import java.time.ZoneId

/**
 * Keeps the two derived tables current. Runs before samples are pruned and from the daily worker, so
 * a session and its day are written down while the samples behind them still exist. It only ever
 * upserts: a row is replaced by a fresher row for the same session or day, never dropped.
 */
class RollupStore(
    private val database: WattDatabase,
    private val zone: ZoneId = ZoneId.systemDefault(),
) {

    /**
     * Rebuilds both tables from the samples that are still stored. Call off the main thread.
     * Sessions and days older than the stored samples are left alone, which is what keeps history.
     */
    fun rebuild(now: Long = System.currentTimeMillis()) {
        val samples = database.sampleDao().since(0).map { it.toSample() }
        if (samples.isEmpty()) return
        val sessions = Estimates.sessions(samples)
        val capacityMah = Estimates.capacityEstimate(sessions)?.mah
        val segments = RollupMath.segments(sessions, capacityMah, zone).map { it.toEntity() }
        val days = RollupMath.rollups(samples, zone, now).map { it.toEntity() }
        database.runInTransaction {
            database.segmentDao().upsertAll(segments)
            database.rollupDao().upsertAll(days)
        }
    }

    /** Newest first. Call off the main thread. */
    fun segments(): List<SessionSegment> = database.segmentDao().all().map { it.toDomain() }

    /** Newest day first. Call off the main thread. */
    fun rollups(): List<DailyRollup> = database.rollupDao().all().map { it.toDomain() }

    fun segmentCount(): Int = database.segmentDao().count()
}
