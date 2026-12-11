package com.joyalgeorge.watt.domain

import kotlin.math.abs
import kotlin.math.sign

/**
 * Android's BATTERY_PROPERTY_CURRENT_NOW is not consistent across phones: some report microamps,
 * some milliamps, and some report a negative value while charging. Nothing here guesses. The scale
 * and the sign are learned by comparing the raw property with the charge counter, which is a real
 * measurement of charge over time, and the result is only accepted when the comparison is clean.
 */
object CurrentCalibration {

    /** How many samples a factor needs before it is used. */
    const val MIN_PAIRS = 4

    data class Result(val factor: Double, val sign: Int, val pairs: Int) {
        val microAmpsPerUnit: Double get() = factor
    }

    /**
     * @param rawValues what the phone reported, in its own unit and sign
     * @param counterRates the same instants measured from the charge counter, in µA
     */
    fun infer(rawValues: List<Double>, counterRates: List<Double>): Result? {
        if (rawValues.size != counterRates.size || rawValues.size < MIN_PAIRS) return null
        val pairs = rawValues.zip(counterRates).filter { (raw, rate) ->
            abs(raw) > 1e-6 && abs(rate) > 1e-6
        }
        if (pairs.size < MIN_PAIRS) return null
        val ratios = pairs.map { (raw, rate) -> abs(rate) / abs(raw) }
        val ratio = Estimates.median(ratios) ?: return null
        val factor = when {
            ratio in 0.5..2.0 -> 1.0
            ratio in 200.0..20_000.0 -> 1000.0
            else -> return null
        }
        val agreeing = pairs.count { (raw, rate) -> sign(raw) == sign(rate) }
        val disagreeing = pairs.size - agreeing
        val sign = when {
            disagreeing > agreeing * 2 -> -1
            agreeing > disagreeing * 2 -> 1
            else -> return null
        }
        return Result(factor = factor, sign = sign, pairs = pairs.size)
    }

    /** Applies a learned calibration to one raw reading, in µA. */
    fun apply(raw: Double, factor: Double, sign: Int): Double = raw * factor * sign

    /**
     * A reading is only believable inside this range. Above [MAX_AMPS] the value is a spike from the
     * charger or a bad property read, and zero while plugged in is the stuck-zero fault.
     */
    const val MAX_AMPS = 25.0

    fun isPlausible(microAmps: Double, plugged: Boolean): Boolean {
        if (microAmps.isNaN() || microAmps.isInfinite()) return false
        if (abs(microAmps) > MAX_AMPS * 1_000_000) return false
        if (plugged && abs(microAmps) < 1.0) return false
        return true
    }
}
