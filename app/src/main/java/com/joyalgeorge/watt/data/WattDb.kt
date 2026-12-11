package com.joyalgeorge.watt.data

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import com.joyalgeorge.watt.domain.Sample

/** Single table of raw measurements. Everything shown in the app is derived from these rows. */
class WattDb(context: Context) : SQLiteOpenHelper(context, "watt.db", null, 2) {

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE samples (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                ts INTEGER NOT NULL,
                level INTEGER NOT NULL,
                counter INTEGER NOT NULL,
                current INTEGER NOT NULL,
                voltage INTEGER NOT NULL,
                temp REAL NOT NULL,
                plugged INTEGER NOT NULL,
                screen INTEGER NOT NULL,
                uptime INTEGER NOT NULL,
                elapsed INTEGER NOT NULL
            )
            """.trimIndent()
        )
        db.execSQL("CREATE INDEX idx_samples_ts ON samples(ts)")
        createDerivedTables(db)
    }

    /**
     * Version 2 adds the derived tables. The samples are never dropped by an upgrade: they are the
     * measurements, and a migration that loses them loses the only thing this app cannot recompute.
     */
    private fun createDerivedTables(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS segments (
                session_id INTEGER PRIMARY KEY,
                start_ts INTEGER NOT NULL,
                end_ts INTEGER NOT NULL,
                start_level INTEGER NOT NULL,
                end_level INTEGER NOT NULL,
                added_uah INTEGER,
                peak_w REAL,
                duration_min INTEGER NOT NULL,
                cycles REAL,
                taper_start_pct INTEGER,
                day TEXT NOT NULL,
                curve TEXT NOT NULL
            )
            """.trimIndent()
        )
        db.execSQL("CREATE INDEX IF NOT EXISTS idx_segments_start ON segments(start_ts)")
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS daily_rollups (
                day TEXT PRIMARY KEY,
                first_ts INTEGER NOT NULL,
                last_ts INTEGER NOT NULL,
                sample_count INTEGER NOT NULL,
                min_level INTEGER,
                max_level INTEGER,
                charged_ms INTEGER,
                discharge_ms INTEGER,
                energy_uah INTEGER,
                peak_w REAL,
                screen_on_ms INTEGER,
                screen_off_ms INTEGER,
                deep_sleep_ms INTEGER,
                built_at INTEGER NOT NULL
            )
            """.trimIndent()
        )
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        if (oldVersion < 2) {
            // Keep every sample; only add what version 2 needs.
            createDerivedTables(db)
        }
    }

    fun insert(sample: Sample) {
        val values = ContentValues().apply {
            put("ts", sample.ts)
            put("level", sample.level)
            put("counter", sample.counterUah)
            put("current", sample.currentUa)
            put("voltage", sample.voltageMv)
            put("temp", sample.tempC)
            put("plugged", sample.plugged)
            put("screen", if (sample.screenOn) 1 else 0)
            put("uptime", sample.uptimeMs)
            put("elapsed", sample.elapsedMs)
        }
        writableDatabase.insert("samples", null, values)
    }

    fun samplesSince(since: Long): List<Sample> {
        val out = mutableListOf<Sample>()
        readableDatabase.rawQuery(
            "SELECT ts, level, counter, current, voltage, temp, plugged, screen, uptime, elapsed " +
                "FROM samples WHERE ts >= ? ORDER BY ts ASC",
            arrayOf(since.toString()),
        ).use { c ->
            while (c.moveToNext()) {
                out += Sample(
                    ts = c.getLong(0),
                    level = c.getInt(1),
                    counterUah = c.getLong(2),
                    currentUa = c.getInt(3),
                    voltageMv = c.getInt(4),
                    tempC = c.getDouble(5),
                    plugged = c.getInt(6),
                    screenOn = c.getInt(7) == 1,
                    uptimeMs = c.getLong(8),
                    elapsedMs = c.getLong(9),
                )
            }
        }
        return out
    }

    fun allSamples(): List<Sample> = samplesSince(0)

    fun lastSample(): Sample? = samplesSince(0).lastOrNull()

    fun count(): Int = readableDatabase.rawQuery("SELECT COUNT(*) FROM samples", null).use {
        if (it.moveToFirst()) it.getInt(0) else 0
    }

    fun deleteAll() {
        writableDatabase.delete("samples", null, null)
    }

    fun prune(before: Long) {
        writableDatabase.delete("samples", "ts < ?", arrayOf(before.toString()))
    }
}
