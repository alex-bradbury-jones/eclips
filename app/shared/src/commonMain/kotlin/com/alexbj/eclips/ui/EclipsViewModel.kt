package com.alexbj.eclips.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.alexbj.eclips.BleConnectionState
import com.alexbj.eclips.BleManager
import com.alexbj.eclips.EclipsEvent
import com.alexbj.eclips.EclipsTelemetry
import com.alexbj.eclips.MockBleManager
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn

/**
 * ViewModel managing UI state for the Canyon Grizl ECLIPS dashboard.
 */
class EclipsViewModel(
    val bleManager: BleManager = MockBleManager()
) : ViewModel() {

    val connectionState: StateFlow<BleConnectionState> = bleManager.connectionState
    val telemetry: StateFlow<EclipsTelemetry> = bleManager.telemetry
    val lastEvent: StateFlow<EclipsEvent?> = bleManager.lastEvent

    fun startScan() {
        bleManager.startScan()
    }

    fun connect(address: String = "") {
        bleManager.connect(address)
    }

    fun disconnect() {
        bleManager.disconnect()
    }

    fun toggleFrontLight() {
        val current = telemetry.value.frontLightOn
        bleManager.toggleFrontLight(!current)
    }

    fun toggleRearLight() {
        val current = telemetry.value.rearLightOn
        bleManager.toggleRearLight(!current)
    }
}
