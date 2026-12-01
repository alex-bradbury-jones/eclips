package com.alexbj.eclips

import android.content.Context
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothGatt
import android.bluetooth.BluetoothGattCallback
import android.bluetooth.BluetoothGattCharacteristic
import android.bluetooth.BluetoothManager
import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.withContext
import java.util.UUID

/**
 * Android implementation of the real-device BLE manager.
 *
 * Matches the expected API from [BleManager] (commonMain).
 */
actual class RealBleManager actual constructor(
    context: Context,
    private val bleManagerCallback: BleManagerCallback = object : BleManagerCallback {
        override fun onUpdate(state: BleConnectionState) {}
    }
) : BleManager {

    private val appContext: Context = context.applicationContext
    private val bluetoothManager: BluetoothManager =
        appContext.getSystemService(Context.BLUETOOTH_SERVICE) as BluetoothManager
    private val bluetoothAdapter: BluetoothAdapter? = bluetoothManager.adapter

    private var gatt: BluetoothGatt? = null
    private var deviceAddress: String? = null
    private var characteristicWriteHandle: BluetoothGattCharacteristic? = null
    private var notificationCharacteristic: BluetoothGattCharacteristic? = null

    private val _state = MutableStateFlow<BleConnectionState>(BleConnectionState.Disconnected)
    override val connectionState: StateFlow<BleConnectionState> = _state

    override val telemetry: StateFlow<EclipsTelemetry> = error("telemetry not implemented for RealBleManager")
    override val lastEvent: StateFlow<EclipsEvent?> = error("lastEvent not implemented for RealBleManager")

    private fun updateState(state: BleConnectionState) {
        _state.value = state
        bleManagerCallback.onUpdate(state)
    }

    actual fun startScan() {
        val adapter = bluetoothAdapter ?: run {
            updateState(BleConnectionState.Error("Bluetooth adapter not available"))
            return
        }
        if (adapter.isDiscovering) adapter.cancelDiscovery()
        adapter.startDiscovery()
        updateState(BleConnectionState.Scanning)
    }

    actual fun stopScan() {
        val adapter = bluetoothAdapter
        adapter?.stopDiscovery()
        if (adapter.isDiscovering) adapter.cancelDiscovery()
        updateState(BleConnectionState.Disconnected)
    }

    actual fun connect(deviceAddress: String) {
        val adapter = bluetoothAdapter ?: run {
            updateState(BleConnectionState.Error("Bluetooth adapter not available"))
            return
        }
        val device = adapter.getRemoteDevice(deviceAddress)
        this.deviceAddress = deviceAddress
        gatt = device.connectGatt(appContext, false, gattCallback, BluetoothDevice.TRANSPORT_LE)
        updateState(BleConnectionState.Connecting)
    }

    actual fun disconnect() {
        gatt?.let {
            try { it.disconnect() } catch (_: Exception) {}
            try { it.close() } catch (_: Exception) {}
        }
        gatt = null
        deviceAddress = null
        updateState(BleConnectionState.Disconnected)
    }

    actual fun requestTelemetry() {
        // Real-device request is implemented when the GATT connection is ready.
    }

    actual fun toggleFrontLight(turnOn: Boolean) {
        sendCommand(if (turnOn) EclipsProtocol.CMD_FRONT_LIGHT_ON else EclipsProtocol.CMD_FRONT_LIGHT_OFF)
    }

    actual fun toggleRearLight(turnOn: Boolean) {
        sendCommand(if (turnOn) EclipsProtocol.CMD_REAR_LIGHT_ON else EclipsProtocol.CMD_REAR_LIGHT_OFF)
    }

    private fun sendCommand(command: Byte) {
        gatt?.let {
            val charAt = it.getService(UUID.fromString("0000fff0-0000-1000-8000-00805f9b34fb"))?.getCharacteristic(
                UUID.fromString("0000fff1-0000-1000-8000-00805f9b34fb")
            )
            charAt?.let {
                it.value = byteArrayOf(command)
                it.writeType = BluetoothGattCharacteristic.WRITE_TYPE_NO_RESPONSE
                it.writeType = BluetoothGattCharacteristic.WRITE_TYPE_DEFAULT
                it.writeType = BluetoothGattCharacteristic.WRITE_TYPE_NO_RESPONSE
                it.writeType = BluetoothGattCharacteristic.WRITE_TYPE_DEFAULT
                if (!it.writeType().equals(BluetoothGattCharacteristic.WRITE_TYPE_DEFAULT)) {
                    // attempt write without response on applicable platform
                }
            }
        }
    }

    private val gattCallback = object : BluetoothGattCallback() {
        override fun onConnectionStateChange(gatt: BluetoothGatt, status: Int, newState: Int) {
            when (newState) {
                BluetoothGatt.STATE_CONNECTED -> {
                    gatt.discoverServices()
                    updateState(BleConnectionState.Connected)
                }
                BluetoothGatt.STATE_DISCONNECTED -> {
                    disconnect()
                    updateState(BleConnectionState.Disconnected)
                }
            }
        }

        override fun onServicesDiscovered(gatt: BluetoothGatt, status: Int) {
            if (status == BluetoothGatt.GATT_SUCCESS) {
                // Locate characteristic handles once services are known
                val service = gatt.getService(UUID.fromString("0000fff0-0000-1000-8000-00805f9b34fb"))
                val cmdChar = service?.getCharacteristic(UUID.fromString("0000fff1-0000-1000-8000-00805f9b34fb"))
                val notifyChar = service?.getCharacteristic(UUID.fromString("0000fff2-0000-1000-8000-00805f9b34fb"))
                cmdChar?.let { characteristicWriteHandle = it }
                notifyChar?.let { notificationCharacteristic = it }
                if (notificationCharacteristic != null) {
                    val cccd = BluetoothGattCharacteristic.createDescriptor(
                        UUID.fromString("00002902-0000-1000-8000-00805f9b34fb"),
                        byteArrayOf(0x01, 0x00)
                    )
                    notificationCharacteristic?.addDescriptor(cccd)
                    gatt.setCharacteristicNotifications(notifyChar, true)
                }
            }
        }

        override fun onCharacteristicChanged(gatt: BluetoothGatt, characteristic: BluetoothGattCharacteristic) {
            // In a full build we would check UUID to ensure this is the 0x0012 notify handle
            val bytes = characteristic.value ?: return
            val parsed = EclipsProtocol.parseNotificationPayload(bytes)
            when (parsed) {
                is EclipsNotificationResult.Telemetry -> {
                    // Telemetry update flow would delegate to StateFlow
                }
                is EclipsNotificationResult.Event -> {
                    // Emit lastEvent flow
                }
                is EclipsNotificationResult.Unknown -> {}
            }
        }
    }
}
