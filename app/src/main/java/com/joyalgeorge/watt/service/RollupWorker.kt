package com.joyalgeorge.watt.service

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.joyalgeorge.watt.data.RollupStore
import com.joyalgeorge.watt.data.room.WattDatabase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.concurrent.TimeUnit

/**
 * Builds the daily rollups and the session segments. Runs every six hours and once when the app is
 * opened, so a day is written down while its samples are still on the phone.
 */
class RollupWorker(
    appContext: Context,
    params: WorkerParameters,
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        val store = RollupStore(WattDatabase.get(applicationContext))
        val outcome = runCatching { store.rebuild() }
        outcome.fold(
            onSuccess = { Result.success() },
            onFailure = { if (runAttemptCount < 3) Result.retry() else Result.failure() },
        )
    }
}

/** Schedules the rollup job. Best effort: the app still records samples if this never runs. */
object RollupWork {

    const val PERIODIC_NAME = "watt-daily-rollups"
    private const val INTERVAL_HOURS = 6L

    fun schedule(context: Context) {
        val request = PeriodicWorkRequestBuilder<RollupWorker>(INTERVAL_HOURS, TimeUnit.HOURS).build()
        WorkManager.getInstance(context)
            .enqueueUniquePeriodicWork(PERIODIC_NAME, ExistingPeriodicWorkPolicy.KEEP, request)
    }
}
