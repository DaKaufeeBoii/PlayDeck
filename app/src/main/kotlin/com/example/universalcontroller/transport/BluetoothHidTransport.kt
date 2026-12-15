package com.example.universalcontroller.transport

import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothHidDevice
import android.bluetooth.BluetoothHidDeviceAppSdpSettings
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothProfile
import android.content.Context
import android.content.Intent
import android.provider.Settings
import android.util.Log
import com.example.universalcontroller.hid.HidDescriptors
import com.example.universalcontroller.hid.HidReportEncoder
import com.example.universalcontroller.model.ControllerProfile
import com.example.universalcontroller.model.ControllerState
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

    private var bluetoothHidDevice: BluetoothHidDevice? = null
    private val executor = Executors.newSingleThreadExecutor()
    private var isAppRegistered = false

    @Volatile private var latestState: ControllerState = ControllerState()
    @Volatile private var latestProfile: ControllerProfile = ControllerProfile.XBOX
    @Volatile private var lastReportSent: ByteArray? = null
    @Volatile private var lastSendTimeMs: Long = 0L

    private val bluetoothManager by lazy {
        context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
    }
    val adapter: BluetoothAdapter? get() = bluetoothManager?.adapter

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
                    // Send initial state immediately so host has initial report
                    val initialReport = HidReportEncoder.encodeUniversalReport(latestState, latestProfile)
                    try {
                        bluetoothHidDevice?.sendReport(device, HidReportEncoder.REPORT_ID_GAMEPAD, initialReport)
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
            if (type == BluetoothHidDevice.REPORT_TYPE_INPUT &&
                (id.toInt() == HidReportEncoder.REPORT_ID_GAMEPAD || id.toInt() == 0)) {
                val report = HidReportEncoder.encodeUniversalReport(latestState, latestProfile)
                bluetoothHidDevice?.replyReport(device, type, HidReportEncoder.REPORT_ID_GAMEPAD.toByte(), report)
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
            if (device == null) return
            bluetoothHidDevice?.reportError(device, BluetoothHidDevice.ERROR_RSP_SUCCESS)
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

    override fun setRumbleCallback(callback: (largeMotor: Int, smallMotor: Int) -> Unit) {
        // Bluetooth HID Output Report handler
    }

    @SuppressLint("MissingPermission")
    override fun start() {
        val a = adapter
        if (a == null || !a.isEnabled) {
            _statusMessage.value = "Bluetooth is disabled. Please turn on Bluetooth."
            return
        }

        refreshBondedDevices()

        try {
            a.getProfileProxy(context, serviceListener, BluetoothProfile.HID_DEVICE)
        } catch (e: SecurityException) {
            _statusMessage.value = "Bluetooth permission missing. Please grant Bluetooth permissions."
        } catch (e: Exception) {
            _statusMessage.value = "Bluetooth HID Error: ${e.message}"
        }
    }

    @SuppressLint("MissingPermission")
    private fun registerHidApp() {
        val hid = bluetoothHidDevice ?: return
        if (isAppRegistered) return

        // SUBCLASS2_GAMEPAD (0x08) informs host that this device is a physical Gamepad
        val sdpSettings = BluetoothHidDeviceAppSdpSettings(
            "Universal Controller",
            "Android Bluetooth Gamepad",
            "Google",
            BluetoothHidDevice.SUBCLASS2_GAMEPAD,
            HidDescriptors.UNIVERSAL_GAMEPAD_DESCRIPTOR
        )

        try {
            val result = hid.registerApp(sdpSettings, null, null, executor, hidCallback)
            Log.d(TAG, "registerApp call returned: $result")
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
        val report = HidReportEncoder.encodeUniversalReport(state, profile)

        // Prevent Bluetooth L2CAP queue saturation:
        // 1. If state hasn't changed, send keepalive at ~20Hz (every 50ms)
        // 2. If state changed, enforce minimum interval of 10ms (~100Hz) to match Bluetooth physical slot bandwidth
        val isSameAsLast = lastReportSent != null && report.contentEquals(lastReportSent)
        val timeSinceLast = now - lastSendTimeMs

        if (isSameAsLast && timeSinceLast < 50L) {
            return
        }

        if (timeSinceLast < 10L) {
            return
        }

        lastSendTimeMs = now
        lastReportSent = report

        try {
            hid.sendReport(device, HidReportEncoder.REPORT_ID_GAMEPAD, report)
        } catch (e: Exception) {
            Log.e(TAG, "Error sending HID report: ${e.message}")
        }
    }

    companion object {
        private const val TAG = "BluetoothHidTransport"
    }
}
