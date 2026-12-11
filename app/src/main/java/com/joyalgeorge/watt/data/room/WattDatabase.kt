package com.joyalgeorge.watt.data.room

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

/**
 * The one database file Watt has ever written ("watt.db"). Version 2 adds session segments and daily
 * rollups; version 1 files are upgraded in place by [MIGRATION_1_2], which leaves the stored samples
 * exactly as they were.
 */
@Database(
    entities = [SampleEntity::class, SessionSegmentEntity::class, DailyRollupEntity::class],
    version = WattDatabase.VERSION,
    exportSchema = false,
)
abstract class WattDatabase : RoomDatabase() {

    abstract fun sampleDao(): SampleDao

    abstract fun segmentDao(): SessionSegmentDao

    abstract fun rollupDao(): DailyRollupDao

    companion object {
        const val NAME = "watt.db"
        const val VERSION = 2

        @Volatile
        private var instance: WattDatabase? = null

        fun get(context: Context): WattDatabase =
            instance ?: synchronized(this) {
                instance ?: build(context.applicationContext, NAME).also { instance = it }
            }

        /** Used by [get] and by the migration test, which opens a version 1 file on purpose. */
        fun build(
            context: Context,
            name: String = NAME,
            allowMainThreadQueries: Boolean = false,
        ): WattDatabase {
            val builder = Room.databaseBuilder(context, WattDatabase::class.java, name)
                .addMigrations(MIGRATION_1_2)
            if (allowMainThreadQueries) builder.allowMainThreadQueries()
            return builder.build()
        }
    }
}
