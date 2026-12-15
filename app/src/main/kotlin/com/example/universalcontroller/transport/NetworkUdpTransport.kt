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
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.InetAddress

class NetworkUdpTransport(
    var hostIp: String = "192.168.1.100",
    var hostPort: Int = 27960,
    private val scope: CoroutineScope
) : IControllerTransport {

    override val mode: TransportMode = TransportMode.WIFI_UDP

    private val _isConnected = MutableStateFlow(false)
    override val isConnected: StateFlow<Boolean> = _isConnected.asStateFlow()

    private val _latencyMs = MutableStateFlow(0)
    override val latencyMs: StateFlow<Int> = _latencyMs.asStateFlow()

    private val _statusMessage = MutableStateFlow("Disconnected")
    override val statusMessage: StateFlow<String> = _statusMessage.asStateFlow()

    private var socket: DatagramSocket? = null
    private var targetAddress: InetAddress? = null
    private var receiveJob: Job? = null
    private var rumbleCallback: ((Int, Int) -> Unit)? = null

    override fun setRumbleCallback(callback: (Int, Int) -> Unit) {
        this.rumbleCallback = callback
    }

    override fun start() {
        stop()
        _statusMessage.value = "Connecting to $hostIp:$hostPort..."
        receiveJob = scope.launch(Dispatchers.IO) {
            try {
                val addr = InetAddress.getByName(hostIp)
                val sock = DatagramSocket().apply {
                    soTimeout = 1000
                }
                targetAddress = addr
                socket = sock
                _isConnected.value = true
                _statusMessage.value = "Streaming UDP to $hostIp:$hostPort"

                val buffer = ByteArray(256)
                val packet = DatagramPacket(buffer, buffer.size)
                while (isActive && socket != null) {
                    try {
                        sock.receive(packet)
                        val data = packet.data.copyOf(packet.length)
                        val rumble = UdpPacketEncoder.decodeRumble(data)
                        if (rumble != null) {
                            rumbleCallback?.invoke(rumble.largeMotor, rumble.smallMotor)
                        }
                    } catch (_: Exception) {
                        // Socket timeout or closed, continue loop
                    }
                }
            } catch (e: Exception) {
                _isConnected.value = false
                _statusMessage.value = "Failed to connect: ${e.message}"
            }
        }
    }

    override fun stop() {
        receiveJob?.cancel()
        receiveJob = null
        try {
            socket?.close()
        } catch (_: Exception) {}
        socket = null
        _isConnected.value = false
        _statusMessage.value = "Disconnected"
    }

    override fun sendState(state: ControllerState, profile: ControllerProfile) {
        val currentSocket = socket ?: return
        val address = targetAddress ?: return
        val bytes = UdpPacketEncoder.encode(state, profile)

        try {
            val packet = DatagramPacket(bytes, bytes.size, address, hostPort)
            currentSocket.send(packet)
        } catch (e: Exception) {
            _statusMessage.value = "Send error: ${e.localizedMessage}"
        }
    }
}
