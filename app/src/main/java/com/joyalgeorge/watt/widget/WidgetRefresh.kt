package com.joyalgeorge.watt.widget

import android.content.Context
import androidx.glance.appwidget.updateAll
import kotlinx.coroutines.launch
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import java.util.concurrent.TimeUnit

/**
 * When the widget redraws. Watt already samples the battery from a running service, so the widget
 * is pushed from there rather than polled: no extra wakeups and no network. The throttle keeps a
 * redraw to at most one a minute, and a half-hourly worker covers the case where the service is not
 * running at all.
 */
object WidgetRefresh {

    const val MIN_INTERVAL_MS = 60_000L

    @Volatile
    private var lastPush = 0L

    /** True when a push is due. Plug, unplug and full charge force one regardless of the throttle. */
    fun shouldPush(now: Long, lastPushAt: Long, force: Boolean): Boolean =
        force || now - lastPushAt >= MIN_INTERVAL_MS

    private val scope = kotlinx.coroutines.CoroutineScope(
        kotlinx.coroutines.SupervisorJob() + kotlinx.coroutines.Dispatchers.IO,
    )

    private fun widgets() = listOf(
        WattWidgetSmall(),
        WattWidgetWide(),
        WattWidgetLarge(),
        WattWidgetSquare(),
    )

    suspend fun push(context: Context, force: Boolean = false) {
        val now = System.currentTimeMillis()
        if (!shouldPush(now, lastPush, force)) return
        // Only a redraw that actually happened may use up the throttle window.
        val ok = runCatching { widgets().forEach { it.updateAll(context) } }.isSuccess
        if (ok) lastPush = now
    }

    /** Called when a widget is added: schedule the fallback and draw it at once. */
    fun onWidgetAdded(context: Context) {
        scheduleFallback(context)
        scope.launch { push(context, force = true) }
    }

    /** A half-hourly redraw, so a widget with a dead service still catches up. */
    fun scheduleFallback(context: Context) {
        runCatching {
            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                "watt-widget-refresh",
                ExistingPeriodicWorkPolicy.KEEP,
                PeriodicWorkRequestBuilder<WidgetRefreshWorker>(30, TimeUnit.MINUTES).build(),
            )
        }
    }
}

class WidgetRefreshWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        WidgetRefresh.push(applicationContext, force = true)
        return Result.success()
    }
}
