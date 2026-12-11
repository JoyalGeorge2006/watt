package com.joyalgeorge.watt.domain

/** The health state Android reports for the battery, mapped from its own constants. */
enum class PlatformHealthState {
    GOOD,
    OVERHEAT,
    DEAD,
    OVER_VOLTAGE,
    COLD,
    UNSPECIFIED_FAILURE,
    UNKNOWN,
}

/**
 * What the platform says about the pack. Every field is nullable because most phones publish none of
 * this; the app then says "not measured" instead of showing the number it computes itself.
 */
data class PlatformBatteryState(
    val health: PlatformHealthState? = null,
    /** Cycle count the platform reports, if it reports one. */
    val cycleCount: Int? = null,
    /** Where the cycle count came from, for the caption. */
    val cycleSource: String? = null,
    /** Full charge over design charge from the phone's fuel gauge, when it publishes both. */
    val gaugeSohPct: Double? = null,
    /** The pack the numbers came from. */
    val pack: PackSummary? = null,
)

object PlatformHealth {

    // BatteryManager's own constants: UNKNOWN 1, GOOD 2, OVERHEAT 3, DEAD 4, OVER_VOLTAGE 5,
    // UNSPECIFIED_FAILURE 6, COLD 7.
    fun fromHealthCode(code: Int): PlatformHealthState? = when (code) {
        1 -> PlatformHealthState.UNKNOWN
        2 -> PlatformHealthState.GOOD
        3 -> PlatformHealthState.OVERHEAT
        4 -> PlatformHealthState.DEAD
        5 -> PlatformHealthState.OVER_VOLTAGE
        6 -> PlatformHealthState.UNSPECIFIED_FAILURE
        7 -> PlatformHealthState.COLD
        else -> null
    }

    /** Plain words for the state, or null when the phone did not report one. */
    fun label(state: PlatformHealthState?): String? = when (state) {
        PlatformHealthState.GOOD -> "Good"
        PlatformHealthState.OVERHEAT -> "Overheating"
        PlatformHealthState.DEAD -> "Dead"
        PlatformHealthState.OVER_VOLTAGE -> "Over voltage"
        PlatformHealthState.COLD -> "Too cold"
        PlatformHealthState.UNSPECIFIED_FAILURE -> "Failed"
        PlatformHealthState.UNKNOWN -> "Unknown"
        null -> null
    }

    /** One line the Health page can print under the row. */
    fun describe(state: PlatformBatteryState): String {
        val parts = mutableListOf<String>()
        label(state.health)?.let { parts += "The phone reports the battery as $it." }
        state.cycleCount?.let { parts += "$it cycles reported by the phone." }
        state.gaugeSohPct?.let { parts += "Its gauge measures ${it.toInt()}% of design capacity." }
        return if (parts.isEmpty()) {
            "This phone does not publish a battery health, cycle count or full-charge capacity."
        } else {
            parts.joinToString(" ")
        }
    }
}
