package com.joyalgeorge.watt.data.room

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.test.core.app.ApplicationProvider
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/**
 * The upgrade path on a real version 1 file: the samples the app already wrote must still be there
 * afterwards, and the two new tables must be usable. Opening the database through Room also proves
 * the migrated schema matches what the entities expect, because Room validates it on open.
 */
@RunWith(RobolectricTestRunner::class)
class WattMigrationTest {

    private val context: Context = ApplicationProvider.getApplicationContext()
    private val name = "watt-migration-test.db"

    @Before
    fun setUp() {
        context.deleteDatabase(name)
    }

    @After
    fun tearDown() {
        context.deleteDatabase(name)
    }

    private fun writeVersionOneFile(samples: List<Pair<Long, Int>>) {
        val path = context.getDatabasePath(name)
        path.parentFile?.mkdirs()
        val legacy = SQLiteDatabase.openOrCreateDatabase(path, null)
        legacy.execSQL(LegacySchema.CREATE_SAMPLES)
        legacy.execSQL(LegacySchema.CREATE_SAMPLES_INDEX)
        for ((ts, level) in samples) {
            legacy.execSQL(
                "INSERT INTO samples (ts, level, counter, current, voltage, temp, plugged, screen, uptime, elapsed) " +
                    "VALUES ($ts, $level, 1234000, -500000, 4000, 30.5, 1, 0, $ts, $ts)",
            )
        }
        legacy.version = 1
        legacy.close()
    }

    @Test
    fun `a version one file keeps its samples and gains the new tables`() {
        writeVersionOneFile(listOf(1_000L to 42, 2_000L to 41))

        val database = WattDatabase.build(context, name, allowMainThreadQueries = true)
        val samples = database.sampleDao().since(0)

        assertEquals(2, samples.size)
        assertEquals(42, samples.first().level)
        assertEquals(1_234_000L, samples.first().counter)
        assertEquals(2_000L, samples.last().ts)

        database.segmentDao().upsertAll(
            listOf(
                SessionSegmentEntity(
                    sessionId = 1_000L,
                    startTs = 1_000L,
                    endTs = 2_000L,
                    startLevel = 42,
                    endLevel = 41,
                    addedUah = null,
                    peakW = null,
                    durationMin = 0L,
                    cycles = null,
                    taperStartPct = null,
                    day = "2026-12-06",
                    curvePoints = 0,
                    curve = null,
                ),
            ),
        )
        database.rollupDao().upsertAll(
            listOf(
                DailyRollupEntity(
                    day = "2026-12-06",
                    firstTs = 1_000L,
                    lastTs = 2_000L,
                    sampleCount = 2,
                    minLevel = 41,
                    maxLevel = 42,
                    chargedMs = 600_000L,
                    dischargeMs = null,
                    energyAddedUah = null,
                    peakW = 2.0,
                    screenOnMs = null,
                    screenOffMs = null,
                    deepSleepMs = null,
                    builtAt = 0L,
                ),
            ),
        )

        assertEquals(1, database.segmentDao().count())
        assertEquals(1, database.rollupDao().count())
        assertEquals("2026-12-06", database.rollupDao().all().single().day)
        database.close()
    }

    @Test
    fun `reopening an upgraded file still has the samples`() {
        writeVersionOneFile(listOf(5_000L to 88))

        val first = WattDatabase.build(context, name, allowMainThreadQueries = true)
        assertEquals(1, first.sampleDao().count())
        first.close()

        val second = WattDatabase.build(context, name, allowMainThreadQueries = true)
        assertEquals(1, second.sampleDao().count())
        assertEquals(88, second.sampleDao().last()!!.level)
        assertTrue(second.segmentDao().count() == 0)
        second.close()
    }
}
