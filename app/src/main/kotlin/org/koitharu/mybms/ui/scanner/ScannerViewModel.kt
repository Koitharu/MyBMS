package org.koitharu.mybms.ui.scanner

import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.plus
import org.koitharu.bmslib.ble.BleScanner
import org.koitharu.bmslib.model.BmsDescriptor
import org.koitharu.mybms.storage.KnownBmsStorage
import org.koitharu.mybms.ui.common.MviViewModel
import javax.inject.Inject

@HiltViewModel
class ScannerViewModel @Inject constructor(
    private val bleScanner: BleScanner,
    private val storage: KnownBmsStorage,
) : MviViewModel<ScannerState, ScannerIntent, ScannerEffect>(ScannerState()) {

    private var scanJob: Job? = null

    init {
        bleScanner.observeIsBluetoothEnabled()
            .onEach { isBluetoothEnabled ->
                state.update {
                    it.copy(isBluetoothDisabled = !isBluetoothEnabled)
                }
                scanJob?.cancel()
                scanJob = if (isBluetoothEnabled) {
                    startScan()
                } else {
                    null
                }
            }.launchIn(viewModelScope + Dispatchers.Default)
    }

    override fun handleIntent(intent: ScannerIntent) {
        when (intent) {
            is ScannerIntent.Connect -> connect(
                intent.descriptor.copy(protocol = intent.protocolOverride)
            )
        }
    }

    private fun connect(bms: BmsDescriptor) = viewModelScope.launch(Dispatchers.Default) {
        storage.store(bms, true)
        sendEffect(ScannerEffect.OpenDashboard(bms))
    }

    private fun startScan() = viewModelScope.launch(Dispatchers.Default) {
        state.update { it.copy(isScanning = true) }
        try {
            combine(
                bleScanner.scan(),
                storage.observeAll(),
            ) { scanned, known ->
                mergeDevices(scanned, known)
            }.collect { found ->
                state.update {
                    it.copy(foundDevices = found.toImmutableList())
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            sendEffect(ScannerEffect.OnError(e))
        } finally {
            state.update { it.copy(isScanning = false) }
        }
    }

    private fun mergeDevices(
        scanned: Collection<BmsDescriptor>,
        known: Collection<BmsDescriptor>,
    ): List<BmsDescriptor> {
        val result = HashMap<String, BmsDescriptor>(known.size + scanned.size)
        known.associateByTo(result) { it.address }
        for (found in scanned) {
            val protocol = result[found.address]?.protocol
            result[found.address] = if (protocol == null) {
                found
            } else {
                found.copy(protocol = protocol)
            }
        }
        return result.values.sortedBy { it.rssi }
    }
}