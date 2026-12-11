package com.joyalgeorge.watt.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Every branch of the session state machine: the pause rule, the charge-limit hold, sample gaps,
 * the two ways a session can end, and the 98% full-coverage mark.
 */
class SessionMachineTest {

    private val minute = 60_000L

    private fun sample(
        ts: Long,
        level: Int,
        plugged: Int = 1,
        counterUah: Long = -1,
        currentUa: Int = 0,
        voltageMv: Int = 0,
        screenOn: Boolean = false,
    ) = Sample(ts, level, counterUah, currentUa, voltageMv, 30.0, plugged, screenOn, ts, ts)

    @Test
    fun `session starts on the first plugged sample and ends at the unplug sample`() {
        val samples = listOf(
            sample(0, 20),
            sample(minute, 25),
            sample(2 * minute, 30),
            sample(3 * minute, 31, plugged = 0),
        )
        val sessions = SessionMachine.sessions(samples)
        assertEquals(1, sessions.size)
        val s = sessions.first()
        assertEquals(0L, s.startTs)
        assertEquals(3 * minute, s.endTs)
        assertEquals(20, s.startLevel)
        assertEquals(31, s.endLevel)
        assertEquals(SessionEnd.UNPLUGGED, s.endedBy)
        assertEquals(0, s.pauseCount)
        assertFalse(s.limitHold)
    }

    @Test
    fun `a charger blip of 60 seconds or less stays one session`() {
        val samples = listOf(
            sample(0, 10),
            sample(minute, 20),
            sample(2 * minute, 22, plugged = 0),
            sample(3 * minute, 23),
            sample(4 * minute, 24),
        )
        val sessions = SessionMachine.sessions(samples)
        assertEquals(1, sessions.size)
        val s = sessions.first()
        assertEquals(1, s.pauseCount)
        assertEquals(24, s.endLevel)
        assertEquals(SessionEnd.END_OF_DATA, s.endedBy)
    }

    @Test
    fun `a pause longer than 60 seconds splits the session`() {
        val samples = listOf(
            sample(0, 10),
            sample(minute, 20),
            sample(2 * minute, 22, plugged = 0),
            sample(5 * minute, 25),
            sample(6 * minute, 26),
        )
        val sessions = SessionMachine.sessions(samples)
        assertEquals(2, sessions.size)
        val newest = sessions.first()
        assertEquals(5 * minute, newest.startTs)
        assertEquals(26, newest.endLevel)
        val older = sessions.last()
        assertEquals(22, older.endLevel)
        assertEquals(2 * minute, older.endTs)
        assertEquals(SessionEnd.PAUSE_SPLIT, older.endedBy)
    }

    @Test
    fun `the pause window can be tightened`() {
        val samples = listOf(
            sample(0, 10),
            sample(minute, 20),
            sample(2 * minute, 22, plugged = 0),
            sample(2 * minute + 30_000L, 25),
            sample(3 * minute, 26),
        )
        val loose = SessionMachine.sessions(samples)
        assertEquals(1, loose.size)
        val tight = SessionMachine.sessions(samples, SessionConfig(pauseSplitMs = 10_000L))
        assertEquals(2, tight.size)
    }

    @Test
    fun `plugged samples more than 30 minutes apart split`() {
        val samples = listOf(
            sample(0, 10),
            sample(minute, 12),
            sample(40 * minute, 20),
            sample(41 * minute, 21),
        )
        val sessions = SessionMachine.sessions(samples)
        assertEquals(2, sessions.size)
        assertEquals(SessionEnd.SAMPLE_GAP, sessions.last().endedBy)
        assertEquals(12, sessions.last().endLevel)
        assertEquals(20, sessions.first().startLevel)
    }

    @Test
    fun `a charge limit hold ends the session where the hold began`() {
        val samples = buildList {
            add(sample(0, 60))
            add(sample(minute, 61))
            add(sample(2 * minute, 62))
            for (i in 1..25) add(sample(2 * minute + i * minute, 62))
        }
        val sessions = SessionMachine.sessions(samples)
        assertEquals(1, sessions.size)
        val s = sessions.first()
        assertTrue(s.limitHold)
        assertEquals(SessionEnd.LIMIT_HOLD, s.endedBy)
        assertEquals(2 * minute, s.endTs)
        assertEquals(62, s.endLevel)
    }

    @Test
    fun `charging again after a hold starts a new session`() {
        val samples = buildList {
            add(sample(0, 60))
            add(sample(minute, 61))
            add(sample(2 * minute, 62))
            for (i in 1..21) add(sample(2 * minute + i * minute, 62))
            add(sample(30 * minute, 63))
            add(sample(31 * minute, 64))
        }
        val sessions = SessionMachine.sessions(samples)
        assertEquals(2, sessions.size)
        val newest = sessions.first()
        assertEquals(30 * minute, newest.startTs)
        assertEquals(63, newest.startLevel)
        assertEquals(64, newest.endLevel)
        assertEquals(62, sessions.last().endLevel)
        assertTrue(sessions.last().limitHold)
    }

    @Test
    fun `a hold shorter than the limit stays in one session`() {
        val samples = listOf(
            sample(0, 60),
            sample(minute, 61),
            sample(2 * minute, 61),
            sample(3 * minute, 61),
            sample(4 * minute, 61),
            sample(5 * minute, 62),
        )
        val sessions = SessionMachine.sessions(samples)
        assertEquals(1, sessions.size)
        assertFalse(sessions.first().limitHold)
        assertEquals(62, sessions.first().endLevel)
    }

    @Test
    fun `recording that ends while charging closes the session`() {
        val sessions = SessionMachine.sessions(
            listOf(sample(0, 40), sample(minute, 45), sample(2 * minute, 50)),
        )
        assertEquals(1, sessions.size)
        assertEquals(SessionEnd.END_OF_DATA, sessions.first().endedBy)
        assertEquals(2 * minute, sessions.first().endTs)
    }

    @Test
    fun `one sample is not a session`() {
        assertTrue(SessionMachine.sessions(listOf(sample(0, 50))).isEmpty())
        assertTrue(SessionMachine.sessions(emptyList()).isEmpty())
    }

    @Test
    fun `unplugged samples alone are no session`() {
        val samples = (0..5).map { sample(it * minute, 90 - it, plugged = 0) }
        assertTrue(SessionMachine.sessions(samples).isEmpty())
    }

    @Test
    fun `input order does not matter`() {
        val samples = listOf(sample(2 * minute, 30), sample(0, 20), sample(minute, 25))
        val sessions = SessionMachine.sessions(samples)
        assertEquals(1, sessions.size)
        assertEquals(20, sessions.first().startLevel)
        assertEquals(30, sessions.first().endLevel)
    }

    @Test
    fun `98 percent is full coverage and 97 is not`() {
        val full = SessionMachine.sessions(listOf(sample(0, 40), sample(minute, 98))).first()
        val almost = SessionMachine.sessions(listOf(sample(0, 40), sample(minute, 97))).first()
        assertTrue(full.fullCoverage)
        assertFalse(almost.fullCoverage)
    }

    @Test
    fun `charge moved and peak power come from the samples`() {
        val samples = listOf(
            sample(0, 40, counterUah = 1_000_000, currentUa = -2_000_000, voltageMv = 4_000),
            sample(minute, 50, counterUah = 1_400_000, currentUa = -3_000_000, voltageMv = 4_200),
            sample(2 * minute, 60, counterUah = 1_800_000, currentUa = -1_000_000, voltageMv = 4_400),
        )
        val s = SessionMachine.sessions(samples).first()
        assertEquals(800_000L, s.addedUah)
        assertEquals(800.0, s.addedMah!!, 0.01)
        assertEquals(12.6, s.peakW!!, 0.001)
        assertEquals(20, s.gainedPct)
    }

    @Test
    fun `a session with no charge counter reports no charge moved`() {
        val s = SessionMachine.sessions(listOf(sample(0, 40), sample(minute, 50))).first()
        assertEquals(0L, s.addedUah)
        assertTrue(s.addedMah == null)
    }

    @Test
    fun `sessions are listed newest first`() {
        val samples = listOf(
            sample(0, 10),
            sample(minute, 20),
            sample(2 * minute, 21, plugged = 0),
            sample(3 * 60 * minute, 30),
            sample(3 * 60 * minute + minute, 31),
        )
        val sessions = SessionMachine.sessions(samples)
        assertEquals(2, sessions.size)
        assertTrue(sessions[0].startTs > sessions[1].startTs)
    }
}
