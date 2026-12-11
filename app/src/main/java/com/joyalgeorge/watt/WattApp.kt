package com.joyalgeorge.watt

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import com.joyalgeorge.watt.data.BatteryReader
import com.joyalgeorge.watt.data.Prefs
import com.joyalgeorge.watt.data.Repository
import com.joyalgeorge.watt.data.RollupStore
import com.joyalgeorge.watt.data.WattDb
import com.joyalgeorge.watt.service.RollupWork

class WattApp : Application() {

    lateinit var prefs: Prefs
        private set
    lateinit var db: WattDb
        private set
    lateinit var reader: BatteryReader
        private set
    lateinit var store: RollupStore
        private set
    lateinit var repository: Repository
        private set

    override fun onCreate() {
        super.onCreate()
        instance = this
        prefs = Prefs(this)
        db = WattDb(this)
        reader = BatteryReader(this)
        store = RollupStore(db.database)
        repository = Repository(this, db, prefs, reader, store)
        createChannels()
        // Best effort: if the platform refuses the job the app still records and shows samples.
        runCatching { RollupWork.schedule(this) }
    }

    private fun createChannels() {
        val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val monitor = NotificationChannel(
            CHANNEL_MONITOR,
            getString(R.string.notif_channel_monitor),
            NotificationManager.IMPORTANCE_MIN,
        ).apply {
            description = "Silent status while Watt is recording measurements."
            setShowBadge(false)
        }
        val alarm = NotificationChannel(
            CHANNEL_ALARM,
            getString(R.string.notif_channel_alarm),
            NotificationManager.IMPORTANCE_HIGH,
        ).apply {
            description = "Tells you when your battery reaches the charge alarm."
        }
        manager.createNotificationChannel(monitor)
        manager.createNotificationChannel(alarm)
    }

    companion object {
        const val CHANNEL_MONITOR = "watt.monitor"
        const val CHANNEL_ALARM = "watt.alarm"

        lateinit var instance: WattApp
            private set

        fun from(context: Context): WattApp = context.applicationContext as WattApp
    }
}
