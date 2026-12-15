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
}
