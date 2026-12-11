package org.koitharu.bmslib.math

import org.koitharu.bmslib.model.BatteryUsagePoint
import org.koitharu.bmslib.model.BmsTelemetry
import kotlin.math.absoluteValue
import kotlin.math.exp
import kotlin.time.Duration
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes

class TimeEstimationHelper {

    fun estimatedChargingTime(telemetry: BmsTelemetry, correctionFactor: Double = 1.04): Duration? {
        if (!telemetry.isCharging) {
            return null
        }
        if (telemetry.nominalAh.isNaN() || telemetry.remainingAh.isNaN()) {
            return null
        }
        val capacityToCharge = telemetry.nominalAh - telemetry.remainingAh
        return ((capacityToCharge / telemetry.currentAmps) * correctionFactor).hours
    }

    fun estimatedDischargingTime(
        telemetry: BmsTelemetry,
        reserveSocPercent: Double = 0.0,
    ): Duration? {
        if (telemetry.currentAmps.isNaN() || telemetry.currentAmps >= 0.01 || telemetry.nominalAh.isNaN() || telemetry.remainingAh.isNaN()) {
            return null
        }
        val reserveAh = telemetry.nominalAh * (reserveSocPercent / 100.0)
        val usableRemainingAh = (telemetry.remainingAh - reserveAh).coerceAtLeast(0.0)
        if (usableRemainingAh == 0.0) return Duration.ZERO

        val tempFactor = when {
            telemetry.temp1Celsius.isNaN() -> 0.95
            telemetry.temp1Celsius >= 15.0 -> 1.0
            telemetry.temp1Celsius >= 5.0 -> 0.95
            telemetry.temp1Celsius >= -5.0 -> 0.85
            telemetry.temp1Celsius >= -15.0 -> 0.75
            else -> 0.65
        }

        val cRate = telemetry.currentAmps.absoluteValue / telemetry.nominalAh
        val cRateFactor = when {
            cRate <= 0.2 -> 1.0
            cRate <= 0.5 -> 0.97
            else -> 0.94
        }

        val effectiveCapacityAh = usableRemainingAh * tempFactor * cRateFactor

        return (effectiveCapacityAh / telemetry.currentAmps.absoluteValue).hours
    }

    fun estimatedDischargingTime(
        telemetry: BmsTelemetry,
        usageHistory: List<BatteryUsagePoint>,
        reserveSocPercent: Double = 0.0,
        lookbackWindow: Duration = 60.minutes
    ): Duration? {
        val currentDischarge = -telemetry.currentAmps
        if (currentDischarge <= 0.05) return null

        val cutoffTime = System.currentTimeMillis() - lookbackWindow.inWholeMilliseconds
        val recentDischargePoints = usageHistory
            .filter { it.timestamp >= cutoffTime && -it.current > 0.05 }
            .sortedBy { it.timestamp }

        val effectiveDischargeCurrent = calculateWeightedDischargeCurrent(
            points = recentDischargePoints,
            currentAmps = currentDischarge,
            halfLifeMinutes = 20.0
        )

        val reserveAh = telemetry.nominalAh * 0.05
        val usableRemainingAh = (telemetry.remainingAh - reserveAh).coerceAtLeast(0.0)
        if (usableRemainingAh == 0.0) return Duration.ZERO

        val tempFactor = when {
            telemetry.temp1Celsius.isNaN() -> 0.95
            telemetry.temp1Celsius >= 15.0 -> 1.0
            telemetry.temp1Celsius >= 5.0 -> 0.95
            telemetry.temp1Celsius >= -5.0 -> 0.85
            telemetry.temp1Celsius >= -15.0 -> 0.75
            else -> 0.65
        }

        val cRate = effectiveDischargeCurrent / telemetry.nominalAh
        val cRateFactor = when {
            cRate <= 0.2 -> 1.0
            cRate <= 0.5 -> 0.97
            else -> 0.94
        }

        val coulombHoursLeft =
            (usableRemainingAh * tempFactor * cRateFactor) / effectiveDischargeCurrent

        val voltageCutoff = telemetry.cellCount * 2.95
        val kneeVoltage = telemetry.cellCount * 3.15

        val finalHoursLeft =
            if (telemetry.voltageVolts <= kneeVoltage && recentDischargePoints.size >= 3) {
                val voltageHoursLeft = estimateTimeByVoltageDrop(
                    points = recentDischargePoints,
                    currentVoltage = telemetry.voltageVolts,
                    cutoffVoltage = voltageCutoff
                )
                if (voltageHoursLeft != null) minOf(
                    coulombHoursLeft,
                    voltageHoursLeft
                ) else coulombHoursLeft
            } else {
                coulombHoursLeft
            }

        return (finalHoursLeft * 60).toLong().coerceAtLeast(0L).minutes
    }

    private fun calculateWeightedDischargeCurrent(
        points: List<BatteryUsagePoint>,
        currentAmps: Double,
        halfLifeMinutes: Double
    ): Double {
        if (points.size < 2) return currentAmps

        val now = points.last().timestamp
        var weightedSum = 0.0
        var weightTotal = 0.0

        for (i in 0 until points.size - 1) {
            val p1 = points[i]
            val p2 = points[i + 1]
            val dtMinutes = (p2.timestamp - p1.timestamp) / 60_000.0
            if (dtMinutes <= 0 || dtMinutes > 15.0) continue

            val ageMinutes = (now - p2.timestamp) / 60_000.0
            val decayWeight = exp(-0.693 * ageMinutes / halfLifeMinutes)
            val intervalWeight = dtMinutes * decayWeight

            val avgSegmentCurrent = (-p1.current + -p2.current) / 2.0
            weightedSum += avgSegmentCurrent * intervalWeight
            weightTotal += intervalWeight
        }

        weightedSum += currentAmps * 2.0
        weightTotal += 2.0

        return weightedSum / weightTotal
    }

    private fun estimateTimeByVoltageDrop(
        points: List<BatteryUsagePoint>,
        currentVoltage: Double,
        cutoffVoltage: Double
    ): Double? {
        if (currentVoltage <= cutoffVoltage) return 0.0

        val recent = points.takeLast(10)
        val first = recent.first()
        val last = recent.last()

        val dtHours = (last.timestamp - first.timestamp) / 3_600_000.0
        if (dtHours < 0.03) return null

        val voltageDrop = first.voltage - last.voltage
        if (voltageDrop <= 0.01) return null

        val dropRateVoltsPerHour = voltageDrop / dtHours
        return (currentVoltage - cutoffVoltage) / dropRateVoltsPerHour
    }
}