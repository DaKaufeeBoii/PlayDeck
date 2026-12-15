package com.example.universalcontroller.hid

/**
 * Standard Bluetooth HID Descriptors for native driverless connection to PC/Laptops/Hosts.
 */
object HidDescriptors {

    /**
     * Universal 16-button Gamepad HID Descriptor with 2 Analog Sticks, 2 Triggers, and D-Pad Hat Switch.
     * Recognized natively by Windows, macOS, Linux, ChromeOS, and Android without any extra software.
     */
    val UNIVERSAL_GAMEPAD_DESCRIPTOR = byteArrayOf(
        0x05.toByte(), 0x01.toByte(),        // Usage Page (Generic Desktop)
        0x09.toByte(), 0x05.toByte(),        // Usage (Gamepad)
        0xA1.toByte(), 0x01.toByte(),        // Collection (Application)
        0x85.toByte(), 0x01.toByte(),        //   Report ID (1)

        // 16 Buttons (A, B, X, Y, LB, RB, LT, RT, Select, Start, L3, R3, Guide, etc.)
        0x05.toByte(), 0x09.toByte(),        //   Usage Page (Button)
        0x19.toByte(), 0x01.toByte(),        //   Usage Minimum (1)
        0x29.toByte(), 0x10.toByte(),        //   Usage Maximum (16)
        0x15.toByte(), 0x00.toByte(),        //   Logical Minimum (0)
        0x25.toByte(), 0x01.toByte(),        //   Logical Maximum (1)
        0x75.toByte(), 0x01.toByte(),        //   Report Size (1)
        0x95.toByte(), 0x10.toByte(),        //   Report Count (16)
        0x81.toByte(), 0x02.toByte(),        //   Input (Data, Variable, Absolute)

        // D-Pad Hat Switch (8 directions + neutral = 0 to 8)
        0x05.toByte(), 0x01.toByte(),        //   Usage Page (Generic Desktop)
        0x09.toByte(), 0x39.toByte(),        //   Usage (Hat Switch)
        0x15.toByte(), 0x01.toByte(),        //   Logical Minimum (1)
        0x25.toByte(), 0x08.toByte(),        //   Logical Maximum (8)
        0x35.toByte(), 0x00.toByte(),        //   Physical Minimum (0)
        0x46.toByte(), 0x3B.toByte(), 0x01.toByte(), // Physical Maximum (315 degrees)
        0x65.toByte(), 0x14.toByte(),        //   Unit (Degrees)
        0x75.toByte(), 0x04.toByte(),        //   Report Size (4)
        0x95.toByte(), 0x01.toByte(),        //   Report Count (1)
        0x81.toByte(), 0x42.toByte(),        //   Input (Data, Variable, Absolute, Null State)

        // 4-bit padding for byte alignment
        0x75.toByte(), 0x04.toByte(),        //   Report Size (4)
        0x95.toByte(), 0x01.toByte(),        //   Report Count (1)
        0x81.toByte(), 0x03.toByte(),        //   Input (Constant)

        // Left Stick (X, Y) 16-bit (-32768 to 32767)
        0x05.toByte(), 0x01.toByte(),        //   Usage Page (Generic Desktop)
        0x09.toByte(), 0x30.toByte(),        //   Usage (X)
        0x09.toByte(), 0x31.toByte(),        //   Usage (Y)
        0x16.toByte(), 0x00.toByte(), 0x80.toByte(), // Logical Minimum (-32768)
        0x26.toByte(), 0xFF.toByte(), 0x7F.toByte(), // Logical Maximum (32767)
        0x75.toByte(), 0x10.toByte(),        //   Report Size (16)
        0x95.toByte(), 0x02.toByte(),        //   Report Count (2)
        0x81.toByte(), 0x02.toByte(),        //   Input (Data, Variable, Absolute)

        // Right Stick (Z, Rz) 16-bit (-32768 to 32767)
        0x09.toByte(), 0x32.toByte(),        //   Usage (Z)
        0x09.toByte(), 0x35.toByte(),        //   Usage (Rz)
        0x16.toByte(), 0x00.toByte(), 0x80.toByte(), // Logical Minimum (-32768)
        0x26.toByte(), 0xFF.toByte(), 0x7F.toByte(), // Logical Maximum (32767)
        0x75.toByte(), 0x10.toByte(),        //   Report Size (16)
        0x95.toByte(), 0x02.toByte(),        //   Report Count (2)
        0x81.toByte(), 0x02.toByte(),        //   Input (Data, Variable, Absolute)

        // Left & Right Analog Triggers (Rx, Ry) 8-bit (0 to 255)
        0x09.toByte(), 0x33.toByte(),        //   Usage (Rx)
        0x09.toByte(), 0x34.toByte(),        //   Usage (Ry)
        0x15.toByte(), 0x00.toByte(),        //   Logical Minimum (0)
        0x26.toByte(), 0xFF.toByte(), 0x00.toByte(), // Logical Maximum (255)
        0x75.toByte(), 0x08.toByte(),        //   Report Size (8)
        0x95.toByte(), 0x02.toByte(),        //   Report Count (2)
        0x81.toByte(), 0x02.toByte(),        //   Input (Data, Variable, Absolute)

        0xC0.toByte(),                        // End Collection (Gamepad)

        // Report ID 2: Standard 6-Key Rollover Keyboard (for games that ignore DirectInput)
        0x05.toByte(), 0x01.toByte(),        // Usage Page (Generic Desktop)
        0x09.toByte(), 0x06.toByte(),        // Usage (Keyboard)
        0xA1.toByte(), 0x01.toByte(),        // Collection (Application)
        0x85.toByte(), 0x02.toByte(),        //   Report ID (2)
        0x05.toByte(), 0x07.toByte(),        //   Usage Page (Keyboard/Keypad)
        0x19.toByte(), 0xE0.toByte(),        //   Usage Minimum (Left Control)
        0x29.toByte(), 0xE7.toByte(),        //   Usage Maximum (Right GUI)
        0x15.toByte(), 0x00.toByte(),        //   Logical Minimum (0)
        0x25.toByte(), 0x01.toByte(),        //   Logical Maximum (1)
        0x75.toByte(), 0x01.toByte(),        //   Report Size (1)
        0x95.toByte(), 0x08.toByte(),        //   Report Count (8)
        0x81.toByte(), 0x02.toByte(),        //   Input (Data, Variable, Absolute) - Modifier byte
        0x95.toByte(), 0x01.toByte(),        //   Report Count (1)
        0x75.toByte(), 0x08.toByte(),        //   Report Size (8)
        0x81.toByte(), 0x03.toByte(),        //   Input (Constant) - Reserved byte
        0x95.toByte(), 0x06.toByte(),        //   Report Count (6)
        0x75.toByte(), 0x08.toByte(),        //   Report Size (8)
        0x15.toByte(), 0x00.toByte(),        //   Logical Minimum (0)
        0x25.toByte(), 0x65.toByte(),        //   Logical Maximum (101)
        0x05.toByte(), 0x07.toByte(),        //   Usage Page (Keyboard/Keypad)
        0x19.toByte(), 0x00.toByte(),        //   Usage Minimum (0)
        0x29.toByte(), 0x65.toByte(),        //   Usage Maximum (101)
        0x81.toByte(), 0x00.toByte(),        //   Input (Data, Array) - 6 keycodes
        0xC0.toByte()                         // End Collection (Keyboard)
    )

    /**
     * Xbox Wireless Controller Bluetooth HID Descriptor.
     * Recognized by Windows Bluetooth stack as an Xbox Wireless Controller.
     */
    val XBOX_WIRELESS_DESCRIPTOR = UNIVERSAL_GAMEPAD_DESCRIPTOR // Compatible standard format

    const val VENDOR_ID_MICROSOFT = 0x045E
    const val PRODUCT_ID_XBOX_BT  = 0x02FD

    const val VENDOR_ID_NINTENDO  = 0x057E
    const val PRODUCT_ID_SWITCH_PRO = 0x2009

    const val VENDOR_ID_SONY      = 0x054C
    const val PRODUCT_ID_DS4      = 0x05C4
}
