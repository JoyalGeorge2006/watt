package com.joyalgeorge.watt.data

import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import android.os.Build
import com.joyalgeorge.watt.domain.PackSummary
import com.joyalgeorge.watt.domain.PlatformBatteryState
import com.joyalgeorge.watt.domain.PlatformHealth

/**
 * What the platform itself says about the pack: its health state, its cycle count and, where the
 * phone publishes both a full charge and a design charge, the gauge's own state of health.
 *
 * Each of these is optional. A phone that publishes none of them leaves every field null and the app
 * says "not measured" rather than showing a number it worked out for itself.
 */
class PlatformBattery(private val context: Context) {

    fun state(pack: PackSummary?): PlatformBatteryState {
        val intent = runCatching {
            context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        }.getOrNull()
        val health = intent
            ?.getIntExtra(BatteryManager.EXTRA_HEALTH, 0)
            ?.let { PlatformHealth.fromHealthCode(it) }
        val (cycles, cycleSource) = cycleCount(intent, pack)
        return PlatformBatteryState(
            health = health,
            cycleCount = cycles,
            cycleSource = cycleSource,
            gaugeSohPct = pack?.gaugeSohPct,
            pack = pack,
        )
    }

    private fun cycleCount(intent: Intent?, pack: PackSummary?): Pair<Int?, String?> {
        val fromBroadcast = broadcastCycleCount(intent)
        if (fromBroadcast != null) return fromBroadcast to "the battery broadcast"
        val fromGauge = pack?.cycleCount
        if (fromGauge != null && fromGauge > 0) return fromGauge to "the fuel gauge"
        return null to null
    }

    /**
     * The platform publishes the cycle count on the battery broadcast where it has one. It is
     * documented as an int; a build that sends it as a long is read too rather than dropped.
     */
    private fun broadcastCycleCount(intent: Intent?): Int? {
        if (intent == null) return null
        if (Build.VERSION.SDK_INT < 34) return null
        val asInt = intent.getIntExtra(BatteryManager.EXTRA_CYCLE_COUNT, -1)
        if (asInt > 0) return asInt
        val asLong = intent.getLongExtra(BatteryManager.EXTRA_CYCLE_COUNT, -1L)
        return if (asLong > 0L) asLong.toInt() else null
    }
}
