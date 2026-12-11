package com.joyalgeorge.watt.service

import android.app.NotificationManager
import android.media.AudioAttributes
import com.joyalgeorge.watt.R

/**
 * One notification channel, described as plain data. Keeping the rules here means the questions that
 * matter, does the alarm break through Do Not Disturb, is the recording notice suppressed, is there a
 * channel for everything else, can be answered by a unit test instead of by a phone.
 */
data class ChannelSpec(
    val id: String,
    val nameRes: Int,
    val descriptionRes: Int,
    val importance: Int,
    val bypassDnd: Boolean = false,
    val usage: Int = AudioAttributes.USAGE_NOTIFICATION,
    val showBadge: Boolean = false,
)

object Channels {

    /** The silent recording notice, shown. */
    const val MONITOR = "watt.monitor"

    /** The same notice on a suppressed channel, for when the user hides it. */
    const val MONITOR_HIDDEN = "watt.monitor.hidden"

    /** The charge alarm as it has always been. */
    const val ALARM = "watt.alarm"

    /** The charge alarm again, this time allowed through Do Not Disturb. */
    const val ALARM_DND = "watt.alarm.dnd"

    /** Everything that is not the alarm and not the recording notice. */
    const val OTHER = "watt.other"

    fun specs(): List<ChannelSpec> = listOf(
        ChannelSpec(
            id = MONITOR,
            nameRes = R.string.notif_channel_monitor,
            descriptionRes = R.string.notif_channel_monitor_desc,
            importance = NotificationManager.IMPORTANCE_MIN,
        ),
        ChannelSpec(
            id = MONITOR_HIDDEN,
            nameRes = R.string.notif_channel_monitor_hidden,
            descriptionRes = R.string.notif_channel_monitor_hidden_desc,
            importance = NotificationManager.IMPORTANCE_NONE,
        ),
        ChannelSpec(
            id = ALARM,
            nameRes = R.string.notif_channel_alarm,
            descriptionRes = R.string.notif_channel_alarm_desc,
            importance = NotificationManager.IMPORTANCE_HIGH,
        ),
        ChannelSpec(
            id = ALARM_DND,
            nameRes = R.string.notif_channel_alarm_dnd,
            descriptionRes = R.string.notif_channel_alarm_dnd_desc,
            importance = NotificationManager.IMPORTANCE_HIGH,
            bypassDnd = true,
            usage = AudioAttributes.USAGE_ALARM,
            showBadge = true,
        ),
        ChannelSpec(
            id = OTHER,
            nameRes = R.string.notif_channel_other,
            descriptionRes = R.string.notif_channel_other_desc,
            importance = NotificationManager.IMPORTANCE_DEFAULT,
        ),
    )

    /**
     * Where the charge alarm posts. Android only honours a channel's Do Not Disturb bypass while Watt
     * holds notification policy access, so the plain alarm channel is used until the user grants it.
     */
    fun alarmChannel(dndAccessGranted: Boolean): String = if (dndAccessGranted) ALARM_DND else ALARM

    /** Where the recording notice posts: the suppressed channel while the user has hidden it. */
    fun monitorChannel(hidden: Boolean): String = if (hidden) MONITOR_HIDDEN else MONITOR
}
