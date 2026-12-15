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
import java.net.Inet4Address
import java.net.InetAddress
import java.net.NetworkInterface

data class DiscoveredPcHost(
    val name: String,
    val ip: String,
    val port: Int
)

class NetworkUdpTransport(
    var hostIp: String = "192.168.1.100",
    var hostPort: Int = 27960,
    var pairPin: String = "",
    private val scope: CoroutineScope
) : IControllerTransport {

    override val mode: TransportMode = TransportMode.WIFI_UDP

    private val _isConnected = MutableStateFlow(false)
    override val isConnected: StateFlow<Boolean> = _isConnected.asStateFlow()

    private val _latencyMs = MutableStateFlow(0)
    override val latencyMs: StateFlow<Int> = _latencyMs.asStateFlow()

    private val _statusMessage = MutableStateFlow("Disconnected")
    override val statusMessage: StateFlow<String> = _statusMessage.asStateFlow()

    private val _discoveredHosts = MutableStateFlow<List<DiscoveredPcHost>>(emptyList())
    val discoveredHosts: StateFlow<List<DiscoveredPcHost>> = _discoveredHosts.asStateFlow()

    private val _isScanningHosts = MutableStateFlow(false)
    val isScanningHosts: StateFlow<Boolean> = _isScanningHosts.asStateFlow()

    private var socket: DatagramSocket? = null
    private var targetAddress: InetAddress? = null
    private var receiveJob: Job? = null
    private var rumbleCallback: ((Int, Int) -> Unit)? = null
    private val seqSendTimesNs = java.util.concurrent.ConcurrentHashMap<Int, Long>()

    override fun setRumbleCallback(callback: (Int, Int) -> Unit) {
        this.rumbleCallback = callback
    }

    fun scanForPcHosts() {
        if (_isScanningHosts.value) return
        _isScanningHosts.value = true
        _statusMessage.value = "Scanning Wi-Fi for PlayDeck PC..."
        scope.launch(Dispatchers.IO) {
            val found = linkedMapOf<String, DiscoveredPcHost>()
            var probeSock: DatagramSocket? = null
            try {
                probeSock = DatagramSocket().apply {
                    broadcast = true
                    soTimeout = 450
                }
                val payload = "PLAYDECK_DISCOVER".toByteArray(Charsets.UTF_8)
                val targets = mutableSetOf(InetAddress.getByName("255.255.255.255"))
                NetworkInterface.getNetworkInterfaces()?.toList()?.forEach { nif ->
                    if (nif.isUp && !nif.isLoopback) {
                        nif.interfaceAddresses.forEach { ifAddr ->
                            if (ifAddr.address is Inet4Address) {
                                ifAddr.broadcast?.let { targets.add(it) }
                            }
                        }
                    }
                }
                for (target in targets) {
                    try {
                        probeSock.send(DatagramPacket(payload, payload.size, target, 27961))
                    } catch (_: Exception) {}
                }

                val deadline = System.currentTimeMillis() + 1400L
                val buf = ByteArray(256)
                while (System.currentTimeMillis() < deadline) {
                    try {
                        val resp = DatagramPacket(buf, buf.size)
                        probeSock.receive(resp)
                        val text = String(resp.data, 0, resp.length, Charsets.UTF_8).trim()
                        if (text.startsWith("PLAYDECK_HOST|")) {
                            val parts = text.split("|")
                            if (parts.size >= 4) {
                                val name = parts[1].ifBlank { "PlayDeck PC" }
                                val ip = parts[2].ifBlank { resp.address.hostAddress ?: "" }
                                val port = parts[3].toIntOrNull() ?: 27960
                                if (ip.isNotBlank()) {
                                    found[ip] = DiscoveredPcHost(name, ip, port)
                                }
                            }
                        }
                    } catch (_: Exception) {
                        // timeout slice
                    }
                }
            } catch (_: Exception) {
            } finally {
                try { probeSock?.close() } catch (_: Exception) {}
                _discoveredHosts.value = found.values.toList()
                _isScanningHosts.value = false
                if (!_isConnected.value) {
                    _statusMessage.value = if (found.isEmpty()) {
                        "No PlayDeck PC found on Wi-Fi (check PlayDeck PC is open)"
                    } else {
                        "Found ${found.size} PC(s) on Wi-Fi"
                    }
                }
            }
        }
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

                val pin = pairPin.trim().uppercase()
                if (pin.isNotEmpty()) {
                    val pairBytes = "PLAYDECK_PAIR|$pin".toByteArray(Charsets.UTF_8)
                    sock.send(DatagramPacket(pairBytes, pairBytes.size, addr, hostPort))
                }

                _isConnected.value = true
                _statusMessage.value = "Streaming UDP to $hostIp:$hostPort"

                val buffer = ByteArray(256)
                val packet = DatagramPacket(buffer, buffer.size)
                while (isActive && socket != null) {
                    try {
                        sock.receive(packet)
                        val data = packet.data.copyOf(packet.length)
                        if (data.size >= 8 &&
                            data[0] == 'U'.code.toByte() &&
                            data[1] == 'A'.code.toByte() &&
                            data[2] == 'C'.code.toByte() &&
                            data[3] == 'K'.code.toByte()
                        ) {
                            val ackSeq = java.nio.ByteBuffer.wrap(data, 4, 4)
                                .order(java.nio.ByteOrder.LITTLE_ENDIAN)
                                .int
                            val sentNs = seqSendTimesNs.remove(ackSeq)
                            if (sentNs != null) {
                                val rttMs = ((System.nanoTime() - sentNs) / 1_000_000L).toInt().coerceIn(1, 999)
                                _latencyMs.value = rttMs
                            }
                            continue
                        }
                        val asText = String(data, Charsets.UTF_8).trim()
                        if (asText == "PLAYDECK_PAIRED_BAD_PIN") {
                            _statusMessage.value = "Invalid Session PIN — check PlayDeck PC"
                            continue
                        } else if (asText == "PLAYDECK_PAIRED_OK") {
                            _statusMessage.value = "Paired & Streaming to $hostIp:$hostPort"
                            continue
                        }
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
        if (seqSendTimesNs.size > 64) seqSendTimesNs.clear()
        seqSendTimesNs[state.sequenceNumber.toInt()] = System.nanoTime()

        try {
            val packet = DatagramPacket(bytes, bytes.size, address, hostPort)
            currentSocket.send(packet)
        } catch (e: Exception) {
            _statusMessage.value = "Send error: ${e.localizedMessage}"
        }
    }
}
