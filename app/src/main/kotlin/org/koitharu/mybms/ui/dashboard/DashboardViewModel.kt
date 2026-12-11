package org.koitharu.mybms.ui.dashboard

import androidx.lifecycle.viewModelScope
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.koitharu.bmslib.client.BmsClient
import org.koitharu.bmslib.math.TimeEstimationHelper
import org.koitharu.bmslib.model.BmsDescriptor
import org.koitharu.bmslib.model.ConnectionState
import org.koitharu.mybms.connection.BmsConnectionManager
import org.koitharu.mybms.storage.memory.BatteryUsageStorage
import org.koitharu.mybms.ui.common.MviViewModel
import org.koitharu.mybms.ui.dashboard.model.ChartPoint

@HiltViewModel(assistedFactory = DashboardViewModel.Factory::class)
class DashboardViewModel @AssistedInject constructor(
    @Assisted private val bms: BmsDescriptor,
    usageStorage: BatteryUsageStorage,
    private val connectionManager: BmsConnectionManager,
) : MviViewModel<DashboardState, DashboardIntent, Nothing>(DashboardState(bms)) {

    private val client: BmsClient
        get() = connectionManager.getOrCreate(bms)

    private var watcherJob: Job? = connectToBms()
    private val usageCollector = usageStorage[bms.address]
    private val timeEstimationHelper = TimeEstimationHelper()

    override fun handleIntent(intent: DashboardIntent) {
        when (intent) {
            DashboardIntent.Connect -> {
                watcherJob?.cancel()
                watcherJob = connectToBms()
            }

            DashboardIntent.Disconnect -> {
                watcherJob?.cancel()
                watcherJob = null
                client.disconnect()
            }
        }
    }

    private fun connectToBms(): Job = viewModelScope.launch(Dispatchers.Default) {
        launch {
            try {
                client.connectionState
                    .collect { connectionState ->
                        state.update {
                            it.copy(
                                connectionState = connectionState
                            )
                        }
                    }
            } finally {
                state.update { it.copy(connectionState = ConnectionState.DISCONNECTED_BY_USER) }
            }
        }
        launch {
            try {
                client.telemetry.collect { telemetry ->
                    state.update {
                        val usageHistory = usageCollector.snapshot()
                        it.copy(
                            telemetry = telemetry,
                            voltageChart = usageHistory.map { point ->
                                ChartPoint(
                                    timestamp = point.timestamp,
                                    value = point.voltage,
                                )
                            }.toImmutableList(),
                            currentChart = usageHistory.map { point ->
                                ChartPoint(
                                    timestamp = point.timestamp,
                                    value = point.current,
                                )
                            }.toImmutableList(),
                            estimatedTimeLeft = if (telemetry.isCharging) {
                                timeEstimationHelper.estimatedChargingTime(telemetry)
                            } else {
                                timeEstimationHelper.estimatedDischargingTime(
                                    telemetry = telemetry,
                                    usageHistory = usageHistory,
                                )
                            },
                        )
                    }
                }
            } finally {
                state.update { it.copy(telemetry = null) }
            }
        }
        client.connect()
    }

    @AssistedFactory
    interface Factory {

        fun create(bms: BmsDescriptor): DashboardViewModel
    }
}