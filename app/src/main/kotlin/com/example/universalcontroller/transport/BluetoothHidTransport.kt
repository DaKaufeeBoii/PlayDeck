package com.example.universalcontroller.transport

import android.Manifest
import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothHidDevice
import android.bluetooth.BluetoothHidDeviceAppSdpSettings
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothProfile
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import android.util.Log
import androidx.core.content.ContextCompat
import com.example.universalcontroller.hid.HidDescriptors
import com.example.universalcontroller.hid.HidReportEncoder
import com.example.universalcontroller.model.ControllerProfile
import com.example.universalcontroller.model.ControllerState
import com.example.universalcontroller.model.KeyboardPreset
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.concurrent.Executors

class BluetoothHidTransport(
    private val context: Context,
    private val scope: CoroutineScope
) : IControllerTransport {

    override val mode: TransportMode = TransportMode.BLUETOOTH_HID

    private val _isConnected = MutableStateFlow(false)
    override val isConnected: StateFlow<Boolean> = _isConnected.asStateFlow()

    private val _latencyMs = MutableStateFlow(8)
    override val latencyMs: StateFlow<Int> = _latencyMs.asStateFlow()

    private val _statusMessage = MutableStateFlow("Bluetooth HID Ready")
    override val statusMessage: StateFlow<String> = _statusMessage.asStateFlow()

    private val _bondedDevices = MutableStateFlow<List<BluetoothDevice>>(emptyList())
    val bondedDevices: StateFlow<List<BluetoothDevice>> = _bondedDevices.asStateFlow()

    private val _connectedDevice = MutableStateFlow<BluetoothDevice?>(null)
    val connectedDevice: StateFlow<BluetoothDevice?> = _connectedDevice.asStateFlow()

    private val _isSdpRegistered = MutableStateFlow(false)
    val isSdpRegistered: StateFlow<Boolean> = _isSdpRegistered.asStateFlow()

    private val _isBluetoothEnabled = MutableStateFlow(false)
    val isBluetoothEnabled: StateFlow<Boolean> = _isBluetoothEnabled.asStateFlow()

    private val _hasBluetoothPermission = MutableStateFlow(checkBluetoothPermission())
    val hasBluetoothPermission: StateFlow<Boolean> = _hasBluetoothPermission.asStateFlow()

    private val _keyboardMode = MutableStateFlow(false)
    val keyboardMode: StateFlow<Boolean> = _keyboardMode.asStateFlow()

    @Volatile
    var keyboardPreset: KeyboardPreset = KeyboardPreset.DEFAULT_WASD

    @SuppressLint("MissingPermission")
    fun setKeyboardMode(enabled: Boolean) {
        if (_keyboardMode.value == enabled) return
        _keyboardMode.value = enabled
        lastReportSent = null
        val hid = bluetoothHidDevice
        if (hid != null && isAppRegistered) {
            try {
                hid.unregisterApp()
            } catch (_: Exception) {}
            isAppRegistered = false
            _isSdpRegistered.value = false
            registerHidApp()
        }
    }

    private var bluetoothHidDevice: BluetoothHidDevice? = null
    private val executor = Executors.newSingleThreadExecutor()
    private var isAppRegistered = false
    private var isReceiverRegistered = false
    private var preferredAutoConnectAddress: String? = null
    private var onDeviceConnectedCallback: ((String) -> Unit)? = null

    @Volatile private var latestState: ControllerState = ControllerState()
    @Volatile private var latestProfile: ControllerProfile = ControllerProfile.XBOX
    @Volatile private var lastReportSent: ByteArray? = null
    @Volatile private var lastSendTimeMs: Long = 0L

    private val bluetoothManager by lazy {
        context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
    }
    val adapter: BluetoothAdapter? get() = bluetoothManager?.adapter

    private val bluetoothReceiver = object : BroadcastReceiver() {
        @SuppressLint("MissingPermission")
        override fun onReceive(ctx: Context?, intent: Intent?) {
            when (intent?.action) {
                BluetoothAdapter.ACTION_STATE_CHANGED -> {
                    val state = intent.getIntExtra(BluetoothAdapter.EXTRA_STATE, BluetoothAdapter.ERROR)
                    val enabled = state == BluetoothAdapter.STATE_ON
                    _isBluetoothEnabled.value = enabled
                    if (enabled) {
                        _statusMessage.value = "Bluetooth enabled. Starting Gamepad HID..."
                        start()
                    } else if (state == BluetoothAdapter.STATE_OFF) {
                        _isConnected.value = false
                        _connectedDevice.value = null
                        _isSdpRegistered.value = false
                        isAppRegistered = false
                        _statusMessage.value = "Bluetooth is turned off"
                    }
                }
                BluetoothDevice.ACTION_BOND_STATE_CHANGED -> {
                    val bondState = intent.getIntExtra(BluetoothDevice.EXTRA_BOND_STATE, BluetoothDevice.BOND_NONE)
                    val device = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE, BluetoothDevice::class.java)
                    } else {
                        @Suppress("DEPRECATION")
                        intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE)
                    }
                    if (bondState == BluetoothDevice.BOND_BONDED) {
                        refreshBondedDevices()
                        if (device != null && !_isConnected.value && isAppRegistered) {
                            _statusMessage.value = "Paired with ${device.name ?: device.address}! Connecting..."
                            connectToDevice(device)
                        }
                    } else if (bondState == BluetoothDevice.BOND_NONE) {
                        refreshBondedDevices()
                    }
                }
            }
        }
    }

    private fun checkBluetoothPermission(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            ContextCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH_CONNECT) ==
                PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun setAutoConnectConfig(lastAddress: String?, onConnected: (String) -> Unit) {
        preferredAutoConnectAddress = lastAddress
        onDeviceConnectedCallback = onConnected
    }

    private fun ensureReceiverRegistered() {
        if (isReceiverRegistered) return
        val filter = IntentFilter().apply {
            addAction(BluetoothAdapter.ACTION_STATE_CHANGED)
            addAction(BluetoothDevice.ACTION_BOND_STATE_CHANGED)
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            context.registerReceiver(bluetoothReceiver, filter, Context.RECEIVER_EXPORTED)
        } else {
            context.registerReceiver(bluetoothReceiver, filter)
        }
        isReceiverRegistered = true
    }

    private val serviceListener = object : BluetoothProfile.ServiceListener {
        override fun onServiceConnected(profile: Int, proxy: BluetoothProfile) {
            if (profile == BluetoothProfile.HID_DEVICE) {
                bluetoothHidDevice = proxy as BluetoothHidDevice
                _statusMessage.value = "HID Service Ready. Registering Gamepad Profile..."
                registerHidApp()
                refreshBondedDevices()
            }
        }

        override fun onServiceDisconnected(profile: Int) {
            if (profile == BluetoothProfile.HID_DEVICE) {
                bluetoothHidDevice = null
                isAppRegistered = false
                _isSdpRegistered.value = false
                _isConnected.value = false
                _connectedDevice.value = null
                _statusMessage.value = "Bluetooth HID Service disconnected"
            }
        }
    }

    private val hidCallback = object : BluetoothHidDevice.Callback() {
        override fun onAppStatusChanged(pluggedDevice: BluetoothDevice?, registered: Boolean) {
            isAppRegistered = registered
            _isSdpRegistered.value = registered
            Log.d(TAG, "HID App registered: $registered")
            if (registered) {
                _statusMessage.value = "Gamepad SDP Registered! Ready to connect."
                refreshBondedDevices()
                val targetAddr = preferredAutoConnectAddress
                if (!_isConnected.value && !targetAddr.isNullOrBlank()) {
                    val match = _bondedDevices.value.firstOrNull { it.address == targetAddr }
                    if (match != null) {
                        connectToDevice(match)
                    }
                }
            } else {
                _statusMessage.value = "Failed to register HID profile (OEM restriction or BT busy)"
            }
        }

        @SuppressLint("MissingPermission")
        override fun onConnectionStateChanged(device: BluetoothDevice?, state: Int) {
            Log.d(TAG, "HID Connection state: $state for device: ${device?.name ?: device?.address}")
            when (state) {
                BluetoothProfile.STATE_CONNECTED -> {
                    _connectedDevice.value = device
                    _isConnected.value = true
                    _statusMessage.value = "Connected as Gamepad to ${device?.name ?: device?.address}"
                    device?.address?.let { addr ->
                        preferredAutoConnectAddress = addr
                        onDeviceConnectedCallback?.invoke(addr)
                    }
                    // Send initial state immediately so host has initial report
                    val useKb = _keyboardMode.value
                    val rptId = if (useKb) HidReportEncoder.REPORT_ID_KEYBOARD else HidReportEncoder.REPORT_ID_GAMEPAD
                    val initialReport = if (useKb) {
                        HidReportEncoder.encodeKeyboardReport(latestState, keyboardPreset)
                    } else {
                        HidReportEncoder.encodeUniversalReport(latestState, latestProfile)
                    }
                    try {
                        bluetoothHidDevice?.sendReport(device, rptId, initialReport)
                    } catch (_: Exception) {}
                }
                BluetoothProfile.STATE_DISCONNECTED -> {
                    _connectedDevice.value = null
                    _isConnected.value = false
                    _statusMessage.value = "Disconnected from host"
                }
                BluetoothProfile.STATE_CONNECTING -> {
                    _statusMessage.value = "Connecting HID to ${device?.name ?: device?.address}..."
                }
                BluetoothProfile.STATE_DISCONNECTING -> {
                    _statusMessage.value = "Disconnecting..."
                }
            }
        }

        @SuppressLint("MissingPermission")
        override fun onGetReport(device: BluetoothDevice?, type: Byte, id: Byte, bufferSize: Int) {
            Log.d(TAG, "onGetReport: type=$type, id=$id, bufferSize=$bufferSize")
            if (device == null) return
            // Windows queries initial input report upon connection. We MUST reply or Windows drops connection!
            if (type == BluetoothHidDevice.REPORT_TYPE_INPUT) {
                when (id.toInt()) {
                    HidReportEncoder.REPORT_ID_KEYBOARD -> {
                        val kbReport = HidReportEncoder.encodeKeyboardReport(latestState, keyboardPreset)
                        bluetoothHidDevice?.replyReport(device, type, HidReportEncoder.REPORT_ID_KEYBOARD.toByte(), kbReport)
                    }
                    HidReportEncoder.REPORT_ID_GAMEPAD, 0 -> {
                        val report = HidReportEncoder.encodeUniversalReport(latestState, latestProfile)
                        bluetoothHidDevice?.replyReport(device, type, HidReportEncoder.REPORT_ID_GAMEPAD.toByte(), report)
                    }
                    else -> bluetoothHidDevice?.reportError(device, BluetoothHidDevice.ERROR_RSP_INVALID_RPT_ID)
                }
            } else {
                bluetoothHidDevice?.reportError(device, BluetoothHidDevice.ERROR_RSP_INVALID_RPT_ID)
            }
        }

        @SuppressLint("MissingPermission")
        override fun onSetReport(device: BluetoothDevice?, type: Byte, id: Byte, data: ByteArray?) {
            Log.d(TAG, "onSetReport: type=$type, id=$id, dataSize=${data?.size}")
            if (device == null) return
            // Acknowledge output/feature reports from host (rumble, LEDs, etc.)
            bluetoothHidDevice?.reportError(device, BluetoothHidDevice.ERROR_RSP_SUCCESS)
        }

        @SuppressLint("MissingPermission")
        override fun onSetProtocol(device: BluetoothDevice?, protocol: Byte) {
            Log.d(TAG, "onSetProtocol: protocol=$protocol")
        }

        override fun onInterruptData(device: BluetoothDevice?, reportId: Byte, data: ByteArray?) {
            Log.d(TAG, "onInterruptData: reportId=$reportId, len=${data?.size}")
        }

        override fun onVirtualCableUnplug(device: BluetoothDevice?) {
            Log.d(TAG, "onVirtualCableUnplug from ${device?.address}")
            _connectedDevice.value = null
            _isConnected.value = false
            _statusMessage.value = "Host closed Bluetooth connection"
        }
    }

    @SuppressLint("MissingPermission")
    fun refreshBondedDevices() {
        try {
            val devices = adapter?.bondedDevices?.toList() ?: emptyList()
            _bondedDevices.value = devices
        } catch (_: SecurityException) {}
    }

    @SuppressLint("MissingPermission")
    fun connectToDevice(device: BluetoothDevice) {
        val hid = bluetoothHidDevice
        if (hid == null) {
            _statusMessage.value = "HID service not initialized. Tap Start first."
            start()
            return
        }
        _statusMessage.value = "Connecting Gamepad to ${device.name ?: device.address}..."
        try {
            val success = hid.connect(device)
            if (!success) {
                _statusMessage.value = "Could not initiate connection to ${device.name ?: device.address}"
            }
        } catch (e: Exception) {
            _statusMessage.value = "Connect error: ${e.message}"
        }
    }

    @SuppressLint("MissingPermission")
    fun disconnectDevice() {
        val hid = bluetoothHidDevice ?: return
        val device = _connectedDevice.value ?: return
        try {
            hid.disconnect(device)
        } catch (_: Exception) {}
        _isConnected.value = false
        _connectedDevice.value = null
    }

    fun makeDiscoverable() {
        start() // Ensure Bluetooth HID service is registered BEFORE PC discovers phone!
        try {
            val intent = Intent(BluetoothAdapter.ACTION_REQUEST_DISCOVERABLE).apply {
                putExtra(BluetoothAdapter.EXTRA_DISCOVERABLE_DURATION, 300)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            _statusMessage.value = "Phone is discoverable for 300s. Scan on PC now!"
        } catch (e: Exception) {
            _statusMessage.value = "Could not request discoverability: ${e.message}"
        }
    }

    fun openBluetoothSettings() {
        try {
            val intent = Intent(Settings.ACTION_BLUETOOTH_SETTINGS).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        } catch (e: Exception) {
            Log.e(TAG, "Cannot open Bluetooth settings: ${e.message}")
        }
    }

    @SuppressLint("MissingPermission")
    fun requestEnableBluetooth() {
        try {
            val intent = Intent(BluetoothAdapter.ACTION_REQUEST_ENABLE).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        } catch (e: Exception) {
            openBluetoothSettings()
        }
    }

    override fun setRumbleCallback(callback: (largeMotor: Int, smallMotor: Int) -> Unit) {
        // Bluetooth HID Output Report handler
    }

    @SuppressLint("MissingPermission")
    override fun start() {
        val hasPerm = checkBluetoothPermission()
        _hasBluetoothPermission.value = hasPerm
        if (!hasPerm) {
            _statusMessage.value = "Bluetooth permission missing. Please grant Bluetooth permissions."
            return
        }

        ensureReceiverRegistered()

        val a = adapter
        val enabled = a != null && a.isEnabled
        _isBluetoothEnabled.value = enabled
        if (!enabled) {
            _statusMessage.value = "Bluetooth is disabled. Tap 'Turn On Bluetooth' below."
            return
        }

        refreshBondedDevices()

        if (bluetoothHidDevice != null && isAppRegistered) {
            val targetAddr = preferredAutoConnectAddress
            if (!_isConnected.value && !targetAddr.isNullOrBlank()) {
                val match = _bondedDevices.value.firstOrNull { it.address == targetAddr }
                if (match != null) {
                    connectToDevice(match)
                    return
                }
            }
            _statusMessage.value = "Gamepad SDP Registered! Ready to connect."
            return
        }

        try {
            a.getProfileProxy(context, serviceListener, BluetoothProfile.HID_DEVICE)
        } catch (e: SecurityException) {
            _hasBluetoothPermission.value = false
            _statusMessage.value = "Bluetooth permission missing. Please grant Bluetooth permissions."
        } catch (e: Exception) {
            _statusMessage.value = "Bluetooth HID Error: ${e.message}"
        }
    }

    @SuppressLint("MissingPermission")
    private fun registerHidApp() {
        val hid = bluetoothHidDevice ?: return
        if (isAppRegistered) return

        val useKb = _keyboardMode.value
        val sdpSettings = BluetoothHidDeviceAppSdpSettings(
            if (useKb) "PlayDeck Keyboard" else "PlayDeck Gamepad",
            if (useKb) "Android Bluetooth Keyboard" else "Android Bluetooth Gamepad",
            "PlayDeck",
            if (useKb) BluetoothHidDevice.SUBCLASS1_KEYBOARD else BluetoothHidDevice.SUBCLASS2_GAMEPAD,
            if (useKb) HidDescriptors.UNIVERSAL_KEYBOARD_DESCRIPTOR else HidDescriptors.UNIVERSAL_GAMEPAD_DESCRIPTOR
        )

        try {
            val result = hid.registerApp(sdpSettings, null, null, executor, hidCallback)
            Log.d(TAG, "registerApp(kb=$useKb) returned: $result")
        } catch (e: SecurityException) {
            _statusMessage.value = "Bluetooth permission missing."
        } catch (e: Exception) {
            _statusMessage.value = "Failed to register HID: ${e.message}"
        }
    }

    @SuppressLint("MissingPermission")
    override fun stop() {
        val hid = bluetoothHidDevice
        if (hid != null && isAppRegistered) {
            try {
                hid.unregisterApp()
            } catch (_: Exception) {}
        }
        val currentDevice = _connectedDevice.value
        if (hid != null && currentDevice != null) {
            try {
                hid.disconnect(currentDevice)
            } catch (_: Exception) {}
        }
        bluetoothManager?.adapter?.closeProfileProxy(BluetoothProfile.HID_DEVICE, hid)
        bluetoothHidDevice = null
        _connectedDevice.value = null
        isAppRegistered = false
        _isSdpRegistered.value = false
        _isConnected.value = false
        if (isReceiverRegistered) {
            try {
                context.unregisterReceiver(bluetoothReceiver)
            } catch (_: Exception) {}
            isReceiverRegistered = false
        }
        _statusMessage.value = "Bluetooth Stopped"
    }

    @SuppressLint("MissingPermission")
    override fun sendState(state: ControllerState, profile: ControllerProfile) {
        latestState = state
        latestProfile = profile
        val hid = bluetoothHidDevice ?: return
        val device = _connectedDevice.value ?: return
        if (!_isConnected.value) return

        val now = System.currentTimeMillis()
        val useKeyboard = _keyboardMode.value
        val reportId = if (useKeyboard) HidReportEncoder.REPORT_ID_KEYBOARD else HidReportEncoder.REPORT_ID_GAMEPAD
        val report = if (useKeyboard) {
            HidReportEncoder.encodeKeyboardReport(state, keyboardPreset)
        } else {
            HidReportEncoder.encodeUniversalReport(state, profile)
        }

        // Always send button/hat changes immediately; only rate-limit identical keepalives or rapid analog stick drags.
        val prev = lastReportSent
        val isSameAsLast = prev != null && report.contentEquals(prev)
        val timeSinceLast = now - lastSendTimeMs

        if (isSameAsLast && timeSinceLast < 50L) {
            return
        }

        val digitalChanged = prev == null || useKeyboard ||
            prev[0] != report[0] || prev[1] != report[1] || prev[2] != report[2]
        if (!digitalChanged && timeSinceLast < 8L) {
            return
        }

        lastSendTimeMs = now
        lastReportSent = report

        try {
            hid.sendReport(device, reportId, report)
        } catch (e: Exception) {
            Log.e(TAG, "Error sending HID report: ${e.message}")
        }
    }

    companion object {
        private const val TAG = "BluetoothHidTransport"
    }
}
