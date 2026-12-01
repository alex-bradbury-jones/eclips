package com.alexbj.eclips

import kotlinx.coroutines.flow.StateFlow

/**
 * Connection states for BLE communication with ECLIPS.
 */
sealed class BleConnectionState {
    object Disconnected : BleConnectionState()
    object Scanning : BleConnectionState()
    object Connecting : BleConnectionState()
    object Connected : BleConnectionState()
    data class Error(val message: String) : BleConnectionState()
}

/**
 * Universal interface for BLE manager (real device drivers and mock simulators).
 */
interface BleManager {
    val connectionState: StateFlow<BleConnectionState>
    val telemetry: StateFlow<EclipsTelemetry>
    val lastEvent: StateFlow<EclipsEvent?>

    fun startScan()
    fun stopScan()
    fun connect(deviceAddress: String = "")
    fun disconnect()
    fun requestTelemetry()
    fun toggleFrontLight(turnOn: Boolean)
    fun toggleRearLight(turnOn: Boolean)
}
