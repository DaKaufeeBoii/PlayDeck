package com.example.universalcontroller.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.universalcontroller.model.ControllerButtons
import com.example.universalcontroller.model.ControllerLayoutStyle
import com.example.universalcontroller.model.ControllerProfile
import com.example.universalcontroller.ui.components.ActionButtonGroup
import com.example.universalcontroller.ui.components.ConsoleGuideDrawer
import com.example.universalcontroller.ui.components.ControllerTopBar
import com.example.universalcontroller.ui.components.Dpad
import com.example.universalcontroller.ui.components.ShoulderCluster
import com.example.universalcontroller.ui.components.SystemBridgeRow
import com.example.universalcontroller.ui.components.ThumbStick
import com.example.universalcontroller.ui.components.TouchpadSurface
import com.example.universalcontroller.viewmodel.ControllerViewModel
import kotlin.math.min

@Composable
fun ControllerSurfaceScreen(
    viewModel: ControllerViewModel,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val activeProfile by viewModel.activeProfile.collectAsState()
    val isConnected by viewModel.isConnected.collectAsState()
    val latencyMs by viewModel.latencyMs.collectAsState()
    val statusMessage by viewModel.statusMessage.collectAsState()
    val isGyroEnabled by viewModel.isGyroEnabled.collectAsState()
    val showTouchpad by viewModel.showTouchpad.collectAsState()
    val hapticsEnabled by viewModel.hapticsEnabled.collectAsState()

    var showGuideDrawer by remember { mutableStateOf(false) }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(activeProfile.surfaceColor)
    ) {
        val scale = min(maxWidth.value / 780f, maxHeight.value / 380f).coerceIn(0.75f, 1.15f)
        val stickSize = (112f * scale).dp
        val dpadSize = (114f * scale).dp
        val actionSize = (140f * scale).dp
        val shoulderHeight = (42f * scale).dp
        val shoulderWidth = (60f * scale).dp

        // Console Hardware Chassis & Signature Lightbars
        Canvas(modifier = Modifier.fillMaxSize()) {
            // Deep radial hardware surface
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(
                        activeProfile.primaryColor.copy(alpha = 0.22f),
                        activeProfile.surfaceColor,
                        Color(0xFF05070B)
                    ),
                    center = Offset(size.width / 2f, size.height * 0.25f),
                    radius = size.width * 0.72f
                )
            )

            // Outer sculpted bezel contour
            val inset = 8.dp.toPx()
            drawRoundRect(
                color = activeProfile.accentColor.copy(alpha = 0.16f),
                topLeft = Offset(inset, inset),
                size = Size(size.width - inset * 2, size.height - inset * 2),
                cornerRadius = CornerRadius(24.dp.toPx(), 24.dp.toPx()),
                style = Stroke(width = 1.4.dp.toPx())
            )

            // Signature Console Edge Lightbars
            when (activeProfile) {
                ControllerProfile.SWITCH -> {
                    // Neon Cyan left rail & Neon Red right rail
                    drawLine(
                        color = Color(0xFF00C3E3).copy(alpha = 0.65f),
                        start = Offset(inset + 2.dp.toPx(), size.height * 0.22f),
                        end = Offset(inset + 2.dp.toPx(), size.height * 0.78f),
                        strokeWidth = 3.5.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                    drawLine(
                        color = Color(0xFFE60012).copy(alpha = 0.65f),
                        start = Offset(size.width - inset - 2.dp.toPx(), size.height * 0.22f),
                        end = Offset(size.width - inset - 2.dp.toPx(), size.height * 0.78f),
                        strokeWidth = 3.5.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                }
                ControllerProfile.PLAYSTATION -> {
                    // DualSense V-Lightbar glow flanking top center
                    drawLine(
                        color = Color(0xFF38A1FF).copy(alpha = 0.55f),
                        start = Offset(size.width * 0.34f, inset + 4.dp.toPx()),
                        end = Offset(size.width * 0.38f, size.height * 0.22f),
                        strokeWidth = 3.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                    drawLine(
                        color = Color(0xFF38A1FF).copy(alpha = 0.55f),
                        start = Offset(size.width * 0.66f, inset + 4.dp.toPx()),
                        end = Offset(size.width * 0.62f, size.height * 0.22f),
                        strokeWidth = 3.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                }
                ControllerProfile.WII_U -> {
                    // Glossy Wii U Cyan Top Horizon Accent
                    drawLine(
                        brush = Brush.horizontalGradient(
                            colors = listOf(Color.Transparent, Color(0xFF29D4FF).copy(alpha = 0.65f), Color.Transparent)
                        ),
                        start = Offset(size.width * 0.22f, inset + 2.dp.toPx()),
                        end = Offset(size.width * 0.78f, inset + 2.dp.toPx()),
                        strokeWidth = 2.5.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                }
                else -> {}
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // TOP ROW: Left Shoulder | Clean HUD Pill | Right Shoulder
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                ShoulderCluster(
                    bumperLabel = activeProfile.buttonLabels.l1,
                    triggerLabel = activeProfile.buttonLabels.l2,
                    accentColor = activeProfile.accentColor,
                    isRightSide = false,
                    compactWidth = shoulderWidth,
                    height = shoulderHeight,
                    onBumperPress = { pressed ->
                        viewModel.updateButton(ControllerButtons.BTN_SHOULDER_L, pressed)
                    },
                    onTriggerChange = { value ->
                        viewModel.updateLeftTrigger(value)
                    }
                )

                ControllerTopBar(
                    activeProfile = activeProfile,
                    isConnected = isConnected,
                    latencyMs = latencyMs,
                    isGyroEnabled = isGyroEnabled,
                    showTouchpad = showTouchpad,
                    onOpenGuide = { showGuideDrawer = true },
                    onGyroToggle = { viewModel.toggleGyro() },
                    onTouchpadToggle = { viewModel.toggleTouchpad() },
                    onSettingsClick = onOpenSettings
                )

                ShoulderCluster(
                    bumperLabel = activeProfile.buttonLabels.r1,
                    triggerLabel = activeProfile.buttonLabels.r2,
                    accentColor = activeProfile.accentColor,
                    isRightSide = true,
                    compactWidth = shoulderWidth,
                    height = shoulderHeight,
                    onBumperPress = { pressed ->
                        viewModel.updateButton(ControllerButtons.BTN_SHOULDER_R, pressed)
                    },
                    onTriggerChange = { value ->
                        viewModel.updateRightTrigger(value)
                    }
                )
            }

            // MAIN PLAY DECK
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(bottom = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                // LEFT CLUSTER (Console-specific stick & D-pad geometry)
                when (activeProfile.layoutStyle) {
                    ControllerLayoutStyle.SYMMETRIC_PS -> {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy((14f * scale).dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Dpad(
                                size = dpadSize,
                                accentColor = activeProfile.accentColor,
                                onDirectionChange = { u, d, l, r -> viewModel.updateDpad(u, d, l, r) }
                            )
                            ThumbStick(
                                size = stickSize,
                                label = "L3",
                                accentColor = activeProfile.accentColor,
                                onValueChange = { x, y -> viewModel.updateLeftStick(x, y) },
                                onClick = { viewModel.pulseButton(ControllerButtons.BTN_THUMB_L) }
                            )
                        }
                    }

                    ControllerLayoutStyle.SNES -> {
                        // Authentic D-Pad primary focus on left
                        Box(
                            modifier = Modifier.padding(start = (14f * scale).dp, bottom = (6f * scale).dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Dpad(
                                size = (144f * scale).dp,
                                accentColor = activeProfile.accentColor,
                                onDirectionChange = { u, d, l, r -> viewModel.updateDpad(u, d, l, r) }
                            )
                        }
                    }

                    ControllerLayoutStyle.GAMECUBE, ControllerLayoutStyle.N64 -> {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy((12f * scale).dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            ThumbStick(
                                size = stickSize,
                                label = if (activeProfile == ControllerProfile.N64) "STICK" else "L",
                                accentColor = activeProfile.accentColor,
                                capColor = Color(0xFFD5DAE3),
                                isOctagonalGate = true,
                                onValueChange = { x, y -> viewModel.updateLeftStick(x, y) },
                                onClick = { viewModel.pulseButton(ControllerButtons.BTN_THUMB_L) }
                            )
                            Dpad(
                                size = (104f * scale).dp,
                                accentColor = activeProfile.accentColor,
                                onDirectionChange = { u, d, l, r -> viewModel.updateDpad(u, d, l, r) }
                            )
                        }
                    }

                    ControllerLayoutStyle.NINTENDO_3DS -> {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy((12f * scale).dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            ThumbStick(
                                size = stickSize,
                                label = "PAD",
                                accentColor = activeProfile.accentColor,
                                isCirclePad = true,
                                onValueChange = { x, y -> viewModel.updateLeftStick(x, y) },
                                onClick = { viewModel.pulseButton(ControllerButtons.BTN_THUMB_L) }
                            )
                            Dpad(
                                size = (108f * scale).dp,
                                accentColor = activeProfile.accentColor,
                                onDirectionChange = { u, d, l, r -> viewModel.updateDpad(u, d, l, r) }
                            )
                        }
                    }

                    ControllerLayoutStyle.WII_NUNCHUK -> {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy((12f * scale).dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            ThumbStick(
                                size = stickSize,
                                label = "NUNCHUK",
                                accentColor = activeProfile.accentColor,
                                capColor = Color(0xFFE2E8F0),
                                onValueChange = { x, y -> viewModel.updateLeftStick(x, y) },
                                onClick = { viewModel.pulseButton(ControllerButtons.BTN_THUMB_L) }
                            )
                            Dpad(
                                size = (104f * scale).dp,
                                accentColor = activeProfile.accentColor,
                                onDirectionChange = { u, d, l, r -> viewModel.updateDpad(u, d, l, r) }
                            )
                        }
                    }

                    else -> {
                        // Wii U GamePad, Switch, Xbox, Universal
                        Row(
                            horizontalArrangement = Arrangement.spacedBy((14f * scale).dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            ThumbStick(
                                size = stickSize,
                                label = if (activeProfile.usesNintendoFaceOrder) "L" else "LS",
                                accentColor = activeProfile.accentColor,
                                onValueChange = { x, y -> viewModel.updateLeftStick(x, y) },
                                onClick = { viewModel.pulseButton(ControllerButtons.BTN_THUMB_L) }
                            )
                            Dpad(
                                size = dpadSize,
                                accentColor = activeProfile.accentColor,
                                onDirectionChange = { u, d, l, r -> viewModel.updateDpad(u, d, l, r) }
                            )
                        }
                    }
                }

                // CENTER DECK: System Bridge + Optional Touch Screen / Wii U LCD / Wii IR Pad
                Column(
                    modifier = Modifier
                        .padding(horizontal = 4.dp)
                        .align(Alignment.CenterVertically),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    SystemBridgeRow(
                        profile = activeProfile,
                        onSystemButtonChange = { mask, pressed ->
                            viewModel.updateButton(mask, pressed)
                        }
                    )

                    if (showTouchpad) {
                        Spacer(modifier = Modifier.height((10f * scale).dp))
                        TouchpadSurface(
                            profile = activeProfile,
                            accentColor = activeProfile.accentColor,
                            width = (176f * scale).dp,
                            height = (104f * scale).dp,
                            onTouchpadChange = { x, y, active, clicked ->
                                viewModel.updateTouchpad(x, y, active, clicked)
                            },
                            onPointerVector = { x, y ->
                                if (activeProfile == ControllerProfile.WII) {
                                    viewModel.updateRightStick(x, y)
                                }
                            }
                        )
                    } else {
                        Spacer(modifier = Modifier.height((8f * scale).dp))
                        Text(
                            text = activeProfile.brandTag,
                            color = Color.White.copy(alpha = 0.20f),
                            fontSize = 9.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 1.6.sp
                        )
                    }
                }

                // RIGHT CLUSTER (Console-specific right stick / C-stick & Action Buttons)
                when (activeProfile.layoutStyle) {
                    ControllerLayoutStyle.SNES -> {
                        Box(
                            modifier = Modifier.padding(end = (14f * scale).dp, bottom = (4f * scale).dp),
                            contentAlignment = Alignment.Center
                        ) {
                            ActionButtonGroup(
                                size = (156f * scale).dp,
                                profile = activeProfile,
                                onButtonChange = { mask, pressed ->
                                    viewModel.updateButton(mask, pressed)
                                }
                            )
                        }
                    }

                    ControllerLayoutStyle.N64 -> {
                        Box(
                            modifier = Modifier.padding(end = (8f * scale).dp, bottom = (4f * scale).dp),
                            contentAlignment = Alignment.Center
                        ) {
                            ActionButtonGroup(
                                size = (162f * scale).dp,
                                profile = activeProfile,
                                onButtonChange = { mask, pressed ->
                                    viewModel.updateButton(mask, pressed)
                                },
                                onCButtonChange = { dir, pressed ->
                                    viewModel.updateCButton(dir, pressed)
                                }
                            )
                        }
                    }

                    ControllerLayoutStyle.WII_NUNCHUK -> {
                        Box(
                            modifier = Modifier.padding(end = (8f * scale).dp, bottom = (4f * scale).dp),
                            contentAlignment = Alignment.Center
                        ) {
                            ActionButtonGroup(
                                size = (154f * scale).dp,
                                profile = activeProfile,
                                onButtonChange = { mask, pressed ->
                                    viewModel.updateButton(mask, pressed)
                                }
                            )
                        }
                    }

                    ControllerLayoutStyle.GAMECUBE -> {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy((10f * scale).dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            ThumbStick(
                                size = (96f * scale).dp,
                                label = "C",
                                accentColor = Color(0xFFF6C300),
                                capColor = Color(0xFFF6C300),
                                isOctagonalGate = true,
                                onValueChange = { x, y -> viewModel.updateRightStick(x, y) },
                                onClick = { viewModel.pulseButton(ControllerButtons.BTN_THUMB_R) }
                            )
                            ActionButtonGroup(
                                size = (148f * scale).dp,
                                profile = activeProfile,
                                onButtonChange = { mask, pressed ->
                                    viewModel.updateButton(mask, pressed)
                                }
                            )
                        }
                    }

                    else -> {
                        // Wii U, Switch, PS5, Xbox, 3DS, Universal
                        Row(
                            horizontalArrangement = Arrangement.spacedBy((14f * scale).dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            ThumbStick(
                                size = stickSize,
                                label = when (activeProfile) {
                                    ControllerProfile.PLAYSTATION -> "R3"
                                    ControllerProfile.WII_U, ControllerProfile.SWITCH, ControllerProfile.NINTENDO_3DS -> "R"
                                    else -> "RS"
                                },
                                accentColor = activeProfile.accentColor,
                                onValueChange = { x, y -> viewModel.updateRightStick(x, y) },
                                onClick = { viewModel.pulseButton(ControllerButtons.BTN_THUMB_R) }
                            )
                            ActionButtonGroup(
                                size = actionSize,
                                profile = activeProfile,
                                onButtonChange = { mask, pressed ->
                                    viewModel.updateButton(mask, pressed)
                                }
                            )
                        }
                    }
                }
            }
        }

        // Slide-over Console Guide Overlay Drawer (Image 5 inspired)
        ConsoleGuideDrawer(
            visible = showGuideDrawer,
            activeProfile = activeProfile,
            isConnected = isConnected,
            statusMessage = statusMessage,
            isGyroEnabled = isGyroEnabled,
            showTouchpad = showTouchpad,
            hapticsEnabled = hapticsEnabled,
            onDismiss = { showGuideDrawer = false },
            onReturnToHub = { viewModel.returnToConsoleHub() },
            onOpenSettings = onOpenSettings,
            onToggleGyro = { viewModel.toggleGyro() },
            onToggleTouchpad = { viewModel.toggleTouchpad() },
            onToggleHaptics = { viewModel.setHapticsEnabled(!hapticsEnabled) },
            onSelectProfile = { viewModel.setProfile(it) }
        )
    }
}
