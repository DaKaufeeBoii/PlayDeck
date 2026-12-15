package com.example.universalcontroller.viewmodel

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.universalcontroller.model.ControllerButtons
import com.example.universalcontroller.model.ControllerProfile
import com.example.universalcontroller.model.ControllerState
import com.example.universalcontroller.model.ControllerTuning
import com.example.universalcontroller.model.KeyboardPreset
import com.example.universalcontroller.model.TuningPreferences
import com.example.universalcontroller.sensor.HapticsManager
import com.example.universalcontroller.sensor.MotionSensorManager
import com.example.universalcontroller.transport.BluetoothHidTransport
import com.example.universalcontroller.transport.IControllerTransport
import com.example.universalcontroller.transport.NetworkUdpTransport
import com.example.universalcontroller.transport.TransportMode
import com.example.universalcontroller.transport.UsbAdbTransport
import com.example.universalcontroller.update.AppUpdater
import com.example.universalcontroller.update.UpdateCheckResult
import com.example.universalcontroller.update.UpdateInfo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

sealed interface AppDestination {
    data object ConsoleHub : AppDestination
    data object ControllerSurface : AppDestination
}

class ControllerViewModel(application: Application) : AndroidViewModel(application) {

    val haptics = HapticsManager(application)
    val motionSensor = MotionSensorManager(application)

    private val udpTransport = NetworkUdpTransport(scope = viewModelScope)
    private val usbTransport = UsbAdbTransport(scope = viewModelScope)
    private val btTransport = BluetoothHidTransport(application, viewModelScope)

    val bluetoothBondedDevices = btTransport.bondedDevices
    val bluetoothConnectedDevice = btTransport.connectedDevice
    val isBluetoothSdpRegistered = btTransport.isSdpRegistered
    val isBluetoothEnabled = btTransport.isBluetoothEnabled
    val hasBluetoothPermission = btTransport.hasBluetoothPermission
    val bluetoothKeyboardMode = btTransport.keyboardMode
    val discoveredPcHosts = udpTransport.discoveredHosts
    val isScanningPcHosts = udpTransport.isScanningHosts

    private val connPrefs = application.getSharedPreferences("playdeck_connection_prefs", Context.MODE_PRIVATE)

    private val _destination = MutableStateFlow<AppDestination>(AppDestination.ConsoleHub)
    val destination: StateFlow<AppDestination> = _destination.asStateFlow()

    private val _hubFocusedProfile = MutableStateFlow(ControllerProfile.XBOX)
    val hubFocusedProfile: StateFlow<ControllerProfile> = _hubFocusedProfile.asStateFlow()

    private val initialTransportMode = run {
        val saved = connPrefs.getString("transport_mode", TransportMode.BLUETOOTH_HID.name)
        runCatching { TransportMode.valueOf(saved ?: TransportMode.BLUETOOTH_HID.name) }
            .getOrDefault(TransportMode.BLUETOOTH_HID)
    }

    private val _transportMode = MutableStateFlow(initialTransportMode)
    val transportMode: StateFlow<TransportMode> = _transportMode.asStateFlow()

    private var currentTransport: IControllerTransport = when (initialTransportMode) {
        TransportMode.WIFI_UDP -> udpTransport
        TransportMode.USB_WIRED -> usbTransport
        TransportMode.BLUETOOTH_HID -> btTransport
    }

    private val _activeProfile = MutableStateFlow(ControllerProfile.XBOX)
    val activeProfile: StateFlow<ControllerProfile> = _activeProfile.asStateFlow()

    private val _controllerState = MutableStateFlow(ControllerState())
    val controllerState: StateFlow<ControllerState> = _controllerState.asStateFlow()

    private val _isConnected = MutableStateFlow(false)
    val isConnected: StateFlow<Boolean> = _isConnected.asStateFlow()

    private val _latencyMs = MutableStateFlow(0)
    val latencyMs: StateFlow<Int> = _latencyMs.asStateFlow()

    private val _statusMessage = MutableStateFlow("Ready to connect")
    val statusMessage: StateFlow<String> = _statusMessage.asStateFlow()

    private val _isGyroEnabled = MutableStateFlow(false)
    val isGyroEnabled: StateFlow<Boolean> = _isGyroEnabled.asStateFlow()

    private val _showTouchpad = MutableStateFlow(false)
    val showTouchpad: StateFlow<Boolean> = _showTouchpad.asStateFlow()

    private val _hapticsEnabled = MutableStateFlow(true)
    val hapticsEnabled: StateFlow<Boolean> = _hapticsEnabled.asStateFlow()

    private val _availableUpdate = MutableStateFlow<UpdateInfo?>(null)
    val availableUpdate: StateFlow<UpdateInfo?> = _availableUpdate.asStateFlow()

    private val _updateDownloadProgress = MutableStateFlow<Float?>(null)
    val updateDownloadProgress: StateFlow<Float?> = _updateDownloadProgress.asStateFlow()

    private val _isCheckingUpdate = MutableStateFlow(false)
    val isCheckingUpdate: StateFlow<Boolean> = _isCheckingUpdate.asStateFlow()

    private val _updateStatusMessage = MutableStateFlow<String?>(null)
    val updateStatusMessage: StateFlow<String?> = _updateStatusMessage.asStateFlow()

    private val _tuning = MutableStateFlow(TuningPreferences.load(application))
    val tuning: StateFlow<ControllerTuning> = _tuning.asStateFlow()

    var hostIp: String
        get() = udpTransport.hostIp
        set(value) {
            udpTransport.hostIp = value
            connPrefs.edit().putString("host_ip", value).apply()
        }

    var hostPort: Int
        get() = udpTransport.hostPort
        set(value) {
            udpTransport.hostPort = value
            connPrefs.edit().putInt("host_port", value).apply()
        }

    var pairPin: String
        get() = udpTransport.pairPin
        set(value) {
            udpTransport.pairPin = value
            connPrefs.edit().putString("pair_pin", value).apply()
        }

    private val _pollingRateHz = MutableStateFlow(250)
    val pollingRateHz: StateFlow<Int> = _pollingRateHz.asStateFlow()

    private var loopJob: Job? = null
    private var transportBindingJob: Job? = null
    private var sequenceCounter = 0L

    init {
        val onRumble: (Int, Int) -> Unit = { large, small ->
            haptics.triggerRumble(large, small)
        }
        udpTransport.setRumbleCallback(onRumble)
        usbTransport.setRumbleCallback(onRumble)
        btTransport.setRumbleCallback(onRumble)

        udpTransport.hostIp = connPrefs.getString("host_ip", "192.168.1.100") ?: "192.168.1.100"
        udpTransport.hostPort = connPrefs.getInt("host_port", 27960)
        udpTransport.pairPin = connPrefs.getString("pair_pin", "") ?: ""

        btTransport.setKeyboardMode(connPrefs.getBoolean("bt_keyboard_mode", false))
        btTransport.keyboardPreset = _tuning.value.keyboardPreset
        btTransport.setAutoConnectConfig(
            lastAddress = connPrefs.getString("last_bt_address", null),
            onConnected = { addr ->
                connPrefs.edit().putString("last_bt_address", addr).apply()
            }
        )

        bindCurrentTransport()
        if (_transportMode.value == TransportMode.BLUETOOTH_HID) {
            btTransport.start()
        }
        startDispatchLoop()
        checkForUpdates(force = false)
    }

    fun checkForUpdates(force: Boolean = true) {
        if (_isCheckingUpdate.value) return
        _isCheckingUpdate.value = true
        if (force) {
            _updateStatusMessage.value = "Checking GitHub Releases..."
        }
        viewModelScope.launch {
            when (val result = AppUpdater.checkForUpdateDetailed(getApplication(), force = force)) {
                is UpdateCheckResult.UpdateAvailable -> {
                    _availableUpdate.value = result.info
                    _updateStatusMessage.value = "Update ${result.info.versionTag} is available!"
                }
                is UpdateCheckResult.UpToDate -> {
                    _availableUpdate.value = null
                    if (force) {
                        val latest = result.latestTag?.let { " (latest: $it)" } ?: ""
                        _updateStatusMessage.value = "You're up to date on v${result.currentVersion}$latest."
                    }
                }
                is UpdateCheckResult.Error -> {
                    if (force) {
                        _updateStatusMessage.value = "Update check failed: ${result.message}"
                    }
                }
            }
            _isCheckingUpdate.value = false
        }
    }

    fun downloadAndInstallUpdate() {
        val info = _availableUpdate.value ?: return
        if (_updateDownloadProgress.value != null) return
        _updateDownloadProgress.value = 0f
        _updateStatusMessage.value = "Downloading ${info.versionTag}..."
        viewModelScope.launch {
            val ok = AppUpdater.downloadAndInstall(getApplication(), info.apkUrl) { progress ->
                _updateDownloadProgress.value = progress
            }
            _updateDownloadProgress.value = null
            if (!ok) {
                _updateStatusMessage.value = "Download failed. Check your connection and try again."
            }
        }
    }

    fun dismissUpdate() {
        _availableUpdate.value?.let {
            AppUpdater.markDismissed(getApplication(), it.assetUpdatedAt)
        }
        _availableUpdate.value = null
    }

    fun focusHubProfile(profile: ControllerProfile) {
        if (_hubFocusedProfile.value != profile) {
            _hubFocusedProfile.value = profile
            haptics.performButtonClick()
        }
    }

    fun launchController(profile: ControllerProfile) {
        _hubFocusedProfile.value = profile
        applyProfileDefaults(profile)
        haptics.performHeavyDetent()
        _destination.value = AppDestination.ControllerSurface
    }

    fun returnToConsoleHub() {
        releaseAllInputs()
        _destination.value = AppDestination.ConsoleHub
        haptics.performButtonClick()
    }

    fun connectBluetoothDevice(device: android.bluetooth.BluetoothDevice) {
        btTransport.connectToDevice(device)
    }

    fun disconnectBluetoothDevice() {
        btTransport.disconnectDevice()
    }

    fun makePhoneDiscoverable() {
        btTransport.makeDiscoverable()
    }

    fun openBluetoothSettings() {
        btTransport.openBluetoothSettings()
    }

    fun requestEnableBluetooth() {
        btTransport.requestEnableBluetooth()
    }

    fun refreshBluetoothDevices() {
        btTransport.refreshBondedDevices()
    }

    fun onBluetoothPermissionsGranted() {
        if (_transportMode.value == TransportMode.BLUETOOTH_HID) {
            btTransport.start()
        } else {
            btTransport.refreshBondedDevices()
        }
    }

    fun scanForPcHosts() {
        udpTransport.scanForPcHosts()
    }

    fun connectToDiscoveredPc(ip: String, port: Int, pin: String? = null) {
        hostIp = ip
        hostPort = port
        if (!pin.isNullOrBlank()) {
            pairPin = pin.trim().uppercase()
        }
        setTransportMode(TransportMode.WIFI_UDP)
        udpTransport.start()
    }

    fun setBluetoothKeyboardMode(enabled: Boolean) {
        connPrefs.edit().putBoolean("bt_keyboard_mode", enabled).apply()
        btTransport.setKeyboardMode(enabled)
    }

    fun updateTuning(newTuning: ControllerTuning) {
        _tuning.value = newTuning
        TuningPreferences.save(getApplication(), newTuning)
        btTransport.keyboardPreset = newTuning.keyboardPreset
    }

    fun setKeyboardPreset(preset: KeyboardPreset) {
        updateTuning(_tuning.value.copy(keyboardPreset = preset))
    }

    fun resetTuning() {
        updateTuning(ControllerTuning(keyboardPreset = _tuning.value.keyboardPreset))
    }

    private fun bindCurrentTransport() {
        transportBindingJob?.cancel()
        transportBindingJob = viewModelScope.launch {
            launch { currentTransport.isConnected.collect { _isConnected.value = it } }
            launch { currentTransport.latencyMs.collect { _latencyMs.value = it } }
            launch { currentTransport.statusMessage.collect { _statusMessage.value = it } }
        }
    }

    fun setTransportMode(mode: TransportMode) {
        if (_transportMode.value == mode) return
        currentTransport.stop()
        _transportMode.value = mode
        connPrefs.edit().putString("transport_mode", mode.name).apply()
        currentTransport = when (mode) {
            TransportMode.WIFI_UDP -> udpTransport
            TransportMode.USB_WIRED -> usbTransport
            TransportMode.BLUETOOTH_HID -> btTransport
        }
        bindCurrentTransport()
        if (mode == TransportMode.BLUETOOTH_HID) {
            btTransport.start()
        }
    }

    fun connect() {
        currentTransport.start()
    }

    fun disconnect() {
        currentTransport.stop()
    }

    fun setProfile(profile: ControllerProfile) {
        releaseAllInputs()
        applyProfileDefaults(profile)
        _hubFocusedProfile.value = profile
        haptics.performButtonClick()
    }

    private fun applyProfileDefaults(profile: ControllerProfile) {
        _activeProfile.value = profile
        _showTouchpad.value = profile.defaultTouchpadVisible
        if (profile.defaultGyroRecommended && !_isGyroEnabled.value) {
            _isGyroEnabled.value = true
            motionSensor.start()
        } else if (!profile.defaultGyroRecommended && _isGyroEnabled.value) {
            _isGyroEnabled.value = false
            motionSensor.stop()
        }
    }

    fun setPollingRate(hz: Int) {
        _pollingRateHz.value = hz
        startDispatchLoop()
    }

    fun setHapticsEnabled(enabled: Boolean) {
        _hapticsEnabled.value = enabled
        haptics.isHapticsEnabled = enabled
    }

    fun toggleGyro() {
        val newState = !_isGyroEnabled.value
        _isGyroEnabled.value = newState
        if (newState) {
            motionSensor.start()
        } else {
            motionSensor.stop()
        }
        haptics.performButtonClick()
    }

    fun toggleTouchpad() {
        _showTouchpad.value = !_showTouchpad.value
        haptics.performButtonClick()
    }

    fun zeroGyro() {
        motionSensor.zeroCalibration()
        haptics.performHeavyDetent()
    }

    fun releaseAllInputs() {
        _controllerState.value = ControllerState()
    }

    private fun startDispatchLoop() {
        loopJob?.cancel()
        val intervalMs = (1000L / _pollingRateHz.value.coerceAtLeast(30)).coerceAtLeast(1L)

        loopJob = viewModelScope.launch(Dispatchers.IO) {
            while (isActive) {
                if (_isConnected.value) {
                    val motion = motionSensor.motionData.value
                    sequenceCounter++
                    val snapshot = _controllerState.value.copy(
                        gyroX = motion.gyroX,
                        gyroY = motion.gyroY,
                        gyroZ = motion.gyroZ,
                        accelX = motion.accelX,
                        accelY = motion.accelY,
                        accelZ = motion.accelZ,
                        sequenceNumber = sequenceCounter
                    )
                    currentTransport.sendState(snapshot, _activeProfile.value)
                }
                delay(intervalMs)
            }
        }
    }

    // --- Input Mutation Methods (atomic updates prevent dropped simultaneous inputs) ---

    fun updateButton(mask: Int, pressed: Boolean) {
        var didPress = false
        _controllerState.update { current ->
            if (pressed && !current.isButtonPressed(mask)) didPress = true
            current.withButton(mask, pressed)
        }
        if (didPress) haptics.performButtonClick()
    }

    fun pulseButton(mask: Int) {
        viewModelScope.launch {
            updateButton(mask, true)
            haptics.performHeavyDetent()
            delay(80)
            updateButton(mask, false)
        }
    }

    fun updateDpad(up: Boolean, down: Boolean, left: Boolean, right: Boolean) {
        val dpadMask = ControllerButtons.BTN_DPAD_UP or ControllerButtons.BTN_DPAD_DOWN or
            ControllerButtons.BTN_DPAD_LEFT or ControllerButtons.BTN_DPAD_RIGHT
        var dpadChanged = false
        _controllerState.update { current ->
            var buttons = current.buttons and dpadMask.inv()
            if (up) buttons = buttons or ControllerButtons.BTN_DPAD_UP
            if (down) buttons = buttons or ControllerButtons.BTN_DPAD_DOWN
            if (left) buttons = buttons or ControllerButtons.BTN_DPAD_LEFT
            if (right) buttons = buttons or ControllerButtons.BTN_DPAD_RIGHT
            dpadChanged = (buttons and dpadMask) != (current.buttons and dpadMask)
            current.copy(buttons = buttons)
        }
        if (dpadChanged) haptics.performButtonClick()
    }

    fun updateLeftStick(x: Float, y: Float) {
        _controllerState.update { it.copy(leftStickX = x, leftStickY = y) }
    }

    fun updateRightStick(x: Float, y: Float) {
        _controllerState.update { it.copy(rightStickX = x, rightStickY = y) }
    }

    fun updateLeftTrigger(value: Float) {
        var detent = false
        _controllerState.update { current ->
            if (value >= 0.95f && current.leftTrigger < 0.95f) detent = true
            current.copy(leftTrigger = value)
        }
        if (detent) haptics.performHeavyDetent()
    }

    fun updateRightTrigger(value: Float) {
        var detent = false
        _controllerState.update { current ->
            if (value >= 0.95f && current.rightTrigger < 0.95f) detent = true
            current.copy(rightTrigger = value)
        }
        if (detent) haptics.performHeavyDetent()
    }

    fun updateTouchpad(x: Float, y: Float, active: Boolean, clicked: Boolean) {
        var didClick = false
        _controllerState.update { current ->
            if (clicked && !current.touchpadClicked) didClick = true
            current.copy(
                touchpadX = x,
                touchpadY = y,
                touchpadActive = active,
                touchpadClicked = clicked
            )
        }
        if (didClick) haptics.performHeavyDetent()
    }

    override fun onCleared() {
        super.onCleared()
        transportBindingJob?.cancel()
        loopJob?.cancel()
        currentTransport.stop()
        motionSensor.stop()
    }
}
