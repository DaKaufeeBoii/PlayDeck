package com.example.universalcontroller.transport

import com.example.universalcontroller.model.ControllerProfile
import com.example.universalcontroller.model.ControllerState
import com.example.universalcontroller.protocol.UdpPacketEncoder
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.OutputStream
import java.net.InetSocketAddress
import java.net.Socket

class UsbAdbTransport(
    var port: Int = 8080,
    private val scope: CoroutineScope
) : IControllerTransport {

    override val mode: TransportMode = TransportMode.USB_WIRED

    private val _isConnected = MutableStateFlow(false)
    override val isConnected: StateFlow<Boolean> = _isConnected.asStateFlow()

    private val _latencyMs = MutableStateFlow(1)
    override val latencyMs: StateFlow<Int> = _latencyMs.asStateFlow()

    private val _statusMessage = MutableStateFlow("Disconnected (Run 'adb reverse tcp:8080 tcp:8080')")
    override val statusMessage: StateFlow<String> = _statusMessage.asStateFlow()

    private var socket: Socket? = null
    private var outputStream: OutputStream? = null
    private var workerJob: Job? = null
    private var rumbleCallback: ((Int, Int) -> Unit)? = null

    override fun setRumbleCallback(callback: (Int, Int) -> Unit) {
        this.rumbleCallback = callback
    }

    override fun start() {
        stop()
        workerJob = scope.launch(Dispatchers.IO) {
            try {
                _statusMessage.value = "Connecting to 127.0.0.1:$port..."
                val s = Socket()
                s.tcpNoDelay = true
                s.connect(InetSocketAddress("127.0.0.1", port), 3000)
                socket = s
                outputStream = s.getOutputStream()
                _isConnected.value = true
                _statusMessage.value = "Wired USB Active (1ms latency)"

                val inputStream = s.getInputStream()
                val buffer = ByteArray(256)
                while (isActive && !s.isClosed) {
                    val read = inputStream.read(buffer)
                    if (read == -1) break
                    val rumble = UdpPacketEncoder.decodeRumble(buffer.copyOf(read))
                    if (rumble != null) {
                        rumbleCallback?.invoke(rumble.largeMotor, rumble.smallMotor)
                    }
                }
            } catch (e: Exception) {
                _statusMessage.value = "Wired USB offline: ensure 'adb reverse tcp:$port tcp:$port' is running"
            } finally {
                _isConnected.value = false
            }
        }
    }

    override fun stop() {
        workerJob?.cancel()
        workerJob = null
        try {
            outputStream?.close()
            socket?.close()
        } catch (_: Exception) {}
        socket = null
        outputStream = null
        _isConnected.value = false
        _statusMessage.value = "Disconnected"
    }

    override fun sendState(state: ControllerState, profile: ControllerProfile) {
        val out = outputStream ?: return
        val bytes = UdpPacketEncoder.encode(state, profile)
        try {
            out.write(bytes)
            out.flush()
        } catch (e: Exception) {
            _isConnected.value = false
            _statusMessage.value = "Wired send error: ${e.message}"
        }
    }
}
