package org.koitharu.mybms.ui.dashboard

import androidx.lifecycle.viewModelScope
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.koitharu.bmslib.client.BmsClient
import org.koitharu.bmslib.model.BmsDescriptor
import org.koitharu.mybms.connection.BmsConnectionManager
import org.koitharu.mybms.ui.common.MviViewModel

@HiltViewModel(assistedFactory = DashboardViewModel.Factory::class)
class DashboardViewModel @AssistedInject constructor(
    @Assisted private val bms: BmsDescriptor,
    private val connectionManager: BmsConnectionManager,
) : MviViewModel<DashboardState, DashboardIntent, Nothing>(DashboardState(bms)) {

    private val client: BmsClient
        get() = connectionManager.getOrCreate(bms)

    init {
        viewModelScope.launch(Dispatchers.Default) {
            client.telemetry.collect { telemetry ->
                state.update { it.copy(telemetry = telemetry) }
            }
        }
        connectToBms()
    }

    override fun handleIntent(intent: DashboardIntent) {
        when (intent) {
            DashboardIntent.Connect -> client.connect()
            DashboardIntent.Disconnect -> client.disconnect()
        }
    }

    private fun connectToBms() = viewModelScope.launch(Dispatchers.Default) {
        launch {
            client.connectionState
                .collect { connectionState ->
                    state.update {
                        it.copy(
                            connectionState = connectionState
                        )
                    }
                }
        }
        client.connect()
    }

    @AssistedFactory
    interface Factory {

        fun create(bms: BmsDescriptor): DashboardViewModel
    }
}