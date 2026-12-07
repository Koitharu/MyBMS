package org.koitharu.mybms.ui.dashboard

import androidx.lifecycle.viewModelScope
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.koitharu.bmslib.model.BmsDescriptor
import org.koitharu.bmslib.util.runCatchingCancellable
import org.koitharu.mybms.connection.BmsConnectionManager
import org.koitharu.mybms.ui.common.MviViewModel

@HiltViewModel(assistedFactory = DashboardViewModel.Factory::class)
class DashboardViewModel @AssistedInject constructor(
    @Assisted bms: BmsDescriptor,
    connectionManager: BmsConnectionManager,
) : MviViewModel<DashboardState, Nothing, Nothing>(DashboardState(bms)) {

    private val client = connectionManager.getOrCreate(bms)

    init {
        viewModelScope.launch(Dispatchers.Default) {
            client.telemetry.collect { telemetry ->
                state.update { it.copy(telemetry = telemetry) }
            }
        }
        connectToBms()
    }

    override fun handleIntent(intent: Nothing) {
        TODO("Not yet implemented")
    }

    private fun connectToBms() = viewModelScope.launch {
        viewModelScope.launch(Dispatchers.Default) {
            runCatchingCancellable {
                state.update { it.copy(connectionState = ConnectionState.CONNECTING) }
                client.isConnected
                    .drop(1)
                    .collect { isConnected ->
                        state.update {
                            it.copy(
                                connectionState = if (isConnected) {
                                    ConnectionState.CONNECTED
                                } else {
                                    ConnectionState.DISCONNECTED
                                }
                            )
                        }
                    }
                client.connect()
            }.onFailure {
                it.printStackTrace()
            }
        }
    }

    @AssistedFactory
    interface Factory {

        fun create(bms: BmsDescriptor): DashboardViewModel
    }
}