package com.alexbj.eclips

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class EclipsProtocolTest {

    private val sampleTelemetryAscii = """
        UID: cps_02
        Chg: 255, 0
        iBat: 0 mA
        VBat: 8379 mV
        SOC: 100%
        USB: 0
        FL: 0
        RL: 0
        BL: 1
        Speed: 0 km/h
        FW: 0.1.2
        Power State: 1
        Count: 386
        TPS_COMM_Fail: 1
        EEPROM_Ver: 0006
        Paired_Conn: 2
        VAC1: 5
        VAC2: 8192
    """.trimIndent()

    private val sampleLightOnTelemetryAscii = """
        UID: cps_02
        Chg: 255, 0
        iBat: 1500 mA
        VBat: 8400 mV
        SOC: 95%
        USB: 1
        FL: 1
        RL: 1
        BL: 1
        Speed: 25.5 km/h
        FW: 0.1.2
        Power State: 1
    """.trimIndent()

    @Test
    fun testParseSampleTelemetryPayload() {
        val result = EclipsProtocol.parseNotificationPayload(sampleTelemetryAscii)
        assertTrue(result is EclipsNotificationResult.Telemetry)

        val telemetry = result.data
        assertEquals("cps_02", telemetry.uid)
        assertEquals("255, 0", telemetry.chg)
        assertEquals(0, telemetry.iBatMa)
        assertEquals(8379, telemetry.vBatMv)
        assertEquals(100, telemetry.socPercent)
        assertEquals(0, telemetry.usb)
        assertFalse(telemetry.frontLightOn)
        assertFalse(telemetry.rearLightOn)
        assertTrue(telemetry.brakeLightOn)
        assertEquals(0.0, telemetry.speedKmH)
        assertEquals("0.1.2", telemetry.firmwareVersion)
        assertEquals(1, telemetry.powerState)
        assertEquals(386, telemetry.count)
        assertEquals(1, telemetry.tpsCommFail)
        assertEquals("0006", telemetry.eepromVer)
        assertEquals(2, telemetry.pairedConn)
        assertEquals(5, telemetry.vac1)
        assertEquals(8192, telemetry.vac2)
        assertTrue(telemetry.isCharging)
    }

    @Test
    fun testParseLightOnAndActiveStatus() {
        val result = EclipsProtocol.parseNotificationPayload(sampleLightOnTelemetryAscii)
        assertTrue(result is EclipsNotificationResult.Telemetry)

        val telemetry = result.data
        assertEquals(1500, telemetry.iBatMa)
        assertEquals(8400, telemetry.vBatMv)
        assertEquals(95, telemetry.socPercent)
        assertEquals(1, telemetry.usb)
        assertTrue(telemetry.frontLightOn)
        assertTrue(telemetry.rearLightOn)
        assertTrue(telemetry.brakeLightOn)
        assertEquals(25.5, telemetry.speedKmH)
        assertTrue(telemetry.isCharging)
    }

    @Test
    fun testParseEventNotification() {
        val payload1 = "Event received: 135"
        val result1 = EclipsProtocol.parseNotificationPayload(payload1)
        assertTrue(result1 is EclipsNotificationResult.Event)
        assertEquals(135, result1.event.eventId)

        val payload2 = "Event received: 137"
        val result2 = EclipsProtocol.parseNotificationPayload(payload2)
        assertTrue(result2 is EclipsNotificationResult.Event)
        assertEquals(137, result2.event.eventId)
    }

    @Test
    fun testByteArrayParsing() {
        val bytes = sampleTelemetryAscii.encodeToByteArray()
        val result = EclipsProtocol.parseNotificationPayload(bytes)
        assertTrue(result is EclipsNotificationResult.Telemetry)
        assertEquals("cps_02", result.data.uid)
    }

    @Test
    fun testCommandByteConstants() {
        assertEquals(0x0E.toByte(), EclipsProtocol.CMD_STATUS)
        assertEquals(0x03.toByte(), EclipsProtocol.CMD_FRONT_LIGHT_ON)
        assertEquals(0x04.toByte(), EclipsProtocol.CMD_FRONT_LIGHT_OFF)
        assertEquals(0x05.toByte(), EclipsProtocol.CMD_REAR_LIGHT_ON)
        assertEquals(0x06.toByte(), EclipsProtocol.CMD_REAR_LIGHT_OFF)
    }

    @Test
    fun testEmptyOrInvalidPayload() {
        val result = EclipsProtocol.parseNotificationPayload("")
        assertTrue(result is EclipsNotificationResult.Unknown)
    }
}
