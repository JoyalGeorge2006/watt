package com.joyalgeorge.watt.service

import android.app.NotificationManager
import android.media.AudioAttributes
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The channel rules, without a phone. What matters here is which notification can interrupt, and
 * that the charge alarm and the recording notice can never share a channel.
 */
class ChannelsTest {

    private val specs = Channels.specs().associateBy { it.id }

    @Test
    fun `the charge alarm has a channel that works in do not disturb`() {
        val dnd = specs.getValue(Channels.ALARM_DND)
        assertTrue(dnd.bypassDnd)
        assertEquals(NotificationManager.IMPORTANCE_HIGH, dnd.importance)
        assertEquals(AudioAttributes.USAGE_ALARM, dnd.usage)
    }

    @Test
    fun `the existing alarm channel is kept alongside it`() {
        val alarm = specs.getValue(Channels.ALARM)
        assertFalse(alarm.bypassDnd)
        assertEquals(NotificationManager.IMPORTANCE_HIGH, alarm.importance)
        assertNotEquals(alarm.id, Channels.ALARM_DND)
    }

    @Test
    fun `everything else gets its own channel`() {
        val other = specs.getValue(Channels.OTHER)
        assertEquals(NotificationManager.IMPORTANCE_DEFAULT, other.importance)
        assertFalse(other.bypassDnd)
        assertNotEquals(Channels.ALARM, other.id)
        assertNotEquals(Channels.MONITOR, other.id)
    }

    @Test
    fun `channel ids and names are all distinct`() {
        val list = Channels.specs()
        assertEquals(list.size, list.map { it.id }.toSet().size)
        assertEquals(list.size, list.map { it.nameRes }.toSet().size)
    }

    @Test
    fun `the recording notice is silent when shown and suppressed when hidden`() {
        assertEquals(NotificationManager.IMPORTANCE_MIN, specs.getValue(Channels.MONITOR).importance)
        assertEquals(NotificationManager.IMPORTANCE_NONE, specs.getValue(Channels.MONITOR_HIDDEN).importance)
    }

    @Test
    fun `hiding the notice moves it off the shown channel`() {
        assertEquals(Channels.MONITOR, Channels.monitorChannel(hidden = false))
        assertEquals(Channels.MONITOR_HIDDEN, Channels.monitorChannel(hidden = true))
    }

    @Test
    fun `the alarm uses the do not disturb channel only when android granted access`() {
        assertEquals(Channels.ALARM_DND, Channels.alarmChannel(dndAccessGranted = true))
        assertEquals(Channels.ALARM, Channels.alarmChannel(dndAccessGranted = false))
    }

    @Test
    fun `hiding the notice never touches the channel the alarm fires on`() {
        for (granted in listOf(true, false)) {
            val alarm = Channels.alarmChannel(granted)
            assertNotEquals(alarm, Channels.monitorChannel(hidden = false))
            assertNotEquals(alarm, Channels.monitorChannel(hidden = true))
        }
    }
}
