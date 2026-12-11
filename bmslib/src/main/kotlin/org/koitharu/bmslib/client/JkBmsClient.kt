package org.koitharu.bmslib.client

import android.annotation.SuppressLint
import android.bluetooth.BluetoothGatt
import android.bluetooth.BluetoothGattCallback
import android.bluetooth.BluetoothGattCharacteristic
import android.bluetooth.BluetoothGattDescriptor
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothProfile
import android.content.Context
import android.os.Build
import kotlinx.collections.immutable.ImmutableSet
import kotlinx.collections.immutable.persistentSetOf
import kotlinx.collections.immutable.toImmutableList
import kotlinx.collections.immutable.toImmutableSet
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.cancelChildren
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import org.koitharu.bmslib.ble.BluetoothCompat
import org.koitharu.bmslib.model.BalanceState
import org.koitharu.bmslib.model.BmsAlarm
import org.koitharu.bmslib.model.BmsDescriptor
import org.koitharu.bmslib.model.BmsTelemetry
import org.koitharu.bmslib.model.ConnectionState.CONNECTED
import org.koitharu.bmslib.model.ConnectionState.CONNECTING
import org.koitharu.bmslib.model.ConnectionState.DISCONNECTED
import org.koitharu.bmslib.model.ConnectionState.DISCONNECTED_BY_USER
import java.nio.ByteBuffer
import java.util.EnumSet
import java.util.UUID
import kotlin.Double.Companion.NaN
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

@SuppressLint("MissingPermission")
internal class JkBmsClient(
    override val descriptor: BmsDescriptor,
    coroutineScope: CoroutineScope,
    private val context: Context
) : BmsClient {

    private val connectionScope: CoroutineScope = CoroutineScope(
        coroutineScope.coroutineContext +
                SupervisorJob(coroutineScope.coroutineContext[Job]) +
                Dispatchers.IO
    )

    override val telemetry = MutableStateFlow(BmsTelemetry())
    override val connectionState = MutableStateFlow(DISCONNECTED)

    private val adapter =
        (context.getSystemService(Context.BLUETOOTH_SERVICE) as BluetoothManager).adapter

    private var bluetoothGatt: BluetoothGatt? = null
    private var rxCharacteristic: BluetoothGattCharacteristic? = null
    private val rxBuffer = PingPongBuffer(320)

    private var reconnectJob: Job? = null
    private var connectRetries = 0

    override fun connect() {
        if (connectionState.value.isConnectedOrConnecting) {
            return
        }
        connectionState.value = CONNECTING
        bluetoothGatt = BluetoothCompat.connectGatt(
            context = context,
            device = adapter.getRemoteDevice(descriptor.address),
            isAutoConnect = false,
            callback = gattCallback
        )
    }

    override fun disconnect() {
        connectionState.value = DISCONNECTED_BY_USER
        bluetoothGatt?.disconnect()
    }

    private val gattCallback = object : BluetoothGattCallback() {
        override fun onConnectionStateChange(gatt: BluetoothGatt, status: Int, newState: Int) {
            if (newState == BluetoothProfile.STATE_CONNECTED && status == BluetoothGatt.GATT_SUCCESS) {
                reconnectJob?.cancel()
                reconnectJob = null
                connectRetries = 0
                gatt.discoverServices()
            } else if (newState == BluetoothProfile.STATE_DISCONNECTED) {
                onDisconnected()
            }
        }

        override fun onServicesDiscovered(gatt: BluetoothGatt, status: Int) {
            if (status != BluetoothGatt.GATT_SUCCESS) return
            val service = gatt.getService(SERVICE_UUID) ?: return
            val characteristic = service.getCharacteristic(CHAR_UUID) ?: return
            rxCharacteristic = characteristic

            gatt.setCharacteristicNotification(characteristic, true)
            val descriptor = characteristic.getDescriptor(CCCD_UUID) ?: return
            writeDescriptorCompat(
                gatt,
                descriptor,
                BluetoothGattDescriptor.ENABLE_NOTIFICATION_VALUE
            )
        }

        override fun onDescriptorWrite(
            gatt: BluetoothGatt,
            descriptor: BluetoothGattDescriptor,
            status: Int
        ) {
            if (status == BluetoothGatt.GATT_SUCCESS && descriptor.uuid == CCCD_UUID) {
                sendCommand(CMD_DEVICE_INFO)
                connectionScope.launch {
                    delay(300.milliseconds)
                    sendCommand(CMD_CELL_INFO)
                }
            }
        }

        override fun onCharacteristicChanged(
            gatt: BluetoothGatt,
            characteristic: BluetoothGattCharacteristic,
            value: ByteArray
        ) {
            if (characteristic.uuid == CHAR_UUID) {
                handleIncomingChunk(value)
            }
        }

        @Deprecated("Used for API level <= 32")
        @Suppress("DEPRECATION")
        override fun onCharacteristicChanged(
            gatt: BluetoothGatt,
            characteristic: BluetoothGattCharacteristic
        ) {
            if (characteristic.uuid == CHAR_UUID) {
                characteristic.value?.let { handleIncomingChunk(it) }
            }
        }
    }

    private fun sendCommand(command: Byte) {
        val gatt = bluetoothGatt ?: return
        val char = rxCharacteristic ?: return
        val payload = buildJkCommand(command)
        writeCharacteristicCompat(gatt, char, payload)
    }

    private fun buildJkCommand(command: Byte): ByteArray {
        val frame = ByteArray(20)
        frame[0] = 0xAA.toByte()
        frame[1] = 0x55.toByte()
        frame[2] = 0x90.toByte()
        frame[3] = 0xEB.toByte()
        frame[4] = command
        var crc = 0
        for (i in 0 until 19) {
            crc += (frame[i].toInt() and 0xFF)
        }
        frame[19] = (crc and 0xFF).toByte()
        return frame
    }

    @Synchronized
    private fun handleIncomingChunk(chunk: ByteArray) {
        if (chunk.size >= 4 &&
            chunk[0] == 0x55.toByte() &&
            chunk[1] == 0xAA.toByte() &&
            chunk[2] == 0xEB.toByte() &&
            chunk[3] == 0x90.toByte()
        ) {
            rxBuffer.clear()
        }

        rxBuffer.write(chunk)

        if (rxBuffer.position() >= 300) {
            rxBuffer

            val isJustConnected = connectionState.compareAndSet(CONNECTING, CONNECTED)
            rxBuffer.swapAndParse { frame ->
                if (isJustConnected || isTelemetryOutdated()) {
                    parseFrame(frame)?.let { status ->
                        telemetry.value = status
                    }
                }
            }
        }
    }

    private fun parseFrame(buffer: ByteBuffer): BmsTelemetry? {
        if (buffer.remaining() < 300 || buffer[4] != 0x02.toByte()) return null

        var calcCrc = 0
        for (i in 0 until 299) {
            calcCrc += (buffer[i].toInt() and 0xFF)
        }
        if ((calcCrc and 0xFF).toByte() != buffer[299]) return null

        val vOld = buffer.getInt(118).toLong() and 0xFFFFFFFFL
        val vNew = buffer.getInt(150).toLong() and 0xFFFFFFFFL
        val offset = if (vNew in 5000..150000 && vOld == 0L) 32 else 0
        val maxCells = if (offset == 32) 32 else 24

        val cellVoltages = ArrayList<Double>(maxCells)
        val cellResistances = ArrayList<Double>(maxCells)
        val resStartIndex = if (offset == 32) 80 else 64

        for (i in 0 until maxCells) {
            val cellMv = buffer.getShort(6 + i * 2).toInt() and 0xFFFF
            if (cellMv > 0) {
                cellVoltages.add(cellMv / 1000.0)
                val resMohm = buffer.getShort(resStartIndex + i * 2).toInt() and 0xFFFF
                cellResistances.add(resMohm / 1000.0)
            }
        }

        val summaryBase = if (offset == 32) 74 else 58
        val avgCellMv = buffer.getShort(summaryBase).toInt() and 0xFFFF
        val deltaCellMv = buffer.getShort(summaryBase + 2).toInt() and 0xFFFF
        val maxCellIdx = (buffer[summaryBase + 4].toInt() and 0xFF) + 1
        val minCellIdx = (buffer[summaryBase + 5].toInt() and 0xFF) + 1

        val balanceCurrentMa = buffer.getShort(112 + offset).toInt() // signed Int16
        val balanceState = buffer[114 + offset].toInt() and 0xFF

        val voltageMv = buffer.getInt(118 + offset).toLong() and 0xFFFFFFFFL
        val powerMw = buffer.getInt(122 + offset).toLong() and 0xFFFFFFFFL
        val currentMa = buffer.getInt(126 + offset) // signed Int32

        val mosTemp = buffer.getShort(130 + offset) / 10.0
        val rawT1 = buffer.getShort(132 + offset)
        val rawT2 = buffer.getShort(134 + offset)
        val temp1 = if (rawT1 <= -900) NaN else rawT1 / 10.0
        val temp2 = if (rawT2 <= -900) NaN else rawT2 / 10.0

        val alarmMask = buffer.getShort(136 + offset).toInt() and 0xFFFF
        val soc = buffer[141 + offset].toInt() and 0xFF
        val remainingMah = buffer.getInt(142 + offset).toLong() and 0xFFFFFFFFL
        val nominalMah = buffer.getInt(146 + offset).toLong() and 0xFFFFFFFFL
        val cycleCount = buffer.getInt(150 + offset)
        val totalCycleMah = buffer.getInt(154 + offset).toLong() and 0xFFFFFFFFL
        val soh = buffer[158 + offset].toInt() and 0xFF

        val chargeMosOn = (buffer[166 + offset].toInt() and 0xFF) != 0
        val dischargeMosOn = (buffer[167 + offset].toInt() and 0xFF) != 0
        val uptimeSec = buffer.getInt(170 + offset).toLong() and 0xFFFFFFFFL

        return BmsTelemetry(
            socPercent = soc,
            sohPercent = soh,
            voltageVolts = voltageMv / 1000.0,
            currentAmps = currentMa / 1000.0,
            powerWatts = powerMw / 1000.0,
            remainingAh = remainingMah / 1000.0,
            nominalAh = nominalMah / 1000.0,
            totalCycleAh = totalCycleMah / 1000.0,
            cycleCount = cycleCount,
            cellVoltagesVolts = cellVoltages.toImmutableList(),
            cellResistancesOhms = cellResistances.toImmutableList(),
            avgCellVoltageVolts = avgCellMv / 1000.0,
            deltaCellVoltageVolts = deltaCellMv / 1000.0,
            maxCellIndex = maxCellIdx,
            minCellIndex = minCellIdx,
            balanceCurrentAmps = balanceCurrentMa / 1000.0,
            balanceState = when (balanceState) {
                0 -> BalanceState.OFF
                1 -> BalanceState.CHARGE
                2 -> BalanceState.DISCHARGE
                else -> null
            },
            mosTempCelsius = mosTemp,
            temp1Celsius = temp1,
            temp2Celsius = temp2,
            isChargeMosOn = chargeMosOn,
            isDischargeMosOn = dischargeMosOn,
            uptimeSeconds = uptimeSec,
            alarms = decodeAlarms(alarmMask)
        )
    }

    private fun decodeAlarms(mask: Int): ImmutableSet<BmsAlarm> {
        if (mask == 0) return persistentSetOf()
        val result = EnumSet.noneOf(BmsAlarm::class.java)
        for (bit in BmsAlarm.entries.indices) {
            if ((mask and (1 shl bit)) != 0) {
                result.add(BmsAlarm.entries[bit])
            }
        }
        return result.toImmutableSet()
    }

    @Suppress("DEPRECATION")
    private fun writeCharacteristicCompat(
        gatt: BluetoothGatt,
        characteristic: BluetoothGattCharacteristic,
        data: ByteArray
    ) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            gatt.writeCharacteristic(
                characteristic,
                data,
                BluetoothGattCharacteristic.WRITE_TYPE_NO_RESPONSE
            )
        } else {
            characteristic.writeType = BluetoothGattCharacteristic.WRITE_TYPE_NO_RESPONSE
            characteristic.value = data
            gatt.writeCharacteristic(characteristic)
        }
    }

    @Suppress("DEPRECATION")
    private fun writeDescriptorCompat(
        gatt: BluetoothGatt,
        descriptor: BluetoothGattDescriptor,
        value: ByteArray
    ) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            gatt.writeDescriptor(descriptor, value)
        } else {
            descriptor.value = value
            gatt.writeDescriptor(descriptor)
        }
    }

    private fun onDisconnected() {
        telemetry.value = BmsTelemetry()
        connectionScope.coroutineContext[Job]?.cancelChildren()
        bluetoothGatt?.close()
        bluetoothGatt = null
        rxCharacteristic = null
        rxBuffer.clear()
        if (connectionState.value != DISCONNECTED_BY_USER) {
            connectionState.value = DISCONNECTED
            if (!adapter.isEnabled) {
                reconnectJob?.cancel()
                reconnectJob = null
                connectRetries = 0
                return
            }
            val prevJob = reconnectJob
            reconnectJob = connectionScope.launch {
                prevJob?.cancelAndJoin()
                connectRetries++
                delay((3 * connectRetries).seconds)
                connect()
            }
        }
    }

    private fun isTelemetryOutdated(): Boolean {
        val now = System.currentTimeMillis()
        return telemetry.value.timestamp + UPDATE_DELAY <= now
    }

    private companion object {
        val SERVICE_UUID: UUID = UUID.fromString("0000ffe0-0000-1000-8000-00805f9b34fb")
        val CHAR_UUID: UUID = UUID.fromString("0000ffe1-0000-1000-8000-00805f9b34fb")
        val CCCD_UUID: UUID = UUID.fromString("00002902-0000-1000-8000-00805f9b34fb")

        const val CMD_DEVICE_INFO: Byte = 0x97.toByte()
        const val CMD_CELL_INFO: Byte = 0x96.toByte()

        const val UPDATE_DELAY = 1_000L
    }
}

