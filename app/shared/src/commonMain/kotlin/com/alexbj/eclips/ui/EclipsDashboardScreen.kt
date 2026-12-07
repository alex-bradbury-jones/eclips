package com.alexbj.eclips.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeContentPadding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.alexbj.eclips.BleConnectionState
import com.alexbj.eclips.EclipsTelemetry

// Custom dark colors for cycling battery computer aesthetic
private val DarkBackground = Color(0xFF121418)
private val CardBackground = Color(0xFF1E222A)
private val PrimaryCyan = Color(0xFF00E5FF)
private val SuccessGreen = Color(0xFF00E676)
private val WarningYellow = Color(0xFFFFD600)
private val DangerRed = Color(0xFFFF1744)

@Composable
fun EclipsDashboardApp(
    viewModel: EclipsViewModel = androidx.lifecycle.viewmodel.compose.viewModel { EclipsViewModel() }
) {
    val darkScheme = darkColorScheme(
        primary = PrimaryCyan,
        background = DarkBackground,
        surface = CardBackground
    )

    MaterialTheme(colorScheme = darkScheme) {
        Surface(
            modifier = Modifier
                .fillMaxSize(),
            color = DarkBackground
        ) {
            val connectionState by viewModel.connectionState.collectAsState()
            val telemetry by viewModel.telemetry.collectAsState()
            val lastEvent by viewModel.lastEvent.collectAsState()

            Column(
                modifier = Modifier
                    .safeDrawingPadding()
                    .fillMaxSize()
                    .padding(16.dp)
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Top Connection Header
                ConnectionHeaderCard(
                    connectionState = connectionState,
                    onConnectClick = { viewModel.connect() },
                    onDisconnectClick = { viewModel.disconnect() }
                )

                Spacer(modifier = Modifier.height(16.dp))

                // Battery Capacity Card
                BatteryGaugeCard(telemetry = telemetry)

                Spacer(modifier = Modifier.height(16.dp))

                // Light Controls Card
                LightControlPanelCard(
                    telemetry = telemetry,
                    onToggleFrontLight = { viewModel.toggleFrontLight() },
                    onToggleRearLight = { viewModel.toggleRearLight() }
                )

                Spacer(modifier = Modifier.height(16.dp))

                // System Telemetry Grid
                TelemetryGridCard(telemetry = telemetry)

                // Event Notification Toast
                lastEvent?.let { event ->
                    Spacer(modifier = Modifier.height(12.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color(0xFF2C3240))
                            .padding(12.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "⚡ ${event.rawMessage}",
                            color = PrimaryCyan,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ConnectionHeaderCard(
    connectionState: BleConnectionState,
    onConnectClick: () -> Unit,
    onDisconnectClick: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = CardBackground),
        shape = RoundedCornerShape(16.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "Canyon Grizl ECLIPS",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
                Spacer(modifier = Modifier.height(4.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    val (statusText, statusColor) = when (connectionState) {
                        is BleConnectionState.Connected -> "Connected" to SuccessGreen
                        is BleConnectionState.Connecting -> "Connecting..." to WarningYellow
                        is BleConnectionState.Scanning -> "Scanning..." to PrimaryCyan
                        is BleConnectionState.Disconnected -> "Disconnected" to Color.Gray
                        is BleConnectionState.Error -> "Error" to DangerRed
                    }
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(statusColor)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = statusText,
                        fontSize = 14.sp,
                        color = statusColor
                    )
                }
            }

            if (connectionState is BleConnectionState.Connected) {
                OutlinedButton(
                    modifier = Modifier.safeContentPadding(),
                    onClick = onDisconnectClick,
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("Disconnect", color = Color.White)
                }
            } else {
                Button(
                    modifier = Modifier.safeContentPadding(),
                    onClick = onConnectClick,
                    colors = ButtonDefaults.buttonColors(containerColor = PrimaryCyan),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("Connect", color = DarkBackground, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun BatteryGaugeCard(telemetry: EclipsTelemetry) {
    val soc = telemetry.socPercent
    val socColor = when {
        soc > 50 -> SuccessGreen
        soc > 20 -> WarningYellow
        else -> DangerRed
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = CardBackground),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "BATTERY CAPACITY",
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = Color.Gray
            )

            Spacer(modifier = Modifier.height(16.dp))

            Box(contentAlignment = Alignment.Center) {
                CircularProgressIndicator(
                    progress = { (soc / 100f).coerceIn(0f, 1f) },
                    modifier = Modifier.size(130.dp),
                    color = socColor,
                    strokeWidth = 10.dp,
                    trackColor = Color(0xFF2A303C)
                )
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "$soc%",
                        fontSize = 32.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color.White
                    )
                    if (telemetry.isCharging) {
                        Text(
                            text = "⚡ CHARGING",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = SuccessGreen
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                val volts = (telemetry.vBatMv / 10.0).toInt() / 100.0
                MetricItem(label = "VOLTAGE", value = "$volts V")
                MetricItem(label = "CURRENT", value = "${telemetry.iBatMa} mA")
                MetricItem(label = "POWER STATE", value = "${telemetry.powerState}")
            }
        }
    }
}

@Composable
private fun LightControlPanelCard(
    telemetry: EclipsTelemetry,
    onToggleFrontLight: () -> Unit,
    onToggleRearLight: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = CardBackground),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Text(
                text = "LIGHT CONTROLS",
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = Color.Gray
            )

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(if (telemetry.frontLightOn) PrimaryCyan else Color.Gray)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = "Front Light (FL)",
                        fontSize = 16.sp,
                        color = Color.White,
                        fontWeight = FontWeight.Medium
                    )
                }
                Switch(
                    modifier = Modifier.safeContentPadding(),
                    checked = telemetry.frontLightOn,
                    onCheckedChange = { onToggleFrontLight() },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = PrimaryCyan,
                        checkedTrackColor = PrimaryCyan.copy(alpha = 0.3f)
                    )
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(if (telemetry.rearLightOn) DangerRed else Color.Gray)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = "Rear Light (RL)",
                        fontSize = 16.sp,
                        color = Color.White,
                        fontWeight = FontWeight.Medium
                    )
                }
                Switch(
                    modifier = Modifier.safeContentPadding(),
                    checked = telemetry.rearLightOn,
                    onCheckedChange = { onToggleRearLight() },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = DangerRed,
                        checkedTrackColor = DangerRed.copy(alpha = 0.3f)
                    )
                )
            }
        }
    }
}

@Composable
private fun TelemetryGridCard(telemetry: EclipsTelemetry) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = CardBackground),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Text(
                text = "SYSTEM TELEMETRY",
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = Color.Gray
            )

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                MetricItem(label = "SPEED", value = "${telemetry.speedKmH} km/h")
                MetricItem(
                    label = "FIRMWARE",
                    value = telemetry.firmwareVersion.ifEmpty { "0.1.2" })
                MetricItem(label = "DEVICE ID", value = telemetry.uid.ifEmpty { "cps_02" })
            }
        }
    }
}

@Composable
private fun MetricItem(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = label,
            fontSize = 10.sp,
            color = Color.Gray,
            fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = value,
            fontSize = 14.sp,
            color = Color.White,
            fontWeight = FontWeight.SemiBold
        )
    }
}
