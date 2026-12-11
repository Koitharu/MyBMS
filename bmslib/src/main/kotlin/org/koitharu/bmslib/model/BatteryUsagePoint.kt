package org.koitharu.bmslib.model

import androidx.compose.runtime.Immutable

@Immutable
data class BatteryUsagePoint(
    val timestamp: Long,
    val voltage: Double,
    val current: Double,
) : Comparable<BatteryUsagePoint> {

    override fun compareTo(other: BatteryUsagePoint): Int {
        return timestamp.compareTo(other.timestamp)
    }

    fun isValid() = !voltage.isNaN() && !current.isNaN()
}
