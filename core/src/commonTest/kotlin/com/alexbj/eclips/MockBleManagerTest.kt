package com.alexbj.eclips

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class MockBleManagerTest {

    @Test
    fun testInitialStateIsDisconnected() {
        val mockBle = MockBleManager(autoPollIntervalMs = 0)
        assertEquals(BleConnectionState.Disconnected, mockBle.connectionState.value)
    }

    @Test
    fun testScanLifecycle() {
        val mockBle = MockBleManager(autoPollIntervalMs = 0)
        mockBle.startScan()
        assertEquals(BleConnectionState.Scanning, mockBle.connectionState.value)

        mockBle.stopScan()
        assertEquals(BleConnectionState.Disconnected, mockBle.connectionState.value)
    }

    @Test
    fun testConnectAndLightToggles() = runTest {
        val mockBle = MockBleManager(coroutineScope = this, autoPollIntervalMs = 0)
        mockBle.connect()
        testScheduler.advanceUntilIdle()

        assertEquals(BleConnectionState.Connected, mockBle.connectionState.value)

        // Verify initial telemetry
        assertFalse(mockBle.telemetry.value.frontLightOn)
        assertFalse(mockBle.telemetry.value.rearLightOn)

        // Toggle Front Light ON
        mockBle.toggleFrontLight(true)
        assertTrue(mockBle.telemetry.value.frontLightOn)
        assertEquals(135, mockBle.lastEvent.value?.eventId)

        // Toggle Rear Light ON
        mockBle.toggleRearLight(true)
        assertTrue(mockBle.telemetry.value.rearLightOn)
        assertEquals(137, mockBle.lastEvent.value?.eventId)

        // Toggle Front Light OFF
        mockBle.toggleFrontLight(false)
        assertFalse(mockBle.telemetry.value.frontLightOn)
        assertEquals(136, mockBle.lastEvent.value?.eventId)

        // Disconnect
        mockBle.disconnect()
        assertEquals(BleConnectionState.Disconnected, mockBle.connectionState.value)
    }
}
