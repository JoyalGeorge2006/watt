package com.joyalgeorge.watt.data

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/**
 * The version 1 to 2 upgrade must keep every stored sample: they are the measurements, and nothing
 * in the app can rebuild them. It only adds the two derived tables.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class MigrationTest {

    private fun writeVersionOne(context: Context) {
        context.deleteDatabase("watt.db")
        val db = SQLiteDatabase.openOrCreateDatabase(context.getDatabasePath("watt.db"), null)
        db.execSQL(
            """
            CREATE TABLE samples (
                id INTEGER PRIMARY KEY AUTOINCREMENT, ts INTEGER NOT NULL, level INTEGER NOT NULL,
                counter INTEGER NOT NULL, current INTEGER NOT NULL, voltage INTEGER NOT NULL,
                temp REAL NOT NULL, plugged INTEGER NOT NULL, screen INTEGER NOT NULL,
                uptime INTEGER NOT NULL, elapsed INTEGER NOT NULL
            )
            """.trimIndent(),
        )
        db.execSQL("CREATE INDEX idx_samples_ts ON samples(ts)")
        repeat(5) { i ->
            val values = ContentValues().apply {
                put("ts", 1_000L + i)
                put("level", 50 + i)
                put("counter", 1_000_000)
                put("current", 0)
                put("voltage", 4_000)
                put("temp", 30.0)
                put("plugged", 0)
                put("screen", 0)
                put("uptime", 1L)
                put("elapsed", 1L)
            }
            db.insert("samples", null, values)
        }
        db.version = 1
        db.close()
    }

    @Test
    fun theUpgradeKeepsEverySampleAndAddsTheDerivedTables() {
        val context = RuntimeEnvironment.getApplication()
        writeVersionOne(context)
        // Opening through the real helper runs onUpgrade from 1 to 2.
        val helper = WattDb(context)
        val db = helper.writableDatabase
        db.rawQuery("SELECT COUNT(*) FROM samples", null).use {
            assertTrue(it.moveToFirst())
            assertEquals(5, it.getInt(0))
        }
        db.rawQuery("SELECT COUNT(*) FROM segments", null).use {
            assertTrue(it.moveToFirst())
            assertEquals(0, it.getInt(0))
        }
        db.rawQuery("SELECT COUNT(*) FROM daily_rollups", null).use {
            assertTrue(it.moveToFirst())
            assertEquals(0, it.getInt(0))
        }
        assertEquals(2, db.version)
        helper.close()
    }
}
