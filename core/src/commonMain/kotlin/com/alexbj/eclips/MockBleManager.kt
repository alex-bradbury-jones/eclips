package com.alexbj.eclips

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * Simulated BLE Manager for Canyon Grizl ECLIPS power system.
 * Allows offline development, UI previews, and unit testing without physical bike hardware.
 */
class MockBleManager(
    private val coroutineScope: CoroutineScope = CoroutineScope(Dispatchers.Default),
    private val autoPollIntervalMs: Long = 5000L
) : BleManager {

    private val _connectionState = MutableStateFlow<BleConnectionState>(BleConnectionState.Disconnected)
    override val connectionState: StateFlow<BleConnectionState> = _connectionState.asStateFlow()

    private val _telemetry = MutableStateFlow(
        EclipsTelemetry(
            uid = "cps_02_mock",
            chg = "255, 0",
            iBatMa = 0,
            vBatMv = 8379,
            socPercent = 98,
            usb = 0,
            frontLightOn = false,
            rearLightOn = false,
            brakeLightOn = true,
            speedKmH = 0.0,
            firmwareVersion = "0.1.2-mock",
            powerState = 1,
            count = 100
        )
    )
    override val telemetry: StateFlow<EclipsTelemetry> = _telemetry.asStateFlow()

    private val _lastEvent = MutableStateFlow<EclipsEvent?>(null)
    override val lastEvent: StateFlow<EclipsEvent?> = _lastEvent.asStateFlow()

    private var pollingJob: Job? = null

    override fun startScan() {
        if (_connectionState.value == BleConnectionState.Connected) return
        _connectionState.value = BleConnectionState.Scanning
    }

    override fun stopScan() {
        if (_connectionState.value == BleConnectionState.Scanning) {
            _connectionState.value = BleConnectionState.Disconnected
        }
    }

    override fun connect(deviceAddress: String) {
        coroutineScope.launch {
            _connectionState.value = BleConnectionState.Connecting
            delay(500) // Simulate BLE connection handshake latency
            _connectionState.value = BleConnectionState.Connected
            startPolling()
        }
    }

    override fun disconnect() {
        pollingJob?.cancel()
        pollingJob = null
        _connectionState.value = BleConnectionState.Disconnected
    }

    override fun requestTelemetry() {
        if (_connectionState.value != BleConnectionState.Connected) return
        val current = _telemetry.value
        _telemetry.value = current.copy(
            count = current.count + 1,
            vBatMv = if (current.vBatMv > 8000) current.vBatMv - 1 else current.vBatMv
        )
    }

    override fun toggleFrontLight(turnOn: Boolean) {
        if (_connectionState.value != BleConnectionState.Connected) return
        val eventId = if (turnOn) 135 else 136
        _lastEvent.value = EclipsEvent(eventId, "Event received: $eventId")
        _telemetry.value = _telemetry.value.copy(
            frontLightOn = turnOn,
            count = _telemetry.value.count + 1
        )
    }

    override fun toggleRearLight(turnOn: Boolean) {
        if (_connectionState.value != BleConnectionState.Connected) return
        val eventId = if (turnOn) 137 else 138
        _lastEvent.value = EclipsEvent(eventId, "Event received: $eventId")
        _telemetry.value = _telemetry.value.copy(
            rearLightOn = turnOn,
            count = _telemetry.value.count + 1
        )
    }

    private fun startPolling() {
        pollingJob?.cancel()
        if (autoPollIntervalMs <= 0) return
        pollingJob = coroutineScope.launch {
            while (_connectionState.value == BleConnectionState.Connected) {
                delay(autoPollIntervalMs)
                requestTelemetry()
            }
        }
    }
}
