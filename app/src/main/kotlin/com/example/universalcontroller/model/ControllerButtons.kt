package com.example.universalcontroller.model

/**
 * Standard button bitmask flags used across network protocol and internal state.
 */
object ControllerButtons {
    const val BTN_DPAD_UP       = 1 shl 0
    const val BTN_DPAD_DOWN     = 1 shl 1
    const val BTN_DPAD_LEFT     = 1 shl 2
    const val BTN_DPAD_RIGHT    = 1 shl 3
    const val BTN_START         = 1 shl 4  // Start / Menu / Plus / Options
    const val BTN_BACK          = 1 shl 5  // Back / View / Minus / Share
    const val BTN_THUMB_L       = 1 shl 6  // L3 / LS (Left stick press)
    const val BTN_THUMB_R       = 1 shl 7  // R3 / RS (Right stick press)
    const val BTN_SHOULDER_L    = 1 shl 8  // LB / L1 / L
    const val BTN_SHOULDER_R    = 1 shl 9  // RB / R1 / R
    const val BTN_A             = 1 shl 10 // A / Cross / B (Nintendo)
    const val BTN_B             = 1 shl 11 // B / Circle / A (Nintendo)
    const val BTN_X             = 1 shl 12 // X / Square / Y (Nintendo)
    const val BTN_Y             = 1 shl 13 // Y / Triangle / X (Nintendo)
    const val BTN_GUIDE         = 1 shl 14 // Xbox Guide / PS / Home
    const val BTN_TOUCH_CLICK   = 1 shl 15 // Touchpad click / Capture
    const val BTN_TRIGGER_L_DIG = 1 shl 16 // LT / L2 / ZL click
    const val BTN_TRIGGER_R_DIG = 1 shl 17 // RT / R2 / ZR click
}
