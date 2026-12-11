package com.joyalgeorge.watt.data

import android.content.Context
import com.joyalgeorge.watt.data.room.WattDatabase
import com.joyalgeorge.watt.data.room.toEntity
import com.joyalgeorge.watt.domain.Sample

/**
 * The stored measurements, on Room. The method names are the ones the rest of the app already calls,
 * so the service and the pages did not have to change when the storage moved.
 *
 * Room refuses database work on the main thread, so callers read and write off the main thread: the
 * monitor service hands its inserts to a background coroutine and the repository already runs on
 * [kotlinx.coroutines.Dispatchers.IO].
 */
class WattDb(context: Context) {

    val database: WattDatabase = WattDatabase.get(context)

    fun insert(sample: Sample) {
        database.sampleDao().insert(sample.toEntity())
    }

    fun samplesSince(since: Long): List<Sample> =
        database.sampleDao().since(since).map { it.toSample() }

    fun allSamples(): List<Sample> = samplesSince(0)

    fun lastSample(): Sample? = database.sampleDao().last()?.toSample()

    fun count(): Int = database.sampleDao().count()

    /** The user asked to clear history, so the derived tables go with the samples. */
    fun deleteAll() {
        database.runInTransaction {
            database.sampleDao().deleteAll()
            database.segmentDao().deleteAll()
            database.rollupDao().deleteAll()
        }
    }

    fun prune(before: Long) {
        database.sampleDao().prune(before)
    }
}
