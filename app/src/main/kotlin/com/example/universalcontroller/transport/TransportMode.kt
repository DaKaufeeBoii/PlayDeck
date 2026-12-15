package com.example.universalcontroller.transport

enum class TransportMode(val label: String, val description: String) {
    WIFI_UDP(
        "Wi-Fi Wireless (UDP)",
        "Ultra-low latency connection via local network to PC companion server."
    ),
    USB_WIRED(
        "Wired USB (ADB Relay)",
        "1000Hz direct USB cable connection with 1ms latency."
    ),
    BLUETOOTH_HID(
        "Bluetooth HID (Driverless)",
        "Native Bluetooth gamepad connection. Pairs directly without companion app."
    )
}
