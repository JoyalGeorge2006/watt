package com.joyalgeorge.watt.data

import android.content.Context
import com.joyalgeorge.watt.domain.OverlayInterval
import com.joyalgeorge.watt.domain.OverlaySize
import com.joyalgeorge.watt.domain.Units

enum class ThemeChoice(val label: String) {
    SYSTEM("System"),
    DARK("Dark"),
    LIGHT("Light"),
    AMOLED("AMOLED"),
}

/** Where the colours come from: the wallpaper (Material You) or Watt's own amber palette. */
enum class Appearance { DYNAMIC, AMBER }

/** Small, explicit settings store. Everything here is a user choice, nothing is derived. */
class Prefs(context: Context) {

    private val prefs = context.getSharedPreferences("watt.prefs", Context.MODE_PRIVATE)

    var appearance: Appearance
        get() = runCatching { Appearance.valueOf(prefs.getString("appearance", Appearance.DYNAMIC.name)!!) }
            .getOrDefault(Appearance.DYNAMIC)
        set(value) = prefs.edit().putString("appearance", value.name).apply()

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

    /** The level an alarm was held at during quiet hours, or null when nothing is owed. */
    var heldAlarmLevel: Int?
        get() = if (prefs.contains("heldAlarmLevel")) prefs.getInt("heldAlarmLevel", -1).takeIf { it >= 0 } else null
        set(value) {
            val editor = prefs.edit()
            if (value == null) editor.remove("heldAlarmLevel") else editor.putInt("heldAlarmLevel", value)
            editor.apply()
        }

    /** When the held alarm was armed, so the delivered one can carry its real time. */
    var heldAlarmTs: Long?
        get() = if (prefs.contains("heldAlarmTs")) prefs.getLong("heldAlarmTs", 0L) else null
        set(value) {
            val editor = prefs.edit()
            if (value == null) editor.remove("heldAlarmTs") else editor.putLong("heldAlarmTs", value)
            editor.apply()
        }

    /** Whether Watt has asked for the notification permission, so it asks once and then explains. */
    var notificationsAsked: Boolean
        get() = prefs.getBoolean("notificationsAsked", false)
        set(value) = prefs.edit().putBoolean("notificationsAsked", value).apply()

    /** Whether the one-time "Watt is measuring" notice has been posted. It is never posted twice. */
    var freshNoticePosted: Boolean
        get() = prefs.getBoolean("freshNoticePosted", false)
        set(value) = prefs.edit().putBoolean("freshNoticePosted", value).apply()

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

    /** Learned scale from the raw current property to microamps: 1.0 or 1000.0. */
    var currentFactor: Double
        get() = prefs.getFloat("currentFactor", 0f).toDouble()
        set(value) = prefs.edit().putFloat("currentFactor", value.toFloat()).apply()

    /** Learned sign: +1 when the phone reports charging as positive. */
    var currentSign: Int
        get() = prefs.getInt("currentSign", 0)
        set(value) = prefs.edit().putInt("currentSign", value).apply()

    var currentCalibrationPairs: Int
        get() = prefs.getInt("currentPairs", 0)
        set(value) = prefs.edit().putInt("currentPairs", value).apply()

    var monitorPrompted: Boolean
        get() = prefs.getBoolean("monitorPrompted", false)
        set(value) = prefs.edit().putBoolean("monitorPrompted", value).apply()

    /** Overlays are off until the user turns one on in the menu. */
    var overlayCurrent: Boolean
        get() = prefs.getBoolean("overlayCurrent", false)
        set(value) = prefs.edit().putBoolean("overlayCurrent", value).apply()

    var overlayCores: Boolean
        get() = prefs.getBoolean("overlayCores", false)
        set(value) = prefs.edit().putBoolean("overlayCores", value).apply()

    var overlayProcess: Boolean
        get() = prefs.getBoolean("overlayProcess", false)
        set(value) = prefs.edit().putBoolean("overlayProcess", value).apply()

    var overlaySize: OverlaySize
        get() = runCatching { OverlaySize.valueOf(prefs.getString("overlaySize", OverlaySize.REGULAR.name)!!) }
            .getOrDefault(OverlaySize.REGULAR)
        set(value) = prefs.edit().putString("overlaySize", value.name).apply()

    var overlayInterval: OverlayInterval
        get() = runCatching {
            OverlayInterval.valueOf(prefs.getString("overlayInterval", OverlayInterval.NORMAL.name)!!)
        }.getOrDefault(OverlayInterval.NORMAL)
        set(value) = prefs.edit().putString("overlayInterval", value.name).apply()

    var overlayShowLabels: Boolean
        get() = prefs.getBoolean("overlayShowLabels", true)
        set(value) = prefs.edit().putBoolean("overlayShowLabels", value).apply()

    /** True once the tutorial has been through once; the menu can replay it any time. */
    var tutorialSeen: Boolean
        get() = prefs.getBoolean("tutorialSeen", false)
        set(value) = prefs.edit().putBoolean("tutorialSeen", value).apply()

    /** Tip cards the user has put away. "Unhide tip cards" empties this. */
    var dismissedTips: Set<String>
        get() = prefs.getStringSet("dismissedTips", emptySet())?.toSet() ?: emptySet()
        set(value) = prefs.edit().putStringSet("dismissedTips", value.toSet()).apply()

    /** Hide the persistent recording notice: it moves to a suppressed channel, the alarm keeps firing. */
    var hideMonitorNotification: Boolean
        get() = prefs.getBoolean("hideMonitorNotification", false)
        set(value) = prefs.edit().putBoolean("hideMonitorNotification", value).apply()

    /** Set the one time Watt asks Android for a battery-optimisation exemption. It never asks twice. */
    var batteryExemptionAsked: Boolean
        get() = prefs.getBoolean("batteryExemptionAsked", false)
        set(value) = prefs.edit().putBoolean("batteryExemptionAsked", value).apply()

    fun clearAll() = prefs.edit().clear().apply()
}
