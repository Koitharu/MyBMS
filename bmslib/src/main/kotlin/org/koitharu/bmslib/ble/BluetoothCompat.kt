package org.koitharu.bmslib.ble

import android.annotation.SuppressLint
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothGatt
import android.bluetooth.BluetoothGattCallback
import android.bluetooth.BluetoothGattConnectionSettings
import android.content.Context
import android.os.Build
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.asExecutor

@SuppressLint("MissingPermission")
internal object BluetoothCompat {

    fun connectGatt(
        context: Context,
        device: BluetoothDevice,
        isAutoConnect: Boolean,
        callback: BluetoothGattCallback,
    ): BluetoothGatt {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.CINNAMON_BUN) {
            device.connectGatt(
                BluetoothGattConnectionSettings.Builder()
                    .setAutoConnectEnabled(isAutoConnect)
                    .build(),
                Dispatchers.IO.asExecutor(),
                callback
            ) ?: error("null was returned by connectGatt")
        } else {
            @Suppress("DEPRECATION")
            device.connectGatt(context, false, callback, BluetoothDevice.TRANSPORT_LE)
        }
    }
}