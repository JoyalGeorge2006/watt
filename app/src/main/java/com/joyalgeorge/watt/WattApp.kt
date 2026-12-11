package com.joyalgeorge.watt

import android.app.Application
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.media.AudioAttributes
import android.provider.Settings
import com.joyalgeorge.watt.data.BatteryReader
import com.joyalgeorge.watt.data.Prefs
import com.joyalgeorge.watt.data.Repository
import com.joyalgeorge.watt.data.RollupStore
import com.joyalgeorge.watt.service.RollupWork
import com.joyalgeorge.watt.data.WattDb
import com.joyalgeorge.watt.service.Channels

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
        reader = BatteryReader(this, prefs)
        store = RollupStore(db)
        repository = Repository(this, db, prefs, reader, store)
        createChannels()
        // Best effort: if the platform refuses the job the app still records and shows samples.
        runCatching { RollupWork.schedule(this) }
    }

    /** Creates every channel from [Channels.specs]; the rules live there so they can be tested. */
    private fun createChannels() {
        val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        Channels.specs().forEach { spec ->
            val channel = NotificationChannel(
                spec.id,
                getString(spec.nameRes),
                spec.importance,
            ).apply {
                description = getString(spec.descriptionRes)
                setShowBadge(spec.showBadge)
                if (spec.bypassDnd) {
                    // An alarm-usage sound is what makes the channel a real Do Not Disturb exception
                    // once the user has granted Watt notification policy access.
                    setBypassDnd(true)
                    enableVibration(true)
                    setSound(
                        Settings.System.DEFAULT_ALARM_ALERT_URI,
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_ALARM)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build(),
                    )
                    lockscreenVisibility = Notification.VISIBILITY_PUBLIC
                }
            }
            manager.createNotificationChannel(channel)
        }
    }

    companion object {
        /** Channel ids live in [Channels]; these stay for the code that already refers to them. */
        const val CHANNEL_MONITOR = Channels.MONITOR
        const val CHANNEL_ALARM = Channels.ALARM

        lateinit var instance: WattApp
            private set

        fun from(context: Context): WattApp = context.applicationContext as WattApp
    }
}
