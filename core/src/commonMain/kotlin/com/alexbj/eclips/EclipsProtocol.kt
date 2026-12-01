package com.alexbj.eclips

/**
 * Protocol constants and packet parser for the Canyon Grizl ECLIPS BLE system.
 */
object EclipsProtocol {
    // BLE GATT Handles identified from BLE HCI debug traces
    const val CCCD_HANDLE = 0x0013
    const val NOTIFICATION_HANDLE = 0x0012
    const val COMMAND_HANDLE = 0x0015

    // Notification enable/disable byte arrays
    val ENABLE_NOTIFICATION_BYTES = byteArrayOf(0x01, 0x00)
    val DISABLE_NOTIFICATION_BYTES = byteArrayOf(0x00, 0x00)

    // GATT Commands sent to Command Handle 0x0015
    const val CMD_STATUS: Byte = 0x0E           // 14 decimal - Request telemetry update
    const val CMD_FRONT_LIGHT_ON: Byte = 0x03   // Turn Front Light ON
    const val CMD_FRONT_LIGHT_OFF: Byte = 0x04  // Turn Front Light OFF
    const val CMD_REAR_LIGHT_ON: Byte = 0x05    // Turn Rear Light ON
    const val CMD_REAR_LIGHT_OFF: Byte = 0x06   // Turn Rear Light OFF

    /**
     * Parses a byte array received from notification handle 0x0012.
     */
    fun parseNotificationPayload(bytes: ByteArray): EclipsNotificationResult {
        val ascii = bytes.decodeToString()
        return parseNotificationPayload(ascii)
    }

    /**
     * Parses an ASCII notification string received from handle 0x0012.
     */
    fun parseNotificationPayload(asciiPayload: String): EclipsNotificationResult {
        val trimmed = asciiPayload.trim()
        if (trimmed.startsWith("Event received:")) {
            val eventIdStr = trimmed.removePrefix("Event received:").trim()
            val eventId = eventIdStr.toIntOrNull() ?: -1
            return EclipsNotificationResult.Event(EclipsEvent(eventId, trimmed))
        }

        val map = mutableMapOf<String, String>()
        val lines = asciiPayload.split('\n', '\r')
        for (line in lines) {
            val idx = line.indexOf(':')
            if (idx > 0) {
                val key = line.substring(0, idx).trim()
                val value = line.substring(idx + 1).trim()
                if (key.isNotEmpty()) {
                    map[key] = value
                }
            }
        }

        if (map.isEmpty()) {
            return EclipsNotificationResult.Unknown(asciiPayload)
        }

        val telemetry = EclipsTelemetry(
            uid = map["UID"] ?: "",
            chg = map["Chg"] ?: "",
            iBatMa = parseFirstInt(map["iBat"]),
            vBatMv = parseFirstInt(map["VBat"]),
            socPercent = parseFirstInt(map["SOC"]),
            usb = map["USB"]?.toIntOrNull() ?: 0,
            frontLightOn = map["FL"] == "1",
            rearLightOn = map["RL"] == "1",
            brakeLightOn = map["BL"] == "1",
            speedKmH = parseFirstDouble(map["Speed"]),
            firmwareVersion = map["FW"] ?: "",
            powerState = map["Power State"]?.toIntOrNull() ?: 0,
            count = map["Count"]?.toIntOrNull() ?: 0,
            tpsCommFail = map["TPS_COMM_Fail"]?.toIntOrNull() ?: 0,
            eepromVer = map["EEPROM_Ver"] ?: "",
            pairedConn = map["Paired_Conn"]?.toIntOrNull() ?: 0,
            vac1 = map["VAC1"]?.toIntOrNull() ?: 0,
            vac2 = map["VAC2"]?.toIntOrNull() ?: 0,
            rawMap = map
        )

        return EclipsNotificationResult.Telemetry(telemetry)
    }

    private fun parseFirstInt(str: String?): Int {
        if (str == null) return 0
        val regex = Regex("""-?\d+""")
        val match = regex.find(str)
        return match?.value?.toIntOrNull() ?: 0
    }

    private fun parseFirstDouble(str: String?): Double {
        if (str == null) return 0.0
        val regex = Regex("""-?\d+(\.\d+)?""")
        val match = regex.find(str)
        return match?.value?.toDoubleOrNull() ?: 0.0
    }
}

/**
 * Result of parsing a notification payload from the ECLIPS device.
 */
sealed class EclipsNotificationResult {
    data class Telemetry(val data: EclipsTelemetry) : EclipsNotificationResult()
    data class Event(val event: EclipsEvent) : EclipsNotificationResult()
    data class Unknown(val raw: String) : EclipsNotificationResult()
}
