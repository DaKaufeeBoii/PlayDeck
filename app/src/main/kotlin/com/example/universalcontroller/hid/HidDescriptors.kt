package com.example.universalcontroller.hid

/**
 * Standard Bluetooth HID Descriptors for driverless connection to PC/Laptops/Hosts.
 */
object HidDescriptors {

    /**
     * Pure 16-button Gamepad HID Descriptor (Report ID 1) with 2 Analog Sticks,
     * 2 Analog Triggers, and 8-way D-Pad Hat Switch.
     */
    val UNIVERSAL_GAMEPAD_DESCRIPTOR = byteArrayOf(
        0x05.toByte(), 0x01.toByte(),        // Usage Page (Generic Desktop)
        0x09.toByte(), 0x05.toByte(),        // Usage (Gamepad)
        0xA1.toByte(), 0x01.toByte(),        // Collection (Application)
        0x85.toByte(), 0x01.toByte(),        //   Report ID (1)

        // 16 Buttons
        0x05.toByte(), 0x09.toByte(),        //   Usage Page (Button)
        0x19.toByte(), 0x01.toByte(),        //   Usage Minimum (1)
        0x29.toByte(), 0x10.toByte(),        //   Usage Maximum (16)
        0x15.toByte(), 0x00.toByte(),        //   Logical Minimum (0)
        0x25.toByte(), 0x01.toByte(),        //   Logical Maximum (1)
        0x75.toByte(), 0x01.toByte(),        //   Report Size (1)
        0x95.toByte(), 0x10.toByte(),        //   Report Count (16)
        0x81.toByte(), 0x02.toByte(),        //   Input (Data, Variable, Absolute)

        // D-Pad Hat Switch (1..8 + 0 centered)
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

        // 4-bit padding
        0x75.toByte(), 0x04.toByte(),        //   Report Size (4)
        0x95.toByte(), 0x01.toByte(),        //   Report Count (1)
        0x81.toByte(), 0x03.toByte(),        //   Input (Constant)

        // Left Stick (X, Y) 16-bit (-32768..32767)
        0x05.toByte(), 0x01.toByte(),        //   Usage Page (Generic Desktop)
        0x09.toByte(), 0x30.toByte(),        //   Usage (X)
        0x09.toByte(), 0x31.toByte(),        //   Usage (Y)
        0x16.toByte(), 0x00.toByte(), 0x80.toByte(),
        0x26.toByte(), 0xFF.toByte(), 0x7F.toByte(),
        0x75.toByte(), 0x10.toByte(),
        0x95.toByte(), 0x02.toByte(),
        0x81.toByte(), 0x02.toByte(),

        // Right Stick (Z, Rz) 16-bit (-32768..32767)
        0x09.toByte(), 0x32.toByte(),        //   Usage (Z)
        0x09.toByte(), 0x35.toByte(),        //   Usage (Rz)
        0x16.toByte(), 0x00.toByte(), 0x80.toByte(),
        0x26.toByte(), 0xFF.toByte(), 0x7F.toByte(),
        0x75.toByte(), 0x10.toByte(),
        0x95.toByte(), 0x02.toByte(),
        0x81.toByte(), 0x02.toByte(),

        // Left & Right Analog Triggers (Rx, Ry) 8-bit (0..255)
        0x09.toByte(), 0x33.toByte(),        //   Usage (Rx)
        0x09.toByte(), 0x34.toByte(),        //   Usage (Ry)
        0x15.toByte(), 0x00.toByte(),
        0x26.toByte(), 0xFF.toByte(), 0x00.toByte(),
        0x75.toByte(), 0x08.toByte(),
        0x95.toByte(), 0x02.toByte(),
        0x81.toByte(), 0x02.toByte(),

        0xC0.toByte()                         // End Collection
    )

    /**
     * Pure Standard 6-Key Rollover HID Keyboard Descriptor (Report ID 2).
     * Registered with SUBCLASS1_KEYBOARD when Universal Keyboard Mode is enabled.
     */
    val UNIVERSAL_KEYBOARD_DESCRIPTOR = byteArrayOf(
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
        0x81.toByte(), 0x02.toByte(),        //   Input (Data, Variable, Absolute) - Modifiers
        0x95.toByte(), 0x01.toByte(),        //   Report Count (1)
        0x75.toByte(), 0x08.toByte(),        //   Report Size (8)
        0x81.toByte(), 0x03.toByte(),        //   Input (Constant) - Reserved
        0x95.toByte(), 0x06.toByte(),        //   Report Count (6)
        0x75.toByte(), 0x08.toByte(),        //   Report Size (8)
        0x15.toByte(), 0x00.toByte(),        //   Logical Minimum (0)
        0x25.toByte(), 0x65.toByte(),        //   Logical Maximum (101)
        0x05.toByte(), 0x07.toByte(),        //   Usage Page (Keyboard/Keypad)
        0x19.toByte(), 0x00.toByte(),        //   Usage Minimum (0)
        0x29.toByte(), 0x65.toByte(),        //   Usage Maximum (101)
        0x81.toByte(), 0x00.toByte(),        //   Input (Data, Array) - 6 Keycodes
        0xC0.toByte()                         // End Collection
    )
}
