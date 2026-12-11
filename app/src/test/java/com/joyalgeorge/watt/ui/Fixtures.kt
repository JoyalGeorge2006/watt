package com.joyalgeorge.watt.ui

import com.joyalgeorge.watt.data.ThemeChoice
import com.joyalgeorge.watt.domain.AppUse
import com.joyalgeorge.watt.domain.Confidence
import com.joyalgeorge.watt.domain.DeepSleep
import com.joyalgeorge.watt.domain.TrendPoint
import com.joyalgeorge.watt.domain.Units

/** A filled-in state built only for rendering tests. It never ships. */
object Fixtures {

    private const val now = 1_766_000_000_000L

    // The three estimates are computed from the same rates the page prints, so the illustration
    // cannot show a figure the arithmetic does not produce.
    private const val LEVEL = 68
    private const val RATE_ON = 17.9
    private const val RATE_OFF = 1.0
    private const val RATE_OVERALL = 11.4
    private const val SPREAD = 0.08

    private val mixedEstimate = com.joyalgeorge.watt.domain.Estimates.timeLeftAt(LEVEL, RATE_OVERALL, SPREAD)!!
    private val onEstimate = com.joyalgeorge.watt.domain.Estimates.timeLeftAt(LEVEL, RATE_ON, SPREAD)!!
    private val offEstimate = com.joyalgeorge.watt.domain.Estimates.timeLeftAt(LEVEL, RATE_OFF, SPREAD)!!

    val filled = WattUi(
        level = 68,
        charging = false,
        pluggedLabel = "discharging",
        counterMah = 2844.0,
        temperatureC = 31.4,
        currentMa = -1_860.0,
        currentCalibrated = true,
        currentCalibrationPairs = 12,
        voltageV = 4.21,
        timeLeftMin = mixedEstimate.minutes,
        timeLeftErrorMin = mixedEstimate.errorMinutes,
        timeLeftScreenOnMin = onEstimate.minutes,
        timeLeftScreenOffMin = offEstimate.minutes,
        estimateRateOn = RATE_ON,
        estimateRateOff = RATE_OFF,
        estimateRateOverall = RATE_OVERALL,
        estimateFromSevenDays = true,
        drainScreenOn = 18.4,
        drainScreenOff = 1.1,
        drainOverall = 12.0,
        drainHoursObserved = 12.0,
        drainMahOn = 1_240.0,
        drainMahOff = 74.0,
        drainMahOverall = 520.0,
        screenOnMinutes = 214.0,
        screenOffMinutes = 370.0,
        screenOnPctUsed = 41.0,
        screenOffPctUsed = 12.0,
        screenOnMahUsed = 1_240.0,
        screenOffMahUsed = 380.0,
        dischargeSessions = listOf(
            DischargeRow(now - 7_200_000L, now - 3_600_000L, 78, 41, 1_540.0, 60, 34.0, 26.0),
            DischargeRow(now - 26_000_000L, now - 20_000_000L, 96, 62, 1_420.0, 100, 52.0, 48.0),
        ),
        sevenDay = SevenDay(
            onPctPerHour = 17.9,
            offPctPerHour = 1.0,
            overallPctPerHour = 11.4,
            overallMahPerHour = 498.0,
            hoursObserved = 71.5,
        ),
        learnedCharges = 14,
        capacityMah = 4182.0,
        capacityErrorPct = 2.1,
        capacityConfidence = Confidence.MEDIUM,
        designMah = 4355.0,
        designFromPhone = false,
        lostPct = 4.0,
        cyclesUsed = 214.0,
        ratedCycles = 500,
        trend = (0 until 14).map { i -> TrendPoint(now - (14 - i) * 86_400_000L, 4180.0 - i * 14.0) },
        // One dot per charge over the last week, with three rejected ones among them.
        capacityPoints = (0 until 14).map { i ->
            CapacityPoint(ts = now - (14 - i) * 86_400_000L, mah = 4180.0 - i * 14.0, rejected = false)
        } + listOf(
            CapacityPoint(ts = now - 11 * 86_400_000L + 3_600_000L, mah = null, rejected = true),
            CapacityPoint(ts = now - 6 * 86_400_000L + 7_200_000L, mah = null, rejected = true),
            CapacityPoint(ts = now - 2 * 86_400_000L + 5_400_000L, mah = null, rejected = true),
        ),
        efficiencyPct = 91.6,
        wantsFullChargeFromLow = true,
        topOffInProgress = false,
        yearsTo80 = 4.6,
        chargesPerMonth = 18.0,
        minutesToFull = 34.0,
        fullByTs = now + 34 * 60_000,
        chargeSessionsLearned = 14,
        hourlyDrain = listOf(
            0.4, 0.8, 0.2, 0.1, 0.1, 0.3, 1.2, 0.2, 0.1, 2.4, 3.1, 4.8,
            2.2, 3.6, 2.9, 1.6, 3.4, 1.9, 2.0, 1.2, 0.4, 0.3, 0.2, 0.2,
        ),
        deepSleep = DeepSleep(asleepMs = 8 * 3_600_000L + 52 * 60_000L, windowMs = 12 * 3_600_000L),
        deepSleepLabel = "in the last 24 h",
        apps = listOf(
            AppUse("Spool", "live.discoveryloop.spool", 4_464_000),
            AppUse("Chrome", "com.android.chrome", 2_916_000),
            AppUse("Instagram", "com.instagram.android", 2_412_000),
            AppUse("Maps", "com.google.android.apps.maps", 1_152_000),
        ),
        usageAccessGranted = true,
        sessions = listOf(
            SessionRow(
                id = 1,
                startTs = now - 3_600_000L,
                endTs = now - 480_000L,
                startLevel = 12,
                endLevel = 78,
                addedMah = 2760.0,
                durationMin = 52,
                cycles = 0.42,
                peakW = 18.4,
                curve = (0..12).map { i ->
                    CurvePoint(
                        minutes = i * 4.3,
                        level = (12 + (66 * (1 - Math.exp(-i / 3.4)))).toInt().coerceAtMost(78),
                        watts = if (i < 7) 18.4 else 12.0,
                    )
                },
                taperStartPct = 55,
                addedMahOn = 1_640.0,
                addedMahOff = 1_120.0,
                minutesOn = 31.0,
                minutesOff = 21.0,
                ratePctPerHourOn = 74.0,
                ratePctPerHourOff = 44.0,
                chargeSpeedPctPerHour = 76.2,
                chargeSpeedMaPerHour = 3_184.0,
                capacityMah = 4_182.0,
            ),
            SessionRow(2, now - 90_000_000L, now - 88_000_000L, 34, 78, 1840.0, 34, 0.28, 17.9, emptyList(), 52),
            SessionRow(3, now - 180_000_000L, now - 176_000_000L, 12, 83, 3220.0, 58, 0.71, 18.6, emptyList(), 58),
            SessionRow(4, now - 260_000_000L, now - 253_000_000L, 22, 97, 3100.0, 116, 0.74, 18.1, emptyList(), 68),
        ),
        sessionsTotal = 24,
        // Derived from the sessions above by the full-charge rule; a test keeps the two in step.
        fullCharges = 1,
        energyAddedAh = 61.2,
        energyAddedPct = 1_490,
        avgPeakW = 18.2,
        alarmThreshold = 80,
        quietStart = 22 * 60,
        quietEnd = 7 * 60,
        theme = ThemeChoice.DARK,
        units = Units.MILLIAMP,
        lastCalibrationTs = now - 5 * 86_400_000L,
        sampleCount = 1_284,
    )

}
