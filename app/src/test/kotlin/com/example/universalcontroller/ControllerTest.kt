package com.example.universalcontroller

import com.example.universalcontroller.hid.HidReportEncoder
import com.example.universalcontroller.model.ControllerButtons
import com.example.universalcontroller.model.ControllerProfile
import com.example.universalcontroller.model.ControllerState
import com.example.universalcontroller.model.KeyboardPreset
import com.example.universalcontroller.protocol.UdpPacketEncoder
import com.example.universalcontroller.update.AppUpdater
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.nio.ByteBuffer
import java.nio.ByteOrder

class ControllerTest {

    @Test
    fun testControllerStateButtonMutation() {
        var state = ControllerState()
        assertEquals(0, state.buttons)

        state = state.withButton(ControllerButtons.BTN_A, true)
        assertTrue(state.isButtonPressed(ControllerButtons.BTN_A))

        state = state.withButton(ControllerButtons.BTN_DPAD_UP, true)
        assertTrue(state.isButtonPressed(ControllerButtons.BTN_A))
        assertTrue(state.isButtonPressed(ControllerButtons.BTN_DPAD_UP))

        state = state.withButton(ControllerButtons.BTN_A, false)
        assertTrue(!state.isButtonPressed(ControllerButtons.BTN_A))
        assertTrue(state.isButtonPressed(ControllerButtons.BTN_DPAD_UP))
    }

    @Test
    fun testUdpPacketEncoding() {
        val state = ControllerState(
            buttons = ControllerButtons.BTN_A or ControllerButtons.BTN_START,
            leftStickX = 1.0f,
            leftStickY = -1.0f,
            rightStickX = 0.5f,
            rightStickY = 0f,
            leftTrigger = 0.75f,
            rightTrigger = 1.0f,
            sequenceNumber = 42L
        )

        val packet = UdpPacketEncoder.encode(state, ControllerProfile.XBOX)
        assertEquals(41, packet.size)

        // Check magic header 'UCTL'
        assertEquals('U'.code.toByte(), packet[0])
        assertEquals('C'.code.toByte(), packet[1])
        assertEquals('T'.code.toByte(), packet[2])
        assertEquals('L'.code.toByte(), packet[3])

        // Protocol version
        assertEquals(1.toByte(), packet[4])

        // Profile ID (Xbox = 1)
        assertEquals(ControllerProfile.XBOX.id.toByte(), packet[5])

        val buffer = ByteBuffer.wrap(packet).order(ByteOrder.LITTLE_ENDIAN)
        buffer.position(6) // Skip magic + ver + profile

        val seq = buffer.getInt()
        assertEquals(42, seq)

        val buttons = buffer.getInt()
        assertEquals(ControllerButtons.BTN_A or ControllerButtons.BTN_START, buttons)

        val lx = buffer.getShort()
        assertEquals(32767.toShort(), lx)

        val ly = buffer.getShort()
        assertEquals((-32767).toShort(), ly)
    }

    @Test
    fun testRumbleFeedbackDecoding() {
        val packet = byteArrayOf(
            'U'.code.toByte(), 'R'.code.toByte(), 'M'.code.toByte(), 'B'.code.toByte(),
            200.toByte(), 150.toByte()
        )
        val feedback = UdpPacketEncoder.decodeRumble(packet)
        assertNotNull(feedback)
        assertEquals(200, feedback!!.largeMotor)
        assertEquals(150, feedback.smallMotor)
    }

    @Test
    fun testHidReportEncoding() {
        val state = ControllerState(
            buttons = ControllerButtons.BTN_DPAD_UP or ControllerButtons.BTN_A,
            leftStickX = 0f,
            leftStickY = 1.0f,
            leftTrigger = 1.0f
        )

        val report = HidReportEncoder.encodeUniversalReport(state, ControllerProfile.XBOX)
        assertEquals(13, report.size)

        val buffer = ByteBuffer.wrap(report).order(ByteOrder.LITTLE_ENDIAN)
        val buttons = buffer.getShort().toInt()
        assertTrue((buttons and 1) != 0) // Button A is bit 0

        val hat = buffer.get().toInt()
        assertEquals(1, hat) // Up direction = 1
    }

    @Test
    fun testNintendoDiamondHidInversionForSwitch() {
        val state = ControllerState(buttons = ControllerButtons.BTN_B) // East button ('A' on Switch diamond)
        val report = HidReportEncoder.encodeUniversalReport(state, ControllerProfile.SWITCH)
        val buttons = ByteBuffer.wrap(report).order(ByteOrder.LITTLE_ENDIAN).getShort().toInt()
        assertTrue("East 'A' should map to HID bit 0 for SWITCH", (buttons and 1) != 0)
    }

    @Test
    fun testXboxPlayStationUniversalDirectHidMapping() {
        val state = ControllerState(buttons = ControllerButtons.BTN_A)
        for (profile in listOf(
            ControllerProfile.XBOX,
            ControllerProfile.PLAYSTATION,
            ControllerProfile.UNIVERSAL
        )) {
            val report = HidReportEncoder.encodeUniversalReport(state, profile)
            val buttons = ByteBuffer.wrap(report).order(ByteOrder.LITTLE_ENDIAN).getShort().toInt()
            assertTrue("Primary 'A' should map to HID bit 0 for ${profile.name}", (buttons and 1) != 0)
        }
    }

    @Test
    fun testKeyboardReportEncoding() {
        val state = ControllerState(
            buttons = ControllerButtons.BTN_A or ControllerButtons.BTN_START,
            leftStickY = 1.0f,
            leftTrigger = 1.0f
        )
        val kb = HidReportEncoder.encodeKeyboardReport(state)
        assertEquals(8, kb.size)
        assertEquals(0x02.toByte(), kb[0]) // Left Shift modifier from LT
        val keys = kb.slice(2 until 8).map { it.toInt() and 0xFF }
        assertTrue(keys.contains(0x1A)) // W
        assertTrue(keys.contains(0x2C)) // Space (A)
        assertTrue(keys.contains(0x29)) // Esc (Start)

        val actionKb = HidReportEncoder.encodeKeyboardReport(state, KeyboardPreset.ACTION_PLATFORMER)
        val actionKeys = actionKb.slice(2 until 8).map { it.toInt() and 0xFF }
        assertTrue(actionKeys.contains(0x1D)) // Z (A)
    }

    @Test
    fun testFourCoreProfilesOnly() {
        assertEquals(4, ControllerProfile.entries.size)
        val ids = ControllerProfile.entries.map { it.id }
        assertEquals(ControllerProfile.entries.size, ids.toSet().size)

        val state = ControllerState(touchpadX = 0.5f, touchpadY = 0.5f, touchpadActive = true)
        ControllerProfile.entries.forEach { profile ->
            val packet = UdpPacketEncoder.encode(state, profile)
            assertEquals(UdpPacketEncoder.PACKET_SIZE, packet.size)
            assertEquals(profile.id.toByte(), packet[5])
        }
    }

    @Test
    fun testSemverComparisonForUpdater() {
        assertTrue(AppUpdater.isNewerVersion("v1.2.0", "1.1.0"))
        assertTrue(AppUpdater.isNewerVersion("1.1.1", "1.1.0"))
        assertFalse(AppUpdater.isNewerVersion("v1.1.0", "1.1.0"))
        assertFalse(AppUpdater.isNewerVersion("v1.0.0", "1.1.0"))
    }
}
