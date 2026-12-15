package com.example.universalcontroller.model

/**
 * High-frequency snapshot of all controller inputs.
 */
data class ControllerState(
    val buttons: Int = 0,
    val leftStickX: Float = 0f,    // -1.0f (left) to 1.0f (right)
    val leftStickY: Float = 0f,    // -1.0f (down) to 1.0f (up)
    val rightStickX: Float = 0f,
    val rightStickY: Float = 0f,
    val leftTrigger: Float = 0f,   // 0.0f to 1.0f
    val rightTrigger: Float = 0f,  // 0.0f to 1.0f
    val touchpadX: Float = 0f,     // 0.0f to 1.0f
    val touchpadY: Float = 0f,     // 0.0f to 1.0f
    val touchpadActive: Boolean = false,
    val touchpadClicked: Boolean = false,
    val gyroX: Float = 0f,         // rad/s
    val gyroY: Float = 0f,
    val gyroZ: Float = 0f,
    val accelX: Float = 0f,        // m/s^2
    val accelY: Float = 0f,
    val accelZ: Float = 0f,
    val batteryLevel: Int = 100,
    val sequenceNumber: Long = 0L
) {
    fun isButtonPressed(buttonMask: Int): Boolean = (buttons and buttonMask) != 0

    fun withButton(buttonMask: Int, pressed: Boolean): ControllerState {
        val newButtons = if (pressed) {
            buttons or buttonMask
        } else {
            buttons and buttonMask.inv()
        }
        return copy(buttons = newButtons)
    }
}
