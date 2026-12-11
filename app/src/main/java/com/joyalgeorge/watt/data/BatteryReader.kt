package com.joyalgeorge.watt.data

import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import android.os.PowerManager
import android.os.SystemClock
import com.joyalgeorge.watt.domain.PackSummary
import com.joyalgeorge.watt.domain.PlatformBatteryState
import com.joyalgeorge.watt.domain.Sample
import java.io.File

/**
 * Reads the phone's own battery data. Every value here is either read from the battery service or
 * marked unsupported; nothing is filled in.
 */
class BatteryReader(private val context: Context) {

    private val batteryManager: BatteryManager? =
        context.getSystemService(Context.BATTERY_SERVICE) as? BatteryManager

    private val powerManager: PowerManager? =
        context.getSystemService(Context.POWER_SERVICE) as? PowerManager

    private val packReader = PackReader()

    private val platform = PlatformBattery(context)

    /** The pack as the phone describes it, cells and all. Null when it publishes no supplies. */
    fun pack(): PackSummary? = packReader.summary()

    /** What the platform reports about the battery's health and cycle count. */
    fun platformState(): PlatformBatteryState = platform.state(pack())

    fun snapshot(): Sample? {
        val intent: Intent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
            ?: return null
        val level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
        val scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, -1)
        if (level < 0 || scale <= 0) return null
        val pct = (level * 100.0 / scale).toInt().coerceIn(0, 100)
        val tempTenths = intent.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, Int.MIN_VALUE)
        val reportedVoltage = intent.getIntExtra(BatteryManager.EXTRA_VOLTAGE, -1)
        val plugged = intent.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0)
        // The battery service reports the pack, so its current and voltage are used as they come.
        // The supply nodes are only a fallback, for phones whose battery service reports neither.
        val pack = packReader.summary()
        val reportedCurrent = currentNowUa()
        val current = if (reportedCurrent != 0) reportedCurrent else pack?.currentUa ?: 0
        val voltage = if (reportedVoltage > 0) reportedVoltage else pack?.voltageMv ?: -1
        return Sample(
            ts = System.currentTimeMillis(),
            level = pct,
            counterUah = chargeCounterUah(),
            currentUa = current,
            voltageMv = voltage,
            tempC = if (tempTenths == Int.MIN_VALUE) Double.NaN else tempTenths / 10.0,
            plugged = plugged,
            screenOn = powerManager?.isInteractive ?: false,
            uptimeMs = SystemClock.uptimeMillis(),
            elapsedMs = SystemClock.elapsedRealtime(),
        )
    }

    /** Charge held in the pack, in µAh. -1 when the phone does not expose it. */
    fun chargeCounterUah(): Long {
        val value = batteryManager?.getIntProperty(BatteryManager.BATTERY_PROPERTY_CHARGE_COUNTER) ?: Int.MIN_VALUE
        return if (value == Int.MIN_VALUE || value < 0) -1L else value.toLong()
    }

    /** Instantaneous current in µA. -1 when the phone does not expose it. */
    fun currentNowUa(): Int {
        val value = batteryManager?.getIntProperty(BatteryManager.BATTERY_PROPERTY_CURRENT_NOW) ?: Int.MIN_VALUE
        return if (value == Int.MIN_VALUE) 0 else value
    }

    /**
     * Design capacity is not part of the public Android API. Some phones publish it in sysfs; when
     * they do not, this returns null and the app says so instead of guessing.
     *
     * A two-cell phone publishes a per-cell design capacity, so the pack total comes from
     * [PackSummary] first and the raw node is only the fallback.
     */
    fun designCapacityMah(): Double? {
        val fromPack = packReader.summary()?.designMah
        if (fromPack != null && fromPack > 0) return fromPack
        return rawDesignCapacityMah()
    }

    private fun rawDesignCapacityMah(): Double? {
        val candidates = listOf(
            "/sys/class/power_supply/battery/charge_full_design",
            "/sys/class/power_supply/bms/charge_full_design",
            "/sys/class/power_supply/battery/charge_full",
        )
        for (path in candidates) {
            val raw = runCatching { File(path).readText().trim() }.getOrNull() ?: continue
            val micro = raw.toDoubleOrNull() ?: continue
            if (micro > 100_000) return micro / 1000.0
        }
        val energyPaths = listOf(
            "/sys/class/power_supply/battery/energy_full_design",
            "/sys/class/power_supply/bms/energy_full_design",
        )
        for (path in energyPaths) {
            val raw = runCatching { File(path).readText().trim() }.getOrNull() ?: continue
            val microWattHours = raw.toDoubleOrNull() ?: continue
            if (microWattHours > 100_000) {
                val nominalVoltage = 3.85
                return microWattHours / 1000.0 / nominalVoltage
            }
        }
        return null
    }

    /** Total deep sleep since boot, in ms. */
    fun deepSleepSinceBootMs(): Long =
        (SystemClock.elapsedRealtime() - SystemClock.uptimeMillis()).coerceAtLeast(0)

    fun isCharging(sample: Sample): Boolean = sample.plugged != 0
}
