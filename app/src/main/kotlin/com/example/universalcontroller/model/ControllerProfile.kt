package com.example.universalcontroller.model

import androidx.compose.ui.graphics.Color

enum class ControllerLayoutStyle {
    ASYMMETRIC_XBOX,
    SYMMETRIC_PS
}

/**
 * Core controller profiles: Nintendo Switch 2 / Pro, Xbox Series X|S,
 * PlayStation DualSense, and Universal Pro Pad.
 */
enum class ControllerProfile(
    val id: Int,
    val displayName: String,
    val shortName: String,
    val brandTag: String,
    val tagline: String,
    val emulatorHint: String,
    val capabilities: List<String>,
    val layoutStyle: ControllerLayoutStyle,
    val usesNintendoFaceOrder: Boolean,
    val defaultTouchpadVisible: Boolean,
    val defaultGyroRecommended: Boolean,
    val primaryColor: Color,
    val accentColor: Color,
    val secondaryAccent: Color,
    val surfaceColor: Color,
    val glowColor: Color,
    val buttonLabels: ButtonLabels
) {
    XBOX(
        id = 1,
        displayName = "Xbox Series X|S",
        shortName = "Xbox Series X|S",
        brandTag = "MICROSOFT · SERIES X|S",
        tagline = "Asymmetrical thumbsticks, Nexus guide button & analog LT/RT triggers",
        emulatorHint = "Windows · Game Pass · Steam",
        capabilities = listOf("Analog Triggers", "Nexus Guide", "Bluetooth HID", "500Hz"),
        layoutStyle = ControllerLayoutStyle.ASYMMETRIC_XBOX,
        usesNintendoFaceOrder = false,
        defaultTouchpadVisible = false,
        defaultGyroRecommended = false,
        primaryColor = Color(0xFF107C10),
        accentColor = Color(0xFF5CE65C),
        secondaryAccent = Color(0xFF22C55E),
        surfaceColor = Color(0xFF0A110B),
        glowColor = Color(0xFF16A34A),
        buttonLabels = ButtonLabels(
            south = "A",
            east = "B",
            west = "X",
            north = "Y",
            l1 = "LB",
            r1 = "RB",
            l2 = "LT",
            r2 = "RT",
            select = "VIEW",
            start = "MENU",
            guide = "XBOX"
        )
    ),
    SWITCH(
        id = 2,
        displayName = "Nintendo Switch 2 / Pro",
        shortName = "Switch 2 / Pro",
        brandTag = "NINTENDO · HYBRID",
        tagline = "Asymmetric dual-stick precision with 6-axis gyro & Neon Joy accents",
        emulatorHint = "Ryujinx · Switch · PC",
        capabilities = listOf("6-Axis Gyro", "Capture Button", "Pro Ergonomics", "Bluetooth HID"),
        layoutStyle = ControllerLayoutStyle.ASYMMETRIC_XBOX,
        usesNintendoFaceOrder = true,
        defaultTouchpadVisible = false,
        defaultGyroRecommended = true,
        primaryColor = Color(0xFFE60012),
        accentColor = Color(0xFF00C3E3),
        secondaryAccent = Color(0xFFFF4554),
        surfaceColor = Color(0xFF101218),
        glowColor = Color(0xFFE60012),
        buttonLabels = ButtonLabels(
            south = "B",
            east = "A",
            west = "Y",
            north = "X",
            l1 = "L",
            r1 = "R",
            l2 = "ZL",
            r2 = "ZR",
            select = "–",
            start = "+",
            guide = "HOME"
        )
    ),
    PLAYSTATION(
        id = 3,
        displayName = "PlayStation DualSense",
        shortName = "DualSense PS5",
        brandTag = "SONY · PLAYSTATION 5",
        tagline = "Symmetrical L3/R3 layout, dynamic V-lightbar & clickable center touchpad",
        emulatorHint = "Remote Play · Steam · PC",
        capabilities = listOf("Center Touchpad", "V-Lightbar", "6-Axis Gyro", "Bluetooth HID"),
        layoutStyle = ControllerLayoutStyle.SYMMETRIC_PS,
        usesNintendoFaceOrder = false,
        defaultTouchpadVisible = true,
        defaultGyroRecommended = true,
        primaryColor = Color(0xFF0055D4),
        accentColor = Color(0xFF38A1FF),
        secondaryAccent = Color(0xFF60A5FA),
        surfaceColor = Color(0xFF0A0E17),
        glowColor = Color(0xFF2563EB),
        buttonLabels = ButtonLabels(
            south = "✕",
            east = "○",
            west = "□",
            north = "△",
            l1 = "L1",
            r1 = "R1",
            l2 = "L2",
            r2 = "R2",
            select = "CREATE",
            start = "OPTIONS",
            guide = "PS"
        )
    ),
    UNIVERSAL(
        id = 0,
        displayName = "Universal Pro Pad",
        shortName = "Universal Pro",
        brandTag = "OPEN · HID / KEYBOARD",
        tagline = "Driverless Bluetooth Gamepad & Universal Keyboard pad for any OS or game",
        emulatorHint = "Windows · macOS · Linux · Android",
        capabilities = listOf("16 HID Buttons", "Keyboard Mode", "Trackpad", "Driverless BT"),
        layoutStyle = ControllerLayoutStyle.ASYMMETRIC_XBOX,
        usesNintendoFaceOrder = false,
        defaultTouchpadVisible = false,
        defaultGyroRecommended = false,
        primaryColor = Color(0xFF7C3AED),
        accentColor = Color(0xFFA78BFA),
        secondaryAccent = Color(0xFFC4B5FD),
        surfaceColor = Color(0xFF0F0D18),
        glowColor = Color(0xFF8B5CF6),
        buttonLabels = ButtonLabels(
            south = "1",
            east = "2",
            west = "3",
            north = "4",
            l1 = "L1",
            r1 = "R1",
            l2 = "L2",
            r2 = "R2",
            select = "SELECT",
            start = "START",
            guide = "HUB"
        )
    )
}

data class ButtonLabels(
    val south: String,
    val east: String,
    val west: String,
    val north: String,
    val l1: String,
    val r1: String,
    val l2: String,
    val r2: String,
    val select: String,
    val start: String,
    val guide: String
)
