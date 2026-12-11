package org.koitharu.mybms.storage.memory

import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.toImmutableList
import org.koitharu.bmslib.model.BatteryUsagePoint
import org.koitharu.bmslib.model.BmsTelemetry
import java.util.TreeMap
import kotlin.math.roundToInt

class BatteryUsageCollector(
    private val maxCapacity: Int,
) {

    private val lock = Any()
    private val map = TreeMap<Long, BatteryUsagePoint>()

    val size: Int
        get() = synchronized(lock) {
            map.size
        }

    fun add(telemetry: BmsTelemetry) = add(
        BatteryUsagePoint(
            timestamp = System.currentTimeMillis(),
            voltage = telemetry.voltageVolts,
            current = telemetry.currentAmps,
        )
    )

    fun add(point: BatteryUsagePoint) {
        if (!point.isValid()) {
            return
        }
        synchronized(lock) {
            map[point.timestamp] = point
            if (map.size > maxCapacity) {
                compact()
            }
        }
    }

    fun clear() = synchronized(lock) {
        map.clear()
    }

    fun snapshot(): ImmutableList<BatteryUsagePoint> = synchronized(lock) {
        map.values.toImmutableList()
    }

    private fun average(a: BatteryUsagePoint, b: BatteryUsagePoint) = BatteryUsagePoint(
        timestamp = (a.timestamp + b.timestamp) / 2,
        voltage = (a.voltage + b.voltage) / 2.0,
        current = (a.current + b.current) / 2.0,
    )

    private fun compact(
        retainFactor: Double = 0.5
    ) {
        val targetSize = (map.size * retainFactor).roundToInt().coerceAtLeast(1)
        if (targetSize >= map.size) return

        val entries = map.entries.toList()
        val totalSize = entries.size

        for (i in 0 until targetSize) {
            // Вычисляем границы среза для равномерного объединения элементов
            val startIdx = (i * totalSize.toLong() / targetSize).toInt()
            val endIdx = (((i + 1) * totalSize.toLong()) / targetSize).toInt()

            var sumTimestamp = 0.0
            var sumVoltage = 0.0
            var sumCurrent = 0.0
            val count = endIdx - startIdx

            for (j in startIdx until endIdx) {
                val entry = entries[j]
                sumTimestamp += entry.key
                sumVoltage += entry.value.voltage
                sumCurrent += entry.value.current
            }

            val avgTimestamp = (sumTimestamp / count).toLong()
            val avgVal = BatteryUsagePoint(
                timestamp = avgTimestamp,
                current = sumCurrent / count.toDouble(),
                voltage = sumVoltage / count.toDouble(),
            )
            map[avgTimestamp] = avgVal
        }
    }
}