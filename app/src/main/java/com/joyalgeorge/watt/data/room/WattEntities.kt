package com.joyalgeorge.watt.data.room

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.joyalgeorge.watt.domain.Sample
import com.joyalgeorge.watt.domain.rollup.CurveCodec
import com.joyalgeorge.watt.domain.rollup.DailyRollup
import com.joyalgeorge.watt.domain.rollup.SessionSegment

/**
 * Room rows for the three tables Watt keeps.
 *
 * [SampleEntity] keeps the column names of the SQLite schema the app shipped with at version 1, so
 * the upgrade to version 2 adopts the existing file and every sample already on the phone stays
 * readable. The other two tables are new in version 2 and hold what would otherwise disappear when
 * old samples are pruned: one row per charge session and one row per local day.
 */
@Entity(tableName = "samples", indices = [Index(value = ["ts"], name = "idx_samples_ts")])
data class SampleEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val ts: Long,
    val level: Int,
    val counter: Long,
    val current: Int,
    val voltage: Int,
    val temp: Double,
    val plugged: Int,
    val screen: Int,
    val uptime: Long,
    val elapsed: Long,
) {
    fun toSample(): Sample = Sample(
        ts = ts,
        level = level,
        counterUah = counter,
        currentUa = current,
        voltageMv = voltage,
        tempC = temp,
        plugged = plugged,
        screenOn = screen == 1,
        uptimeMs = uptime,
        elapsedMs = elapsed,
    )
}

fun Sample.toEntity(id: Long = 0): SampleEntity = SampleEntity(
    id = id,
    ts = ts,
    level = level,
    counter = counterUah,
    current = currentUa,
    voltage = voltageMv,
    temp = tempC,
    plugged = plugged,
    screen = if (screenOn) 1 else 0,
    uptime = uptimeMs,
    elapsed = elapsedMs,
)

@Entity(
    tableName = "session_segments",
    indices = [
        Index(value = ["start_ts"], name = "index_session_segments_start_ts"),
        Index(value = ["day"], name = "index_session_segments_day"),
    ],
)
data class SessionSegmentEntity(
    @PrimaryKey @ColumnInfo(name = "session_id") val sessionId: Long,
    @ColumnInfo(name = "start_ts") val startTs: Long,
    @ColumnInfo(name = "end_ts") val endTs: Long,
    @ColumnInfo(name = "start_level") val startLevel: Int,
    @ColumnInfo(name = "end_level") val endLevel: Int,
    @ColumnInfo(name = "added_uah") val addedUah: Long?,
    @ColumnInfo(name = "peak_w") val peakW: Double?,
    @ColumnInfo(name = "duration_min") val durationMin: Long,
    val cycles: Double?,
    @ColumnInfo(name = "taper_start_pct") val taperStartPct: Int?,
    val day: String,
    @ColumnInfo(name = "curve_points") val curvePoints: Int,
    val curve: String?,
)

@Entity(tableName = "daily_rollups")
data class DailyRollupEntity(
    @PrimaryKey val day: String,
    @ColumnInfo(name = "first_ts") val firstTs: Long,
    @ColumnInfo(name = "last_ts") val lastTs: Long,
    @ColumnInfo(name = "sample_count") val sampleCount: Int,
    @ColumnInfo(name = "min_level") val minLevel: Int?,
    @ColumnInfo(name = "max_level") val maxLevel: Int?,
    @ColumnInfo(name = "charged_ms") val chargedMs: Long?,
    @ColumnInfo(name = "discharge_ms") val dischargeMs: Long?,
    @ColumnInfo(name = "energy_added_uah") val energyAddedUah: Long?,
    @ColumnInfo(name = "peak_w") val peakW: Double?,
    @ColumnInfo(name = "screen_on_ms") val screenOnMs: Long?,
    @ColumnInfo(name = "screen_off_ms") val screenOffMs: Long?,
    @ColumnInfo(name = "deep_sleep_ms") val deepSleepMs: Long?,
    @ColumnInfo(name = "built_at") val builtAt: Long,
)

fun SessionSegment.toEntity(): SessionSegmentEntity = SessionSegmentEntity(
    sessionId = sessionId,
    startTs = startTs,
    endTs = endTs,
    startLevel = startLevel,
    endLevel = endLevel,
    addedUah = addedUah,
    peakW = peakW,
    durationMin = durationMin,
    cycles = cycles,
    taperStartPct = taperStartPct,
    day = day,
    curvePoints = curve.size,
    curve = CurveCodec.encode(curve).ifEmpty { null },
)

fun SessionSegmentEntity.toDomain(): SessionSegment = SessionSegment(
    sessionId = sessionId,
    startTs = startTs,
    endTs = endTs,
    startLevel = startLevel,
    endLevel = endLevel,
    addedUah = addedUah,
    peakW = peakW,
    durationMin = durationMin,
    cycles = cycles,
    taperStartPct = taperStartPct,
    day = day,
    curve = CurveCodec.decode(curve),
)

fun DailyRollup.toEntity(): DailyRollupEntity = DailyRollupEntity(
    day = day,
    firstTs = firstSampleTs,
    lastTs = lastSampleTs,
    sampleCount = sampleCount,
    minLevel = minLevel,
    maxLevel = maxLevel,
    chargedMs = chargedMs,
    dischargeMs = dischargeMs,
    energyAddedUah = energyAddedUah,
    peakW = peakW,
    screenOnMs = screenOnMs,
    screenOffMs = screenOffMs,
    deepSleepMs = deepSleepMs,
    builtAt = builtAt,
)

fun DailyRollupEntity.toDomain(): DailyRollup = DailyRollup(
    day = day,
    firstSampleTs = firstTs,
    lastSampleTs = lastTs,
    sampleCount = sampleCount,
    minLevel = minLevel,
    maxLevel = maxLevel,
    chargedMs = chargedMs,
    dischargeMs = dischargeMs,
    energyAddedUah = energyAddedUah,
    peakW = peakW,
    screenOnMs = screenOnMs,
    screenOffMs = screenOffMs,
    deepSleepMs = deepSleepMs,
    builtAt = builtAt,
)
