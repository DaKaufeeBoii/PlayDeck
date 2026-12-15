package com.example.universalcontroller.hid

import com.example.universalcontroller.model.ControllerButtons
import com.example.universalcontroller.model.ControllerProfile
import com.example.universalcontroller.model.ControllerState
import java.nio.ByteBuffer
import java.nio.ByteOrder

/**
 * Encodes ControllerState into standard HID Input Reports.
 */
object HidReportEncoder {

    const val REPORT_ID_GAMEPAD = 1
    const val REPORT_ID_KEYBOARD = 2

    fun encodeUniversalReport(state: ControllerState, profile: ControllerProfile): ByteArray {
        val buffer = ByteBuffer.allocate(13).order(ByteOrder.LITTLE_ENDIAN)

        // 1. 16 Buttons (2 bytes bitmask)
        var btnMask = 0
        val isNintendoDiamond = profile.usesNintendoFaceOrder

        // Face buttons (Nintendo diamond physical inversion for Switch, Wii U, SNES, 3DS)
        if (state.isButtonPressed(ControllerButtons.BTN_A)) {
            btnMask = btnMask or (if (isNintendoDiamond) (1 shl 1) else (1 shl 0))
        }
        if (state.isButtonPressed(ControllerButtons.BTN_B)) {
            btnMask = btnMask or (if (isNintendoDiamond) (1 shl 0) else (1 shl 1))
        }
        if (state.isButtonPressed(ControllerButtons.BTN_X)) {
            btnMask = btnMask or (if (isNintendoDiamond) (1 shl 3) else (1 shl 2))
        }
        if (state.isButtonPressed(ControllerButtons.BTN_Y)) {
            btnMask = btnMask or (if (isNintendoDiamond) (1 shl 2) else (1 shl 3))
        }

        if (state.isButtonPressed(ControllerButtons.BTN_SHOULDER_L)) btnMask = btnMask or (1 shl 4)
        if (state.isButtonPressed(ControllerButtons.BTN_SHOULDER_R)) btnMask = btnMask or (1 shl 5)
        if (state.isButtonPressed(ControllerButtons.BTN_TRIGGER_L_DIG) || state.leftTrigger > 0.5f) {
            btnMask = btnMask or (1 shl 6)
        }
        if (state.isButtonPressed(ControllerButtons.BTN_TRIGGER_R_DIG) || state.rightTrigger > 0.5f) {
            btnMask = btnMask or (1 shl 7)
        }
        if (state.isButtonPressed(ControllerButtons.BTN_BACK)) btnMask = btnMask or (1 shl 8)
        if (state.isButtonPressed(ControllerButtons.BTN_START)) btnMask = btnMask or (1 shl 9)
        if (state.isButtonPressed(ControllerButtons.BTN_THUMB_L)) btnMask = btnMask or (1 shl 10)
        if (state.isButtonPressed(ControllerButtons.BTN_THUMB_R)) btnMask = btnMask or (1 shl 11)
        if (state.isButtonPressed(ControllerButtons.BTN_GUIDE)) btnMask = btnMask or (1 shl 12)
        if (state.isButtonPressed(ControllerButtons.BTN_TOUCH_CLICK)) btnMask = btnMask or (1 shl 13)

        buffer.putShort(btnMask.toShort())

        // 2. D-Pad Hat Switch (4 bits value 0..8, 4 bits padding)
        val up = state.isButtonPressed(ControllerButtons.BTN_DPAD_UP)
        val down = state.isButtonPressed(ControllerButtons.BTN_DPAD_DOWN)
        val left = state.isButtonPressed(ControllerButtons.BTN_DPAD_LEFT)
        val right = state.isButtonPressed(ControllerButtons.BTN_DPAD_RIGHT)

        val hatValue: Byte = when {
            up && right -> 2
            right && down -> 4
            down && left -> 6
            left && up -> 8
            up -> 1
            right -> 3
            down -> 5
            left -> 7
            else -> 0 // Centered
        }
        buffer.put(hatValue)

        // 3. Left Stick X & Y (16-bit little endian)
        val lx = (state.leftStickX.coerceIn(-1f, 1f) * 32767f).toInt().toShort()
        // Invert Y: HID standard Y axis is positive downwards
        val ly = (-state.leftStickY.coerceIn(-1f, 1f) * 32767f).toInt().toShort()
        buffer.putShort(lx)
        buffer.putShort(ly)

        // 4. Right Stick X & Y (Z, Rz)
        val rx = (state.rightStickX.coerceIn(-1f, 1f) * 32767f).toInt().toShort()
        val ry = (-state.rightStickY.coerceIn(-1f, 1f) * 32767f).toInt().toShort()
        buffer.putShort(rx)
        buffer.putShort(ry)

        // 5. Triggers Rx & Ry (8-bit, 0 to 255)
        val lt = (state.leftTrigger.coerceIn(0f, 1f) * 255f).toInt().toByte()
        val rt = (state.rightTrigger.coerceIn(0f, 1f) * 255f).toInt().toByte()
        buffer.put(lt)
        buffer.put(rt)

        return buffer.array()
    }

    /**
     * Encodes ControllerState into a standard 8-byte USB/Bluetooth HID Keyboard report (Report ID 2)
     * so games that ignore DirectInput gamepads work out-of-the-box with zero PC software.
     */
    fun encodeKeyboardReport(state: ControllerState): ByteArray {
        val report = ByteArray(8)
        val keys = ArrayList<Byte>(6)

        fun addKey(hidUsage: Int) {
            if (keys.size < 6) {
                val b = hidUsage.toByte()
                if (!keys.contains(b)) keys.add(b)
            }
        }

        // Left Stick + D-Pad -> W A S D
        if (state.leftStickY > 0.35f || state.isButtonPressed(ControllerButtons.BTN_DPAD_UP)) addKey(0x1A)    // W
        if (state.leftStickY < -0.35f || state.isButtonPressed(ControllerButtons.BTN_DPAD_DOWN)) addKey(0x16) // S
        if (state.leftStickX < -0.35f || state.isButtonPressed(ControllerButtons.BTN_DPAD_LEFT)) addKey(0x04) // A
        if (state.leftStickX > 0.35f || state.isButtonPressed(ControllerButtons.BTN_DPAD_RIGHT)) addKey(0x07) // D

        // Right Stick -> Arrow Keys
        if (state.rightStickY > 0.35f) addKey(0x52)  // Up Arrow
        if (state.rightStickY < -0.35f) addKey(0x51) // Down Arrow
        if (state.rightStickX < -0.35f) addKey(0x50) // Left Arrow
        if (state.rightStickX > 0.35f) addKey(0x4F)  // Right Arrow

        // Face Buttons & Shoulders -> Standard PC action keys
        if (state.isButtonPressed(ControllerButtons.BTN_A)) addKey(0x2C)          // Space (Confirm / Jump)
        if (state.isButtonPressed(ControllerButtons.BTN_B)) addKey(0x2A)          // Backspace (Cancel / Back)
        if (state.isButtonPressed(ControllerButtons.BTN_X)) addKey(0x0D)          // J (Attack / Action)
        if (state.isButtonPressed(ControllerButtons.BTN_Y)) addKey(0x0E)          // K (Special / Interact)
        if (state.isButtonPressed(ControllerButtons.BTN_SHOULDER_L)) addKey(0x14) // Q
        if (state.isButtonPressed(ControllerButtons.BTN_SHOULDER_R)) addKey(0x08) // E
        if (state.isButtonPressed(ControllerButtons.BTN_TRIGGER_L_DIG) || state.leftTrigger > 0.5f) {
            report[0] = (report[0].toInt() or 0x02).toByte() // Left Shift
        }
        if (state.isButtonPressed(ControllerButtons.BTN_TRIGGER_R_DIG) || state.rightTrigger > 0.5f) {
            addKey(0x28) // Enter
        }
        if (state.isButtonPressed(ControllerButtons.BTN_BACK)) addKey(0x2B)       // Tab
        if (state.isButtonPressed(ControllerButtons.BTN_START)) addKey(0x29)      // Escape

        for (i in keys.indices) {
            report[2 + i] = keys[i]
        }
        return report
    }
}
