package org.koitharu.mybms.ui.dashboard

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.Stable
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import org.koitharu.bmslib.model.BmsDescriptor
import org.koitharu.bmslib.model.BmsTelemetry
import org.koitharu.bmslib.model.ConnectionState
import org.koitharu.bmslib.model.BatteryUsagePoint
import org.koitharu.mybms.ui.dashboard.model.ChartPoint
import kotlin.time.Duration

@Immutable
data class DashboardState(
    val bms: BmsDescriptor,
    val connectionState: ConnectionState,
    val telemetry: BmsTelemetry?,
    val voltageChart: ImmutableList<ChartPoint>,
    val currentChart: ImmutableList<ChartPoint>,
    val estimatedTimeLeft: Duration?,
) {

    constructor(bms: BmsDescriptor) : this(
        bms = bms,
        connectionState = ConnectionState.CONNECTING,
        telemetry = null,
        voltageChart = persistentListOf(),
        currentChart = persistentListOf(),
        estimatedTimeLeft = null,
    )

    @Stable
    val isLoading: Boolean
        get() = connectionState == ConnectionState.CONNECTING
}