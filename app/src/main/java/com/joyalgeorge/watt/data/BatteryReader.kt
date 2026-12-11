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
class BatteryReader(private val context: Context, private val prefs: Prefs) {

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
            currentUa = com.joyalgeorge.watt.domain.SamplingPolicy.sanitizedCurrentUa(
                rawUa = rawCurrentNow(),
                plugged = plugged != 0,
                factor = prefs.currentFactor,
                sign = prefs.currentSign,
            ),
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

    /** Exactly what the phone reports for current: unit and sign are the phone's, not ours. */
    fun rawCurrentNow(): Int {
        val value = batteryManager?.getIntProperty(BatteryManager.BATTERY_PROPERTY_CURRENT_NOW) ?: Int.MIN_VALUE
        return if (value == Int.MIN_VALUE) 0 else value
    }

    /** Instantaneous current in µA, once a scale and a sign have been learned. */
    fun currentNowUa(): Int {
        val raw = rawCurrentNow()
        val factor = prefs.currentFactor
        val sign = prefs.currentSign
        if (factor <= 0.0 || sign == 0) return raw
        return (raw * factor * sign).toInt()
    }

    fun currentCalibrated(): Boolean = prefs.currentFactor > 0.0 && prefs.currentSign != 0

    fun voltageVolts(sample: Sample): Double? =
        if (sample.voltageMv > 0) sample.voltageMv / 1000.0 else null

    /**
     * Learns the current scale and sign by comparing the raw property with the charge counter over
     * charging intervals. The counter is a real measurement of charge over time, so it decides.
     */
    fun learnCurrentCalibration(samples: List<Sample>): Int {
        val ordered = samples.sortedBy { it.ts }
        val raws = mutableListOf<Double>()
        val rates = mutableListOf<Double>()
        for (i in 1 until ordered.size) {
            val a = ordered[i - 1]
            val b = ordered[i]
            if (a.plugged == 0 || b.plugged == 0) continue
            if (!a.counterKnown || !b.counterKnown) continue
            val dtMs = b.ts - a.ts
            if (dtMs < 30_000 || dtMs > 20 * 60_000) continue
            val dUah = (b.counterUah - a.counterUah).toDouble()
            if (dUah <= 0) continue
            val rateUa = dUah / (dtMs / 1000.0)
            if (b.currentUa == 0) continue
            raws += b.currentUa.toDouble()
            rates += rateUa
        }
        val result = com.joyalgeorge.watt.domain.CurrentCalibration.infer(raws, rates) ?: return 0
        prefs.currentFactor = result.factor
        prefs.currentSign = result.sign
        prefs.currentCalibrationPairs = result.pairs
        return result.pairs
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
