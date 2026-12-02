package com.alexbj.eclips

import com.alexbj.eclips.ui.EclipsViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class EclipsViewModelTest {

    private val testDispatcher = StandardTestDispatcher()

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun testViewModelConnectAndLightToggles() = runTest {
        val mockBle = MockBleManager(coroutineScope = this, autoPollIntervalMs = 0)
        val viewModel = EclipsViewModel(bleManager = mockBle)

        // Start collecting stateIn flows so WhileSubscribed stays active during test
        backgroundScope.launch { viewModel.connectionState.collect {} }
        backgroundScope.launch { viewModel.telemetry.collect {} }

        // Connect
        viewModel.connect()
        testDispatcher.scheduler.advanceUntilIdle()

        assertEquals(BleConnectionState.Connected, viewModel.connectionState.value)

        // Initial front/rear light state should be off
        assertFalse(viewModel.telemetry.value.frontLightOn)
        assertFalse(viewModel.telemetry.value.rearLightOn)

        // Toggle Front Light ON via ViewModel
        viewModel.toggleFrontLight()
        assertTrue(viewModel.telemetry.value.frontLightOn)

        // Toggle Rear Light ON via ViewModel
        viewModel.toggleRearLight()
        assertTrue(viewModel.telemetry.value.rearLightOn)

        // Disconnect
        viewModel.disconnect()
        assertEquals(BleConnectionState.Disconnected, viewModel.connectionState.value)
    }
}
