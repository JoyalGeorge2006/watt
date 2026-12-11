package com.joyalgeorge.watt.data

import android.content.Context
import com.joyalgeorge.watt.domain.Units

enum class ThemeChoice(val label: String) {
    SYSTEM("System"),
    DARK("Dark"),
    LIGHT("Light"),
    AMOLED("AMOLED"),
}

/** Small, explicit settings store. Everything here is a user choice, nothing is derived. */
class Prefs(context: Context) {

    private val prefs = context.getSharedPreferences("watt.prefs", Context.MODE_PRIVATE)

    var theme: ThemeChoice
        get() = runCatching { ThemeChoice.valueOf(prefs.getString("theme", ThemeChoice.SYSTEM.name)!!) }
            .getOrDefault(ThemeChoice.SYSTEM)
        set(value) = prefs.edit().putString("theme", value.name).apply()

    var units: Units
        get() = runCatching { Units.valueOf(prefs.getString("units", Units.MILLIAMP.name)!!) }
            .getOrDefault(Units.MILLIAMP)
        set(value) = prefs.edit().putString("units", value.name).apply()

    var alarmThreshold: Int
        get() = prefs.getInt("alarmThreshold", 80)
        set(value) = prefs.edit().putInt("alarmThreshold", value).apply()

    var alarmEnabled: Boolean
        get() = prefs.getBoolean("alarmEnabled", true)
        set(value) = prefs.edit().putBoolean("alarmEnabled", value).apply()

    /** Quiet hours in minutes from midnight. */
    var quietStart: Int
        get() = prefs.getInt("quietStart", 22 * 60)
        set(value) = prefs.edit().putInt("quietStart", value).apply()

    var quietEnd: Int
        get() = prefs.getInt("quietEnd", 7 * 60)
        set(value) = prefs.edit().putInt("quietEnd", value).apply()

    var quietEnabled: Boolean
        get() = prefs.getBoolean("quietEnabled", true)
        set(value) = prefs.edit().putBoolean("quietEnabled", value).apply()

    /** Manual design capacity in mAh; null means "use what the phone reports". */
    var designCapacityOverride: Double?
        get() = if (prefs.contains("designCapacity")) prefs.getFloat("designCapacity", 0f).toDouble() else null
        set(value) {
            val editor = prefs.edit()
            if (value == null || value <= 0) editor.remove("designCapacity") else editor.putFloat("designCapacity", value.toFloat())
            editor.apply()
        }

    var lastCalibrationTs: Long?
        get() = if (prefs.contains("lastCalibration")) prefs.getLong("lastCalibration", 0L) else null
        set(value) {
            val editor = prefs.edit()
            if (value == null) editor.remove("lastCalibration") else editor.putLong("lastCalibration", value)
            editor.apply()
        }

    var ratedCycles: Int
        get() = prefs.getInt("ratedCycles", 500)
        set(value) = prefs.edit().putInt("ratedCycles", value).apply()

    var lastAlarmSessionTs: Long
        get() = prefs.getLong("lastAlarmSession", 0L)
        set(value) = prefs.edit().putLong("lastAlarmSession", value).apply()

    var monitorPrompted: Boolean
        get() = prefs.getBoolean("monitorPrompted", false)
        set(value) = prefs.edit().putBoolean("monitorPrompted", value).apply()

    /**
     * Hide the persistent recording notice. It moves to a suppressed channel; the charge alarm has
     * its own channels and keeps firing.
     */
    var hideMonitorNotification: Boolean
        get() = prefs.getBoolean("hideMonitorNotification", false)
        set(value) = prefs.edit().putBoolean("hideMonitorNotification", value).apply()

    /** Set the one time Watt asks Android for a battery-optimisation exemption. It never asks twice. */
    var batteryExemptionAsked: Boolean
        get() = prefs.getBoolean("batteryExemptionAsked", false)
        set(value) = prefs.edit().putBoolean("batteryExemptionAsked", value).apply()

    fun clearAll() = prefs.edit().clear().apply()
}
