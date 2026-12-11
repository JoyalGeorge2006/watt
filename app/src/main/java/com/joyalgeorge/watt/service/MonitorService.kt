package com.joyalgeorge.watt.service

import android.Manifest
import android.app.Notification
import android.app.PendingIntent
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.joyalgeorge.watt.MainActivity
import com.joyalgeorge.watt.R
import com.joyalgeorge.watt.WattApp
import com.joyalgeorge.watt.domain.QuietHours
import com.joyalgeorge.watt.domain.Sample
import com.joyalgeorge.watt.domain.SamplingPolicy
import java.util.Calendar
import kotlin.concurrent.thread

/**
 * Records battery samples while the app is installed so every figure has a measurement behind it.
 * A sample lands every 20 seconds on a charger and every 30 off it, plus one on every plug or screen
 * change. Silent, low-importance notification; no network.
 */
class MonitorService : Service() {

    private lateinit var app: WattApp
    private val handler = Handler(Looper.getMainLooper())
    private var receiver: BroadcastReceiver? = null
    private var screenReceiver: BroadcastReceiver? = null
    private var lastStored: Sample? = null
    private var lastPersistTs = 0L
    private var lastPruneTs = 0L
    private var alarmFiredThisSession = false

    private val tick = object : Runnable {
        override fun run() {
            handleSample()
            handler.postDelayed(this, SamplingPolicy.CHARGING_INTERVAL_MS / 2)
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        app = WattApp.from(this)
        startForeground(NOTIFICATION_ID, buildNotification())
        thread {
            lastStored = runCatching { app.db.lastSample() }.getOrNull()
            lastPersistTs = lastStored?.ts ?: 0L
        }
        register()
        handler.post(tick)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (receiver == null) register()
        if (intent?.action == ACTION_REFRESH) {
            // Re-post so a change to how the notice is shown takes effect immediately.
            runCatching { startForeground(NOTIFICATION_ID, buildNotification()) }
        }
        return START_STICKY
    }

    override fun onDestroy() {
        handler.removeCallbacks(tick)
        receiver?.let { runCatching { unregisterReceiver(it) } }
        screenReceiver?.let { runCatching { unregisterReceiver(it) } }
        receiver = null
        screenReceiver = null
        super.onDestroy()
    }

    private fun register() {
        val battery = object : BroadcastReceiver() {
            override fun onReceive(context: Context?, intent: Intent?) = handleSample()
        }
        val screen = object : BroadcastReceiver() {
            override fun onReceive(context: Context?, intent: Intent?) = handleSample()
        }
        val batteryFilter = IntentFilter(Intent.ACTION_BATTERY_CHANGED).apply {
            addAction(Intent.ACTION_POWER_CONNECTED)
            addAction(Intent.ACTION_POWER_DISCONNECTED)
        }
        val screenFilter = IntentFilter().apply {
            addAction(Intent.ACTION_SCREEN_ON)
            addAction(Intent.ACTION_SCREEN_OFF)
            addAction(Intent.ACTION_USER_PRESENT)
        }
        receiver = battery
        screenReceiver = screen
        runCatching { registerReceiver(battery, batteryFilter) }
        runCatching { registerReceiver(screen, screenFilter) }
    }

    @Synchronized
    private fun handleSample() {
        val sample = app.reader.snapshot() ?: return
        val previous = lastStored
        if (previous != null && previous.plugged != 0 && sample.plugged == 0) {
            alarmFiredThisSession = false
        }
        if (SamplingPolicy.shouldPersist(previous, sample, lastPersistTs)) {
            lastPersistTs = sample.ts
            lastStored = sample
            thread { runCatching { app.db.insert(sample) } }
        }
        if (sample.ts - lastPruneTs > 6 * 3_600_000L) {
            lastPruneTs = sample.ts
            val cutoff = sample.ts - 120L * 24 * 3_600_000L
            thread {
                // Write the sessions and days down before the samples behind them are pruned.
                runCatching { app.store.rebuild(sample.ts) }
                runCatching { app.db.prune(cutoff) }
            }
        }
        checkAlarm(sample)
    }

    private fun checkAlarm(sample: Sample) {
        val prefs = app.prefs
        if (!prefs.alarmEnabled || sample.plugged == 0) return
        if (sample.level < prefs.alarmThreshold) return
        if (alarmFiredThisSession) return
        val minuteOfDay = Calendar.getInstance().let { it.get(Calendar.HOUR_OF_DAY) * 60 + it.get(Calendar.MINUTE) }
        if (prefs.quietEnabled && QuietHours.contains(minuteOfDay, prefs.quietStart, prefs.quietEnd)) return
        alarmFiredThisSession = true
        prefs.lastAlarmSessionTs = sample.ts
        notifyAlarm(sample.level)
    }

    private fun notifyAlarm(level: Int) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            return
        }
        val open = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        // The Do Not Disturb channel only works once Android has granted Watt policy access; before
        // that the alarm would be silenced there, so the plain alarm channel is the honest choice.
        val channel = Channels.alarmChannel(PowerPolicy.hasDndAccess(this))
        val notification = NotificationCompat.Builder(this, channel)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle("Battery at $level%")
            .setContentText("Time to unplug, if you are charging to ${app.prefs.alarmThreshold}%.")
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setAutoCancel(true)
            .setContentIntent(open)
            .build()
        runCatching {
            val manager = getSystemService(Context.NOTIFICATION_SERVICE) as android.app.NotificationManager
            manager.notify(ALARM_NOTIFICATION_ID, notification)
        }
    }

    private fun buildNotification(): Notification {
        val open = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        return NotificationCompat.Builder(this, Channels.monitorChannel(app.prefs.hideMonitorNotification))
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(getString(R.string.notif_monitor_title))
            .setContentText(getString(R.string.notif_monitor_text))
            .setPriority(NotificationCompat.PRIORITY_MIN)
            .setOngoing(true)
            .setSilent(true)
            .setShowWhen(false)
            .setLocalOnly(true)
            .setContentIntent(open)
            .build()
    }

    companion object {
        private const val NOTIFICATION_ID = 42
        private const val ALARM_NOTIFICATION_ID = 43
        private const val ACTION_REFRESH = "com.joyalgeorge.watt.action.REFRESH_NOTICE"

        /** Re-post the recording notice after the user changes how it is shown. */
        fun refresh(context: Context) {
            runCatching {
                context.startService(
                    Intent(context, MonitorService::class.java).setAction(ACTION_REFRESH)
                )
            }
        }

        fun start(context: Context) {
            val intent = Intent(context, MonitorService::class.java)
            runCatching { ContextCompat.startForegroundService(context, intent) }
        }

        fun stop(context: Context) {
            runCatching { context.stopService(Intent(context, MonitorService::class.java)) }
        }
    }
}
