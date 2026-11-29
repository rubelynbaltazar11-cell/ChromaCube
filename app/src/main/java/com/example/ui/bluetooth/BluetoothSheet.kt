package com.example.ui.bluetooth

import android.bluetooth.BluetoothAdapter
import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BatteryStd
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.filled.BluetoothConnected
import androidx.compose.material.icons.filled.BluetoothSearching
import androidx.compose.material.icons.filled.LinkOff
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.bluetooth.BleConnectionState
import com.example.bluetooth.BleCubeManager
import com.example.bluetooth.BleCubeUiState
import com.example.data.preferences.TimerSettings
import com.example.ui.components.RgbText
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonLime
import com.example.ui.theme.NeonRed

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BluetoothSheet(
    bleState: BleCubeUiState,
    settings: TimerSettings,
    rgbPhase: Float,
    onDismiss: () -> Unit,
    onRefreshEnv: () -> Unit,
    onToggleBluetoothEnabled: (Boolean) -> Unit,
    onToggleBluetoothAutoTimer: (Boolean) -> Unit,
    onStartScan: () -> Unit,
    onStopScan: () -> Unit,
    onConnectDevice: (String) -> Unit,
    onDisconnect: () -> Unit,
    onResetTurnCounter: () -> Unit,
) {
    BackHandler(onBack = onDismiss)
    val context = LocalContext.current

    LaunchedEffect(Unit) {
        onRefreshEnv()
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions(),
    ) {
        onRefreshEnv()
        if (BleCubeManager.hasRequiredPermissions(context)) {
            onStartScan()
        }
    }

    val enableBtLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult(),
    ) {
        onRefreshEnv()
    }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            contentPadding = PaddingValues(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = when (bleState.connectionState) {
                                BleConnectionState.CONNECTED -> Icons.Default.BluetoothConnected
                                BleConnectionState.SCANNING -> Icons.Default.BluetoothSearching
                                else -> Icons.Default.Bluetooth
                            },
                            contentDescription = null,
                            tint = when (bleState.connectionState) {
                                BleConnectionState.CONNECTED -> NeonLime
                                BleConnectionState.SCANNING -> NeonCyan
                                else -> MaterialTheme.colorScheme.primary
                            },
                            modifier = Modifier.size(24.dp),
                        )
                        Spacer(Modifier.width(8.dp))
                        RgbText(
                            text = "Bluetooth Smart Cube",
                            preset = settings.rgbPreset,
                            phase = rgbPhase,
                            style = MaterialTheme.typography.headlineSmall,
                        )
                    }
                    Switch(
                        checked = settings.bluetoothEnabled,
                        onCheckedChange = { enabled ->
                            onToggleBluetoothEnabled(enabled)
                            if (!enabled) onDisconnect()
                        },
                        modifier = Modifier.testTag("bluetooth_master_switch"),
                    )
                }
                Text(
                    text = "Pair BLE smart cubes (GAN, Giiker, MoYu, GoCube, QiYi) or BLE timers.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            item {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onToggleBluetoothAutoTimer(!settings.bluetoothAutoTimer) }
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                            Text(
                                text = "Auto-Start Timer on Cube Move",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                            )
                            Text(
                                text = "Start timing automatically when a connected BLE cube sends its first turn.",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Switch(
                            checked = settings.bluetoothAutoTimer,
                            onCheckedChange = onToggleBluetoothAutoTimer,
                            modifier = Modifier.testTag("bluetooth_auto_timer_switch"),
                        )
                    }
                }
            }

            if (!bleState.isBleSupported) {
                item {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = NeonRed.copy(alpha = 0.12f),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = "Bluetooth Low Energy hardware is unavailable on this device or emulator.",
                            style = MaterialTheme.typography.bodySmall,
                            color = NeonRed,
                            modifier = Modifier.padding(14.dp),
                        )
                    }
                }
            } else {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        if (!bleState.hasPermissions) {
                            Button(
                                onClick = {
                                    permissionLauncher.launch(BleCubeManager.requiredPermissions())
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("grant_bluetooth_permission_button"),
                            ) {
                                Text("Grant Bluetooth Permission")
                            }
                        } else if (!bleState.isBluetoothEnabled) {
                            Button(
                                onClick = {
                                    runCatching {
                                        enableBtLauncher.launch(Intent(BluetoothAdapter.ACTION_REQUEST_ENABLE))
                                    }
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("enable_bluetooth_button"),
                            ) {
                                Text("Turn On Bluetooth")
                            }
                        } else if (bleState.connectionState == BleConnectionState.SCANNING) {
                            OutlinedButton(
                                onClick = onStopScan,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("stop_ble_scan_button"),
                            ) {
                                Text("Stop Scanning")
                            }
                        } else {
                            Button(
                                enabled = settings.bluetoothEnabled,
                                onClick = onStartScan,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("start_ble_scan_button"),
                            ) {
                                Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("Scan for Cubes & Timers")
                            }
                        }
                    }

                    if (bleState.connectionState == BleConnectionState.SCANNING) {
                        Spacer(Modifier.height(8.dp))
                        LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                    }

                    bleState.statusMessage?.let { msg ->
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = msg,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                if (bleState.connectionState == BleConnectionState.CONNECTED && bleState.connectedDeviceName != null) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = NeonLime.copy(alpha = 0.12f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, NeonLime.copy(alpha = 0.55f), RoundedCornerShape(16.dp)),
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = bleState.connectedDeviceName,
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                        )
                                        Text(
                                            text = "Connected • ${bleState.connectedDeviceAddress ?: ""}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                    OutlinedButton(
                                        onClick = onDisconnect,
                                        modifier = Modifier.testTag("disconnect_ble_button"),
                                    ) {
                                        Icon(Icons.Default.LinkOff, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Disconnect")
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = "Events/Turns: ${bleState.turnCount}",
                                        style = MaterialTheme.typography.labelLarge.copy(fontFamily = JetBrainsMonoFamily),
                                        color = NeonCyan,
                                    )
                                    bleState.batteryPercent?.let { bat ->
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(
                                                Icons.Default.BatteryStd,
                                                contentDescription = null,
                                                tint = NeonLime,
                                                modifier = Modifier.size(15.dp),
                                            )
                                            Text(
                                                text = "$bat%",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = NeonLime,
                                            )
                                        }
                                    }
                                    bleState.rssi?.let { rssi ->
                                        Text(
                                            text = "${rssi} dBm",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }

                                if (bleState.packetLog.isNotEmpty()) {
                                    HorizontalDivider()
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Text(
                                            text = "Recent Telemetry",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                        Text(
                                            text = "Reset count",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = NeonCyan,
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(6.dp))
                                                .clickable(onClick = onResetTurnCounter)
                                                .padding(horizontal = 6.dp, vertical = 2.dp),
                                        )
                                    }
                                    bleState.packetLog.take(4).forEach { pkt ->
                                        Text(
                                            text = pkt,
                                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                if (bleState.discoveredDevices.isNotEmpty()) {
                    item {
                        Text(
                            text = "Nearby BLE Devices (${bleState.discoveredDevices.size})",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                    items(bleState.discoveredDevices, key = { it.address }) { dev ->
                        val isConnected = dev.address == bleState.connectedDeviceAddress &&
                            bleState.connectionState == BleConnectionState.CONNECTED
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .border(
                                    1.dp,
                                    if (dev.isSmartCubeHint) NeonCyan.copy(alpha = 0.5f) else MaterialTheme.colorScheme.outline,
                                    RoundedCornerShape(14.dp),
                                )
                                .clickable(enabled = !isConnected) { onConnectDevice(dev.address) }
                                .testTag("ble_device_${dev.address}"),
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            text = dev.name,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.SemiBold,
                                        )
                                        if (dev.isSmartCubeHint) {
                                            Spacer(Modifier.width(6.dp))
                                            Surface(
                                                shape = RoundedCornerShape(6.dp),
                                                color = NeonCyan.copy(alpha = 0.16f),
                                            ) {
                                                Text(
                                                    text = "Smart Cube",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = NeonCyan,
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                                )
                                            }
                                        }
                                    }
                                    Text(
                                        text = "${dev.address} • ${dev.rssi} dBm",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                Text(
                                    text = if (isConnected) "Connected" else "Connect",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isConnected) NeonLime else MaterialTheme.colorScheme.primary,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
