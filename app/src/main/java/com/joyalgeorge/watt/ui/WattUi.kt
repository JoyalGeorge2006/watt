package com.joyalgeorge.watt.ui

import com.joyalgeorge.watt.data.ThemeChoice
import com.joyalgeorge.watt.domain.AppUse
import com.joyalgeorge.watt.domain.Attribution
import com.joyalgeorge.watt.domain.Confidence
import com.joyalgeorge.watt.domain.DeepSleep
import com.joyalgeorge.watt.domain.EstimateConfidence
import com.joyalgeorge.watt.domain.PackSummary
import com.joyalgeorge.watt.domain.PlatformHealthState
import com.joyalgeorge.watt.domain.SessionEnd
import com.joyalgeorge.watt.domain.TrendPoint
import com.joyalgeorge.watt.domain.Units

/** One point on a session's charge curve. */
data class CurvePoint(val minutes: Double, val level: Int, val watts: Double?)

/** One charge session, as the Session page needs it. */
data class SessionRow(
    val id: Long,
    val startTs: Long,
    val endTs: Long,
    val startLevel: Int,
    val endLevel: Int,
    val addedMah: Double?,
    val durationMin: Long,
    val cycles: Double?,
    val peakW: Double?,
    val curve: List<CurvePoint>,
    val taperStartPct: Int?,
    val endedBy: SessionEnd = SessionEnd.END_OF_DATA,
    val limitHold: Boolean = false,
    val pauseCount: Int = 0,
    val fullCoverage: Boolean = false,
)

/**
 * Everything the six pages render, already measured. A null field means the phone did not expose
 * it or there is not enough history yet, and the page says "not measured" instead of a number.
 */
data class WattUi(
    val level: Int? = null,
    val charging: Boolean = false,
    val pluggedLabel: String? = null,
    val counterMah: Double? = null,
    val temperatureC: Double? = null,

    val timeLeftMin: Double? = null,
    val timeLeftErrorMin: Double? = null,
    /** How many readings, and how far apart, stand behind time left. */
    val timeLeftConfidence: EstimateConfidence? = null,
    val drainScreenOn: Double? = null,
    val drainScreenOff: Double? = null,
    val drainOverall: Double? = null,
    val drainHoursObserved: Double = 0.0,
    val drainOnConfidence: EstimateConfidence? = null,
    val drainOffConfidence: EstimateConfidence? = null,
    val learnedCharges: Int = 0,

    val capacityMah: Double? = null,
    val capacityErrorPct: Double? = null,
    val capacityConfidence: Confidence? = null,
    /** What the capacity figure was measured from: "6 charges moved at least 15%". */
    val capacityBasis: String? = null,
    val designMah: Double? = null,
    val designFromPhone: Boolean = false,
    val lostPct: Double? = null,
    val cyclesUsed: Double? = null,
    val ratedCycles: Int = 500,
    val trend: List<TrendPoint> = emptyList(),
    val yearsTo80: Double? = null,
    /** The cycles of history behind the years-to-80 projection, and the spread it inherits. */
    val yearsConfidence: EstimateConfidence? = null,
    val chargesPerMonth: Double? = null,
    val platformSoh: Double? = null,

    val minutesToFull: Double? = null,
    val fullByTs: Long? = null,
    val chargeSessionsLearned: Int = 0,
    /** Where the learned time-to-full came from: this charger, other chargers, or one rate. */
    val minutesToFullSource: String? = null,
    /** The charges behind time to full, and whether they were all on this charger. */
    val minutesToFullConfidence: EstimateConfidence? = null,

    val hourlyDrain: List<Double?> = emptyList(),
    val deepSleep: DeepSleep? = null,
    val deepSleepLabel: String? = null,

    val apps: List<AppUse> = emptyList(),
    val usageAccessGranted: Boolean = false,
    /** The measured drop split by the app that was in front, with the rest left unattributed. */
    val attribution: Attribution? = null,

    /** The pack as the phone describes it: cells, series, capacity. Null when it publishes none. */
    val pack: PackSummary? = null,
    val platformHealth: PlatformHealthState? = null,
    val platformCycleCount: Int? = null,
    val platformCycleSource: String? = null,

    val sessions: List<SessionRow> = emptyList(),
    val sessionsTotal: Int = 0,
    val fullCharges: Int? = null,
    val energyAddedAh: Double? = null,
    val avgPeakW: Double? = null,

    val alarmThreshold: Int = 80,
    val alarmEnabled: Boolean = true,
    val quietStart: Int = 22 * 60,
    val quietEnd: Int = 7 * 60,
    val quietEnabled: Boolean = true,
    val theme: ThemeChoice = ThemeChoice.SYSTEM,
    val units: Units = Units.MILLIAMP,
    val designOverrideMah: Double? = null,
    val lastCalibrationTs: Long? = null,

    val sampleCount: Int = 0,
    val firstSampleTs: Long? = null,
)
