package com.joyalgeorge.watt.data.room

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query

/** Raw measurements. Every figure in the app is derived from these rows. */
@Dao
interface SampleDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    fun insert(sample: SampleEntity)

    @Query("SELECT * FROM samples WHERE ts >= :since ORDER BY ts ASC")
    fun since(since: Long): List<SampleEntity>

    @Query("SELECT * FROM samples ORDER BY ts DESC LIMIT 1")
    fun last(): SampleEntity?

    @Query("SELECT COUNT(*) FROM samples")
    fun count(): Int

    @Query("DELETE FROM samples WHERE ts < :before")
    fun prune(before: Long)

    @Query("DELETE FROM samples")
    fun deleteAll()
}

/** One row per charge session. Written once and kept, so history survives sample pruning. */
@Dao
interface SessionSegmentDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    fun upsertAll(segments: List<SessionSegmentEntity>)

    @Query("SELECT * FROM session_segments ORDER BY start_ts DESC")
    fun all(): List<SessionSegmentEntity>

    @Query("SELECT COUNT(*) FROM session_segments")
    fun count(): Int

    @Query("DELETE FROM session_segments")
    fun deleteAll()
}

/** One row per local day, rebuilt from whatever samples are still stored. */
@Dao
interface DailyRollupDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    fun upsertAll(rollups: List<DailyRollupEntity>)

    @Query("SELECT * FROM daily_rollups ORDER BY day DESC")
    fun all(): List<DailyRollupEntity>

    @Query("SELECT COUNT(*) FROM daily_rollups")
    fun count(): Int

    @Query("DELETE FROM daily_rollups")
    fun deleteAll()
}
