package com.example.universalcontroller.protocol

import com.example.universalcontroller.model.ControllerProfile
import com.example.universalcontroller.model.ControllerState
import java.nio.ByteBuffer
import java.nio.ByteOrder

/**
 * Encodes controller state into an ultra-compact binary packet (41 bytes)
 * optimized for 500Hz-1000Hz low-latency transmission over UDP / USB ADB.
 */
object UdpPacketEncoder {
    const val PACKET_SIZE = 41
    private val MAGIC_HEADER = byteArrayOf('U'.code.toByte(), 'C'.code.toByte(), 'T'.code.toByte(), 'L'.code.toByte())
    private val RUMBLE_MAGIC = byteArrayOf('U'.code.toByte(), 'R'.code.toByte(), 'M'.code.toByte(), 'B'.code.toByte())
    private const val PROTOCOL_VERSION: Byte = 1

    fun encode(state: ControllerState, profile: ControllerProfile): ByteArray {
        val buffer = ByteBuffer.allocate(PACKET_SIZE).order(ByteOrder.LITTLE_ENDIAN)

        // 1. Magic Header (4 bytes)
        buffer.put(MAGIC_HEADER)

        // 2. Protocol version (1 byte)
        buffer.put(PROTOCOL_VERSION)

        // 3. Profile ID (1 byte)
        buffer.put(profile.id.toByte())

        // 4. Sequence number (4 bytes uint32)
        buffer.putInt((state.sequenceNumber and 0xFFFFFFFFL).toInt())

        // 5. Digital Buttons (4 bytes uint32)
        buffer.putInt(state.buttons)

        // 6. Left Stick X & Y (-32768 to 32767) (4 bytes)
        val lx = (state.leftStickX.coerceIn(-1f, 1f) * 32767f).toInt().toShort()
        val ly = (state.leftStickY.coerceIn(-1f, 1f) * 32767f).toInt().toShort()
        buffer.putShort(lx)
        buffer.putShort(ly)

        // 7. Right Stick X & Y (-32768 to 32767) (4 bytes)
        val rx = (state.rightStickX.coerceIn(-1f, 1f) * 32767f).toInt().toShort()
        val ry = (state.rightStickY.coerceIn(-1f, 1f) * 32767f).toInt().toShort()
        buffer.putShort(rx)
        buffer.putShort(ry)

        // 8. Triggers (0 to 255) (2 bytes)
        val lt = (state.leftTrigger.coerceIn(0f, 1f) * 255f).toInt().toByte()
        val rt = (state.rightTrigger.coerceIn(0f, 1f) * 255f).toInt().toByte()
        buffer.put(lt)
        buffer.put(rt)

        // 9. Touchpad (X, Y, flags) (5 bytes)
        val tx = (state.touchpadX.coerceIn(0f, 1f) * 32767f).toInt().toShort()
        val ty = (state.touchpadY.coerceIn(0f, 1f) * 32767f).toInt().toShort()
        var tflags: Byte = 0
        if (state.touchpadActive) tflags = (tflags.toInt() or 0x01).toByte()
        if (state.touchpadClicked) tflags = (tflags.toInt() or 0x02).toByte()
        buffer.putShort(tx)
        buffer.putShort(ty)
        buffer.put(tflags)

        // 10. Motion Sensors (Gyro rad/s * 1000, Accel m/s^2 * 100) (12 bytes)
        buffer.putShort((state.gyroX * 1000f).toInt().toShort())
        buffer.putShort((state.gyroY * 1000f).toInt().toShort())
        buffer.putShort((state.gyroZ * 1000f).toInt().toShort())
        buffer.putShort((state.accelX * 100f).toInt().toShort())
        buffer.putShort((state.accelY * 100f).toInt().toShort())
        buffer.putShort((state.accelZ * 100f).toInt().toShort())

        return buffer.array()
    }

    data class RumbleFeedback(val largeMotor: Int, val smallMotor: Int)

    fun decodeRumble(packet: ByteArray): RumbleFeedback? {
        if (packet.size < 6) return null
        if (packet[0] == RUMBLE_MAGIC[0] && packet[1] == RUMBLE_MAGIC[1] &&
            packet[2] == RUMBLE_MAGIC[2] && packet[3] == RUMBLE_MAGIC[3]) {
            val large = packet[4].toInt() and 0xFF
            val small = packet[5].toInt() and 0xFF
            return RumbleFeedback(large, small)
        }
        return null
    }
}
