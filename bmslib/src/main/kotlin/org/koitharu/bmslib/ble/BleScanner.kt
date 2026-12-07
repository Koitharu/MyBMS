package org.koitharu.bmslib.ble

import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothAdapter.ACTION_STATE_CHANGED
import android.bluetooth.BluetoothAdapter.EXTRA_STATE
import android.bluetooth.BluetoothManager
import android.bluetooth.le.ScanCallback
import android.bluetooth.le.ScanResult
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import androidx.core.content.ContextCompat
import androidx.core.content.ContextCompat.RECEIVER_NOT_EXPORTED
import dagger.Reusable
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.collections.immutable.ImmutableCollection
import kotlinx.collections.immutable.persistentMapOf
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.ProducerScope
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.channels.trySendBlocking
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.runningFold
import org.koitharu.bmslib.model.BmsDescriptor
import javax.inject.Inject

@Reusable
@SuppressLint("MissingPermission")
class BleScanner @Inject constructor(
    @ApplicationContext private val context: Context
) {

    private val bluetooth = context.getSystemService(Context.BLUETOOTH_SERVICE) as BluetoothManager

    val isBluetoothEnabled: Boolean
        get() = bluetooth.adapter.isEnabled

    fun observeIsBluetoothEnabled(): Flow<Boolean> = callbackFlow {
        val stateReceiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context, intent: Intent) {
                if (intent.action == ACTION_STATE_CHANGED) {
                    val state = intent.getIntExtra(EXTRA_STATE, BluetoothAdapter.ERROR)
                    when (state) {
                        BluetoothAdapter.STATE_ON -> trySendBlocking(true)
                        BluetoothAdapter.STATE_OFF -> trySendBlocking(false)
                    }
                }
            }
        }
        val filter = IntentFilter(ACTION_STATE_CHANGED)
        ContextCompat.registerReceiver(context, stateReceiver, filter, RECEIVER_NOT_EXPORTED)
        awaitClose {
            context.unregisterReceiver(stateReceiver)
        }
    }.onStart {
        emit(isBluetoothEnabled)
    }.distinctUntilChanged()

    fun scan(): Flow<ImmutableCollection<BmsDescriptor>> = channelFlow {
        val scanner = bluetooth.adapter.bluetoothLeScanner
        checkNotNull(scanner) {
            "Cannot obtain bluetooth scanner"
        }
        val callback = ChannelScanCallback(this)
        scanner.startScan(callback)
        awaitClose { scanner.stopScan(callback) }
    }.flowOn(Dispatchers.IO)
        .runningFold(persistentMapOf<String, BmsDescriptor>()) { map, result ->
            map.putting(result.address, result)
        }.map {
            it.values
        }

    private class ChannelScanCallback(
        private val producerScope: ProducerScope<BmsDescriptor>
    ) : ScanCallback() {

        @SuppressLint("MissingPermission")
        override fun onScanResult(
            callbackType: Int,
            result: ScanResult?
        ) {
            val device = result?.device ?: return
            val descriptor = BmsDescriptor(
                name = result.scanRecord?.deviceName?.takeUnless { it.isBlank() } ?: try {
                    device.name
                } catch (_: SecurityException) {
                    null
                },
                address = device.address,
                rssi = result.rssi,
                protocol = null
            )
            producerScope.trySendBlocking(descriptor)
        }
    }
}