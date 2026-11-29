package com.example.bluetooth

import android.Manifest
import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothGatt
import android.bluetooth.BluetoothGattCallback
import android.bluetooth.BluetoothGattCharacteristic
import android.bluetooth.BluetoothGattDescriptor
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothProfile
import android.bluetooth.le.BluetoothLeScanner
import android.bluetooth.le.ScanCallback
import android.bluetooth.le.ScanResult
import android.bluetooth.le.ScanSettings
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.ArrayDeque
import java.util.UUID

enum class BleConnectionState(val label: String) {
    DISCONNECTED("Disconnected"),
    SCANNING("Scanning..."),
    CONNECTING("Connecting..."),
    CONNECTED("Connected"),
    ERROR("Error"),
}

data class BleDiscoveredDevice(
    val address: String,
    val name: String,
    val rssi: Int,
    val isSmartCubeHint: Boolean,
)

data class BleCubeUiState(
    val isBleSupported: Boolean = false,
    val isBluetoothEnabled: Boolean = false,
    val hasPermissions: Boolean = false,
    val connectionState: BleConnectionState = BleConnectionState.DISCONNECTED,
    val discoveredDevices: List<BleDiscoveredDevice> = emptyList(),
    val connectedDeviceName: String? = null,
    val connectedDeviceAddress: String? = null,
    val rssi: Int? = null,
    val batteryPercent: Int? = null,
    val turnCount: Int = 0,
    val lastEventSummary: String? = null,
    val packetLog: List<String> = emptyList(),
    val statusMessage: String? = null,
)

class BleCubeManager(
    private val context: Context,
    private val onSmartCubeActivity: (decodedMove: String?) -> Unit = {},
) {
    companion object {
        private const val SCAN_TIMEOUT_MS = 12_000L
        private val BATTERY_SERVICE_UUID = UUID.fromString("0000180f-0000-1000-8000-00805f9b34fb")
        private val BATTERY_LEVEL_CHAR_UUID = UUID.fromString("00002a19-0000-1000-8000-00805f9b34fb")
        private val CCCD_UUID = UUID.fromString("00002902-0000-1000-8000-00805f9b34fb")

        private val SMART_CUBE_HINTS = listOf(
            "gan", "giiker", "moyu", "qiyi", "gocube", "rubik", "cube", "monster", "weilong", "stackmat", "timer",
        )

        fun requiredPermissions(): Array<String> = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            arrayOf(
                Manifest.permission.BLUETOOTH_SCAN,
                Manifest.permission.BLUETOOTH_CONNECT,
            )
        } else {
            arrayOf(Manifest.permission.ACCESS_FINE_LOCATION)
        }

        fun hasRequiredPermissions(context: Context): Boolean =
            requiredPermissions().all { perm ->
                ContextCompat.checkSelfPermission(context, perm) == PackageManager.PERMISSION_GRANTED
            }
    }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val bluetoothManager: BluetoothManager? =
        context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
    private val bluetoothAdapter: BluetoothAdapter?
        get() = bluetoothManager?.adapter

    private val _state = MutableStateFlow(BleCubeUiState())
    val state: StateFlow<BleCubeUiState> = _state.asStateFlow()

    private val foundByAddress = LinkedHashMap<String, BleDiscoveredDevice>()
    private val deviceByAddress = LinkedHashMap<String, BluetoothDevice>()
    private var activeScanner: BluetoothLeScanner? = null
    private var scanTimeoutJob: Job? = null
    private var activeGatt: BluetoothGatt? = null
    private val pendingCccdWrites = ArrayDeque<BluetoothGattCharacteristic>()
    private var pendingBatteryChar: BluetoothGattCharacteristic? = null

    init {
        refreshEnvironmentState()
    }

    fun refreshEnvironmentState() {
        val bleSupported = context.packageManager.hasSystemFeature(PackageManager.FEATURE_BLUETOOTH_LE)
        val enabled = bluetoothAdapter?.isEnabled == true
        val perms = hasRequiredPermissions(context)
        _state.update {
            it.copy(
                isBleSupported = bleSupported,
                isBluetoothEnabled = enabled,
                hasPermissions = perms,
            )
        }
    }

    @SuppressLint("MissingPermission")
    fun startScan() {
        refreshEnvironmentState()
        val adapter = bluetoothAdapter
        if (!context.packageManager.hasSystemFeature(PackageManager.FEATURE_BLUETOOTH_LE) || adapter == null) {
            _state.update {
                it.copy(
                    connectionState = BleConnectionState.ERROR,
                    statusMessage = "Bluetooth LE hardware unavailable on this device.",
                )
            }
            return
        }
        if (!hasRequiredPermissions(context)) {
            _state.update {
                it.copy(
                    connectionState = BleConnectionState.ERROR,
                    statusMessage = "Grant Nearby Devices permission to scan for smart cubes.",
                )
            }
            return
        }
        if (!adapter.isEnabled) {
            _state.update {
                it.copy(
                    connectionState = BleConnectionState.ERROR,
                    statusMessage = "Turn on Bluetooth first to scan for devices.",
                )
            }
            return
        }

        stopScanInternal(keepState = true)
        foundByAddress.clear()
        deviceByAddress.clear()

        val scanner = adapter.bluetoothLeScanner
        if (scanner == null) {
            _state.update {
                it.copy(
                    connectionState = BleConnectionState.ERROR,
                    statusMessage = "BLE scanner unavailable while Bluetooth is turning on.",
                )
            }
            return
        }

        activeScanner = scanner
        _state.update {
            it.copy(
                connectionState = BleConnectionState.SCANNING,
                discoveredDevices = emptyList(),
                statusMessage = "Scanning for GAN, Giiker, MoYu, GoCube & BLE timers...",
            )
        }

        try {
            val scanSettings = ScanSettings.Builder()
                .setScanMode(ScanSettings.SCAN_MODE_LOW_LATENCY)
                .build()
            scanner.startScan(null, scanSettings, scanCallback)
            scanTimeoutJob?.cancel()
            scanTimeoutJob = scope.launch {
                delay(SCAN_TIMEOUT_MS)
                stopScanInternal(keepState = false)
            }
        } catch (se: SecurityException) {
            _state.update {
                it.copy(
                    connectionState = BleConnectionState.ERROR,
                    statusMessage = se.localizedMessage ?: "Bluetooth permission denied",
                )
            }
        }
    }

    fun stopScan() {
        stopScanInternal(keepState = false)
    }

    @SuppressLint("MissingPermission")
    private fun stopScanInternal(keepState: Boolean) {
        scanTimeoutJob?.cancel()
        scanTimeoutJob = null
        val scanner = activeScanner
        activeScanner = null
        if (scanner != null && hasRequiredPermissions(context)) {
            runCatching { scanner.stopScan(scanCallback) }
        }
        if (!keepState && _state.value.connectionState == BleConnectionState.SCANNING) {
            val nextConn = if (activeGatt != null) {
                BleConnectionState.CONNECTED
            } else {
                BleConnectionState.DISCONNECTED
            }
            val foundCount = foundByAddress.size
            _state.update {
                it.copy(
                    connectionState = nextConn,
                    statusMessage = if (foundCount == 0) {
                        "No BLE cubes found nearby. Make sure your cube is awake and Bluetooth is enabled."
                    } else {
                        "Found $foundCount BLE device${if (foundCount == 1) "" else "s"}."
                    },
                )
            }
        }
    }

    @SuppressLint("MissingPermission")
    fun connectToDevice(address: String) {
        if (!hasRequiredPermissions(context)) {
            _state.update {
                it.copy(
                    connectionState = BleConnectionState.ERROR,
                    statusMessage = "Bluetooth connect permission required.",
                )
            }
            return
        }
        val device = deviceByAddress[address] ?: runCatching {
            bluetoothAdapter?.getRemoteDevice(address)
        }.getOrNull()
        if (device == null) {
            _state.update {
                it.copy(
                    connectionState = BleConnectionState.ERROR,
                    statusMessage = "Selected device is no longer available.",
                )
            }
            return
        }

        stopScanInternal(keepState = true)
        disconnectInternal(updateUi = false)

        val label = foundByAddress[address]?.name ?: runCatching { device.name }.getOrNull() ?: address
        _state.update {
            it.copy(
                connectionState = BleConnectionState.CONNECTING,
                connectedDeviceName = label,
                connectedDeviceAddress = address,
                turnCount = 0,
                batteryPercent = null,
                lastEventSummary = null,
                packetLog = emptyList(),
                statusMessage = "Connecting to $label...",
            )
        }

        try {
            activeGatt = device.connectGatt(
                context,
                false,
                gattCallback,
                BluetoothDevice.TRANSPORT_LE,
            )
        } catch (se: SecurityException) {
            _state.update {
                it.copy(
                    connectionState = BleConnectionState.ERROR,
                    statusMessage = se.localizedMessage ?: "Bluetooth connect permission denied",
                )
            }
        }
    }

    fun disconnect() {
        stopScanInternal(keepState = true)
        disconnectInternal(updateUi = true)
    }

    @SuppressLint("MissingPermission")
    private fun disconnectInternal(updateUi: Boolean) {
        pendingCccdWrites.clear()
        pendingBatteryChar = null
        val gatt = activeGatt
        activeGatt = null
        if (gatt != null) {
            runCatching {
                if (hasRequiredPermissions(context)) {
                    gatt.disconnect()
                }
            }
            runCatching { gatt.close() }
        }
        if (updateUi) {
            _state.update {
                it.copy(
                    connectionState = BleConnectionState.DISCONNECTED,
                    connectedDeviceName = null,
                    connectedDeviceAddress = null,
                    rssi = null,
                    batteryPercent = null,
                    statusMessage = "Disconnected from Bluetooth cube.",
                )
            }
        }
    }

    fun resetTurnCounter() {
        _state.update { it.copy(turnCount = 0, lastEventSummary = null) }
    }

    fun release() {
        stopScanInternal(keepState = true)
        disconnectInternal(updateUi = false)
        scope.cancel()
    }

    private val scanCallback = object : ScanCallback() {
        @SuppressLint("MissingPermission")
        override fun onScanResult(callbackType: Int, result: ScanResult) {
            val device = result.device ?: return
            val address = device.address ?: return
            val advName = result.scanRecord?.deviceName
            val deviceName = if (hasRequiredPermissions(context)) {
                runCatching { device.name }.getOrNull()
            } else {
                null
            }
            val displayName = advName?.takeIf { it.isNotBlank() }
                ?: deviceName?.takeIf { it.isNotBlank() }
                ?: "BLE Device (${address.takeLast(5)})"

            val lower = displayName.lowercase()
            val isCubeHint = SMART_CUBE_HINTS.any { lower.contains(it) }
            // Keep named devices or smart-cube matches to avoid anonymous beacon clutter
            if (advName.isNullOrBlank() && deviceName.isNullOrBlank() && !isCubeHint) return

            deviceByAddress[address] = device
            foundByAddress[address] = BleDiscoveredDevice(
                address = address,
                name = displayName,
                rssi = result.rssi,
                isSmartCubeHint = isCubeHint,
            )

            val sorted = foundByAddress.values
                .sortedWith(
                    compareByDescending<BleDiscoveredDevice> { it.isSmartCubeHint }
                        .thenByDescending { it.rssi }
                )
            _state.update { it.copy(discoveredDevices = sorted) }
        }

        override fun onScanFailed(errorCode: Int) {
            activeScanner = null
            scanTimeoutJob?.cancel()
            _state.update {
                it.copy(
                    connectionState = BleConnectionState.ERROR,
                    statusMessage = "BLE scan failed (code $errorCode).",
                )
            }
        }
    }

    private val gattCallback = object : BluetoothGattCallback() {
        @SuppressLint("MissingPermission")
        override fun onConnectionStateChange(gatt: BluetoothGatt, status: Int, newState: Int) {
            scope.launch {
                if (newState == BluetoothProfile.STATE_CONNECTED && status == BluetoothGatt.GATT_SUCCESS) {
                    _state.update {
                        it.copy(
                            connectionState = BleConnectionState.CONNECTED,
                            statusMessage = "Connected! Discovering cube services...",
                        )
                    }
                    if (hasRequiredPermissions(context)) {
                        runCatching { gatt.readRemoteRssi() }
                        runCatching { gatt.discoverServices() }
                    }
                } else {
                    val failed = status != BluetoothGatt.GATT_SUCCESS
                    disconnectInternal(updateUi = false)
                    _state.update {
                        it.copy(
                            connectionState = if (failed) BleConnectionState.ERROR else BleConnectionState.DISCONNECTED,
                            connectedDeviceName = null,
                            connectedDeviceAddress = null,
                            rssi = null,
                            batteryPercent = null,
                            statusMessage = if (failed) {
                                "Bluetooth connection dropped (GATT $status)."
                            } else {
                                "Disconnected."
                            },
                        )
                    }
                }
            }
        }

        @SuppressLint("MissingPermission")
        override fun onServicesDiscovered(gatt: BluetoothGatt, status: Int) {
            if (status != BluetoothGatt.GATT_SUCCESS || !hasRequiredPermissions(context)) return

            pendingCccdWrites.clear()
            pendingBatteryChar = null

            gatt.services.forEach { service ->
                service.characteristics.forEach { ch ->
                    if (service.uuid == BATTERY_SERVICE_UUID && ch.uuid == BATTERY_LEVEL_CHAR_UUID) {
                        pendingBatteryChar = ch
                    }
                    val props = ch.properties
                    val canNotify = (props and BluetoothGattCharacteristic.PROPERTY_NOTIFY) != 0 ||
                        (props and BluetoothGattCharacteristic.PROPERTY_INDICATE) != 0
                    if (canNotify && ch.getDescriptor(CCCD_UUID) != null) {
                        pendingCccdWrites.add(ch)
                    }
                }
            }

            val totalChars = pendingCccdWrites.size
            scope.launch {
                _state.update {
                    it.copy(
                        statusMessage = "Ready (${gatt.services.size} GATT services, $totalChars live channels)",
                    )
                }
            }
            processNextGattAction(gatt)
        }

        override fun onDescriptorWrite(
            gatt: BluetoothGatt,
            descriptor: BluetoothGattDescriptor,
            status: Int,
        ) {
            processNextGattAction(gatt)
        }

        @Deprecated("Deprecated in API 33")
        override fun onCharacteristicRead(
            gatt: BluetoothGatt,
            characteristic: BluetoothGattCharacteristic,
            status: Int,
        ) {
            if (status == BluetoothGatt.GATT_SUCCESS) {
                @Suppress("DEPRECATION")
                handleBatteryIfPresent(characteristic, characteristic.value)
            }
            processNextGattAction(gatt)
        }

        override fun onCharacteristicRead(
            gatt: BluetoothGatt,
            characteristic: BluetoothGattCharacteristic,
            value: ByteArray,
            status: Int,
        ) {
            if (status == BluetoothGatt.GATT_SUCCESS) {
                handleBatteryIfPresent(characteristic, value)
            }
            processNextGattAction(gatt)
        }

        @Deprecated("Deprecated in API 33")
        override fun onCharacteristicChanged(
            gatt: BluetoothGatt,
            characteristic: BluetoothGattCharacteristic,
        ) {
            @Suppress("DEPRECATION")
            val bytes = characteristic.value ?: return
            handleIncomingPacket(characteristic, bytes)
        }

        override fun onCharacteristicChanged(
            gatt: BluetoothGatt,
            characteristic: BluetoothGattCharacteristic,
            value: ByteArray,
        ) {
            handleIncomingPacket(characteristic, value)
        }

        override fun onReadRemoteRssi(gatt: BluetoothGatt, rssi: Int, status: Int) {
            if (status == BluetoothGatt.GATT_SUCCESS) {
                scope.launch { _state.update { it.copy(rssi = rssi) } }
            }
        }
    }

    @SuppressLint("MissingPermission")
    private fun processNextGattAction(gatt: BluetoothGatt) {
        if (!hasRequiredPermissions(context)) return
        val nextNotify = pendingCccdWrites.pollFirst()
        if (nextNotify != null) {
            runCatching {
                gatt.setCharacteristicNotification(nextNotify, true)
                val desc = nextNotify.getDescriptor(CCCD_UUID) ?: return@runCatching
                val value = if ((nextNotify.properties and BluetoothGattCharacteristic.PROPERTY_INDICATE) != 0) {
                    BluetoothGattDescriptor.ENABLE_INDICATION_VALUE
                } else {
                    BluetoothGattDescriptor.ENABLE_NOTIFICATION_VALUE
                }
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    gatt.writeDescriptor(desc, value)
                } else {
                    @Suppress("DEPRECATION")
                    desc.value = value
                    @Suppress("DEPRECATION")
                    gatt.writeDescriptor(desc)
                }
            }
            return
        }

        val battery = pendingBatteryChar
        if (battery != null) {
            pendingBatteryChar = null
            runCatching { gatt.readCharacteristic(battery) }
        }
    }

    private fun handleBatteryIfPresent(characteristic: BluetoothGattCharacteristic, bytes: ByteArray?) {
        if (characteristic.uuid == BATTERY_LEVEL_CHAR_UUID && bytes != null && bytes.isNotEmpty()) {
            val pct = (bytes[0].toInt() and 0xFF).coerceIn(0, 100)
            scope.launch {
                _state.update { it.copy(batteryPercent = pct) }
            }
        }
    }

    private fun handleIncomingPacket(characteristic: BluetoothGattCharacteristic, bytes: ByteArray) {
        if (characteristic.uuid == BATTERY_LEVEL_CHAR_UUID) {
            handleBatteryIfPresent(characteristic, bytes)
            return
        }
        val decodedMove = tryDecodeSmartCubeMove(bytes)
        val hexPreview = bytes.take(10).joinToString(" ") { b ->
            "%02X".format(b.toInt() and 0xFF)
        }
        val summary = buildString {
            if (decodedMove != null) append("[$decodedMove] ")
            append("${characteristic.uuid.toString().take(4)}: $hexPreview")
        }
        scope.launch {
            _state.update { current ->
                current.copy(
                    turnCount = current.turnCount + 1,
                    lastEventSummary = summary,
                    packetLog = (listOf(summary) + current.packetLog).take(8),
                )
            }
            onSmartCubeActivity(decodedMove)
        }
    }

    private fun tryDecodeSmartCubeMove(bytes: ByteArray): String? {
        // GoCube / Rubik's Connected unencrypted move packet: [0x2A, len, 0x01, moveByte, ..., 0x0D, 0x0A]
        if (bytes.size >= 6 && (bytes[0].toInt() and 0xFF) == 0x2A && (bytes[2].toInt() and 0xFF) == 0x01) {
            val code = bytes[3].toInt() and 0xFF
            val faces = arrayOf("B", "F", "U", "D", "R", "L")
            val faceIdx = code / 2
            if (faceIdx in faces.indices) {
                val cw = (code % 2) == 0
                return if (cw) faces[faceIdx] else "${faces[faceIdx]}'"
            }
        }
        // Giiker i3/i3s 20-byte state packet: byte 16 contains most recent move (high nibble = face 1..6, low nibble = dir)
        if (bytes.size == 20 && (bytes[18].toInt() and 0xFF) == 0xA7) {
            val moveByte = bytes[16].toInt() and 0xFF
            val faceIdx = (moveByte ushr 4) and 0x0F
            val dir = moveByte and 0x0F
            val face = when (faceIdx) {
                1 -> "B"
                2 -> "D"
                3 -> "L"
                4 -> "U"
                5 -> "R"
                6 -> "F"
                else -> null
            } ?: return null
            return when (dir) {
                1 -> face
                3 -> "$face'"
                2, 9 -> "${face}2"
                else -> face
            }
        }
        return null
    }
}
