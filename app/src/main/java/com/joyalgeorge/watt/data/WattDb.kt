package com.joyalgeorge.watt.data

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import com.joyalgeorge.watt.domain.Sample

/** Single table of raw measurements. Everything shown in the app is derived from these rows. */
class WattDb(context: Context) : SQLiteOpenHelper(context, "watt.db", null, 1) {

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
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        db.execSQL("DROP TABLE IF EXISTS samples")
        onCreate(db)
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
