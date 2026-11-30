package com.alexbj.eclips

/**
 * Data model representing live telemetry received from the Canyon Grizl ECLIPS battery system.
 */
data class EclipsTelemetry(
    val uid: String = "",
    val chg: String = "",
    val iBatMa: Int = 0,
    val vBatMv: Int = 0,
    val socPercent: Int = 0,
    val usb: Int = 0,
    val frontLightOn: Boolean = false,
    val rearLightOn: Boolean = false,
    val brakeLightOn: Boolean = false,
    val speedKmH: Double = 0.0,
    val firmwareVersion: String = "",
    val powerState: Int = 0,
    val count: Int = 0,
    val tpsCommFail: Int = 0,
    val eepromVer: String = "",
    val pairedConn: Int = 0,
    val vac1: Int = 0,
    val vac2: Int = 0,
    val rawMap: Map<String, String> = emptyMap()
) {
    /**
     * Helper indicator whether the battery is currently drawing charging current.
     */
    val isCharging: Boolean
        get() = iBatMa > 0 || chg.startsWith("255")
}

/**
 * Represents an event response notification from the ECLIPS device (e.g., "Event received: 135").
 */
data class EclipsEvent(
    val eventId: Int,
    val rawMessage: String
)
