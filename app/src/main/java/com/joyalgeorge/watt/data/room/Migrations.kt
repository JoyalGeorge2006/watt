package com.joyalgeorge.watt.data.room

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

/**
 * The schema the app wrote at database version 1, kept here so the upgrade path and its test both
 * describe the same file the phones already have.
 */
object LegacySchema {

    const val CREATE_SAMPLES = """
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
    """

    const val CREATE_SAMPLES_INDEX = "CREATE INDEX idx_samples_ts ON samples(ts)"
}

/**
 * Version 1 -> 2. The samples table and its index are untouched, so every measurement already on the
 * phone stays where it is. Version 2 adds the two tables that keep history after samples are pruned.
 */
val MIGRATION_1_2 = object : Migration(1, 2) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `session_segments` (
                `session_id` INTEGER NOT NULL,
                `start_ts` INTEGER NOT NULL,
                `end_ts` INTEGER NOT NULL,
                `start_level` INTEGER NOT NULL,
                `end_level` INTEGER NOT NULL,
                `added_uah` INTEGER,
                `peak_w` REAL,
                `duration_min` INTEGER NOT NULL,
                `cycles` REAL,
                `taper_start_pct` INTEGER,
                `day` TEXT NOT NULL,
                `curve_points` INTEGER NOT NULL,
                `curve` TEXT,
                PRIMARY KEY(`session_id`)
            )
            """.trimIndent()
        )
        db.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_session_segments_start_ts` ON `session_segments` (`start_ts`)"
        )
        db.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_session_segments_day` ON `session_segments` (`day`)"
        )
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `daily_rollups` (
                `day` TEXT NOT NULL,
                `first_ts` INTEGER NOT NULL,
                `last_ts` INTEGER NOT NULL,
                `sample_count` INTEGER NOT NULL,
                `min_level` INTEGER,
                `max_level` INTEGER,
                `charged_ms` INTEGER,
                `discharge_ms` INTEGER,
                `energy_added_uah` INTEGER,
                `peak_w` REAL,
                `screen_on_ms` INTEGER,
                `screen_off_ms` INTEGER,
                `deep_sleep_ms` INTEGER,
                `built_at` INTEGER NOT NULL,
                PRIMARY KEY(`day`)
            )
            """.trimIndent()
        )
    }
}
