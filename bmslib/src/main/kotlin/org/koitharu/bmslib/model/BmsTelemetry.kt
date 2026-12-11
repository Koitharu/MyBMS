package org.koitharu.bmslib.model

import androidx.compose.runtime.Stable
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.ImmutableSet
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.persistentSetOf
import javax.annotation.concurrent.Immutable
import kotlin.Double.Companion.NaN

@ConsistentCopyVisibility
@Immutable
data class BmsTelemetry internal constructor(
    val socPercent: Int = -1,
    val sohPercent: Int = -1,
    val voltageVolts: Double = NaN,
    val currentAmps: Double = NaN,
    val powerWatts: Double = NaN,
    val remainingAh: Double = NaN,
    val nominalAh: Double = NaN,
    val totalCycleAh: Double = NaN,
    val cycleCount: Int = -1,

    val cellVoltagesVolts: ImmutableList<Double> = persistentListOf(),
    val cellResistancesOhms: ImmutableList<Double> = persistentListOf(),
    val avgCellVoltageVolts: Double = NaN,
    val deltaCellVoltageVolts: Double = NaN,
    val maxCellIndex: Int = -1, // 1..32
    val minCellIndex: Int = -1, // 1..32
    val balanceCurrentAmps: Double = NaN,
    val balanceState: BalanceState? = null,

    val mosTempCelsius: Double = NaN,
    val temp1Celsius: Double = NaN,
    val temp2Celsius: Double = NaN,

    val isChargeMosOn: Boolean = false,
    val isDischargeMosOn: Boolean = false,
    val uptimeSeconds: Long = 0L,
    val alarms: ImmutableSet<BmsAlarm> = persistentSetOf(),
) {

    @Stable
    val timestamp = System.currentTimeMillis()

    @Stable
    val isCharging: Boolean
        get() = !currentAmps.isNaN() && currentAmps > 0.0

    @Stable
    val cellCount: Int
        get() = cellVoltagesVolts.size
}