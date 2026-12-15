package com.example.universalcontroller.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.universalcontroller.model.ControllerButtons
import com.example.universalcontroller.model.ControllerLayoutStyle
import com.example.universalcontroller.model.ControllerProfile
import com.example.universalcontroller.ui.components.ActionButtonGroup
import com.example.universalcontroller.ui.components.ConsoleGuideDrawer
import com.example.universalcontroller.ui.components.ControllerArtworkBackdrop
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
    onOpenThemes: () -> Unit,
    onOpenHelp: () -> Unit,
    modifier: Modifier = Modifier
) {
    val activeProfile by viewModel.activeProfile.collectAsState()
    val isConnected by viewModel.isConnected.collectAsState()
    val latencyMs by viewModel.latencyMs.collectAsState()
    val statusMessage by viewModel.statusMessage.collectAsState()
    val isGyroEnabled by viewModel.isGyroEnabled.collectAsState()
    val showTouchpad by viewModel.showTouchpad.collectAsState()
    val hapticsEnabled by viewModel.hapticsEnabled.collectAsState()
    val themeConfig by viewModel.themeConfig.collectAsState()
    val turboEnabled by viewModel.turboEnabled.collectAsState()
    val micMuted by viewModel.micMuted.collectAsState()
    val controllerState by viewModel.controllerState.collectAsState()

    val effectiveAccent = themeConfig.customAccentHex?.let { Color(it) } ?: activeProfile.accentColor
    val buttonAlpha = themeConfig.buttonAlpha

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

        // Gboard-style Customizable Artwork Backdrop
        ControllerArtworkBackdrop(
            profile = activeProfile,
            theme = themeConfig,
            modifier = Modifier.fillMaxSize()
        )

        // Signature Console Hardware Contours & Adaptive Lightbars
        Canvas(modifier = Modifier.fillMaxSize()) {
            val inset = 8.dp.toPx()
            if (themeConfig.showKeyBorders) {
                drawRoundRect(
                    color = effectiveAccent.copy(alpha = 0.22f),
                    topLeft = Offset(inset, inset),
                    size = Size(size.width - inset * 2, size.height - inset * 2),
                    cornerRadius = CornerRadius(24.dp.toPx(), 24.dp.toPx()),
                    style = Stroke(width = 1.4.dp.toPx())
                )
            }

            when (activeProfile) {
                ControllerProfile.SWITCH -> {
                    drawLine(
                        color = Color(0xFF00C3E3).copy(alpha = 0.7f),
                        start = Offset(inset + 2.dp.toPx(), size.height * 0.22f),
                        end = Offset(inset + 2.dp.toPx(), size.height * 0.78f),
                        strokeWidth = 3.5.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                    drawLine(
                        color = Color(0xFFE60012).copy(alpha = 0.7f),
                        start = Offset(size.width - inset - 2.dp.toPx(), size.height * 0.22f),
                        end = Offset(size.width - inset - 2.dp.toPx(), size.height * 0.78f),
                        strokeWidth = 3.5.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                }
                ControllerProfile.PLAYSTATION -> {
                    // DualSense adaptive V-lightbar intensity responds to triggers & mic mute
                    val triggerPulse = maxOf(controllerState.leftTrigger, controllerState.rightTrigger)
                    val barColor = if (micMuted) Color(0xFFFF9800) else Color(0xFF38A1FF)
                    val barAlpha = (0.48f + triggerPulse * 0.48f).coerceIn(0.45f, 0.96f)
                    drawLine(
                        color = barColor.copy(alpha = barAlpha),
                        start = Offset(size.width * 0.34f, inset + 4.dp.toPx()),
                        end = Offset(size.width * 0.38f, size.height * 0.22f),
                        strokeWidth = 3.2.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                    drawLine(
                        color = barColor.copy(alpha = barAlpha),
                        start = Offset(size.width * 0.66f, inset + 4.dp.toPx()),
                        end = Offset(size.width * 0.62f, size.height * 0.22f),
                        strokeWidth = 3.2.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                }
                ControllerProfile.WII_U -> {
                    drawLine(
                        brush = Brush.horizontalGradient(
                            colors = listOf(Color.Transparent, Color(0xFF29D4FF).copy(alpha = 0.7f), Color.Transparent)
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
                modifier = Modifier
                    .fillMaxWidth()
                    .graphicsLayer { alpha = buttonAlpha },
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                ShoulderCluster(
                    bumperLabel = activeProfile.buttonLabels.l1,
                    triggerLabel = activeProfile.buttonLabels.l2,
                    accentColor = effectiveAccent,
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
                    accentColor = effectiveAccent,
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
                    .padding(bottom = 4.dp)
                    .graphicsLayer { alpha = buttonAlpha },
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                // LEFT CLUSTER
                when (activeProfile.layoutStyle) {
                    ControllerLayoutStyle.SYMMETRIC_PS -> {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy((14f * scale).dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Dpad(
                                size = dpadSize,
                                accentColor = effectiveAccent,
                                onDirectionChange = { u, d, l, r -> viewModel.updateDpad(u, d, l, r) }
                            )
                            ThumbStick(
                                size = stickSize,
                                label = "L3",
                                accentColor = effectiveAccent,
                                onValueChange = { x, y -> viewModel.updateLeftStick(x, y) },
                                onClick = { viewModel.pulseButton(ControllerButtons.BTN_THUMB_L) }
                            )
                        }
                    }

                    ControllerLayoutStyle.SNES -> {
                        Box(
                            modifier = Modifier.padding(start = (14f * scale).dp, bottom = (6f * scale).dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Dpad(
                                size = (144f * scale).dp,
                                accentColor = effectiveAccent,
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
                                accentColor = effectiveAccent,
                                capColor = Color(0xFFD5DAE3),
                                isOctagonalGate = true,
                                onValueChange = { x, y -> viewModel.updateLeftStick(x, y) },
                                onClick = { viewModel.pulseButton(ControllerButtons.BTN_THUMB_L) }
                            )
                            Dpad(
                                size = (104f * scale).dp,
                                accentColor = effectiveAccent,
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
                                accentColor = effectiveAccent,
                                isCirclePad = true,
                                onValueChange = { x, y -> viewModel.updateLeftStick(x, y) },
                                onClick = { viewModel.pulseButton(ControllerButtons.BTN_THUMB_L) }
                            )
                            Dpad(
                                size = (108f * scale).dp,
                                accentColor = effectiveAccent,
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
                                accentColor = effectiveAccent,
                                capColor = Color(0xFFE2E8F0),
                                onValueChange = { x, y -> viewModel.updateLeftStick(x, y) },
                                onClick = { viewModel.pulseButton(ControllerButtons.BTN_THUMB_L) }
                            )
                            Dpad(
                                size = (104f * scale).dp,
                                accentColor = effectiveAccent,
                                onDirectionChange = { u, d, l, r -> viewModel.updateDpad(u, d, l, r) }
                            )
                        }
                    }

                    else -> {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy((14f * scale).dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            ThumbStick(
                                size = stickSize,
                                label = if (activeProfile.usesNintendoFaceOrder) "L" else "LS",
                                accentColor = effectiveAccent,
                                onValueChange = { x, y -> viewModel.updateLeftStick(x, y) },
                                onClick = { viewModel.pulseButton(ControllerButtons.BTN_THUMB_L) }
                            )
                            Dpad(
                                size = dpadSize,
                                accentColor = effectiveAccent,
                                onDirectionChange = { u, d, l, r -> viewModel.updateDpad(u, d, l, r) }
                            )
                        }
                    }
                }

                // CENTER DECK: System Bridge + Per-Console Signature Feature Pills + Touchpad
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

                    Spacer(modifier = Modifier.height(6.dp))

                    // Signature Per-Console Feature Strip
                    ConsoleSpecialFeatureBar(
                        profile = activeProfile,
                        accent = effectiveAccent,
                        isGyroEnabled = isGyroEnabled,
                        turboEnabled = turboEnabled,
                        micMuted = micMuted,
                        onWiiShake = { viewModel.triggerWiiShake() },
                        onZeroGyro = { viewModel.zeroGyro() },
                        onToggleTurbo = { viewModel.toggleTurbo() },
                        onToggleMicMute = { viewModel.toggleMicMute() },
                        onCaptureOrTv = { viewModel.pulseButton(ControllerButtons.BTN_TOUCH_CLICK) }
                    )

                    if (showTouchpad) {
                        Spacer(modifier = Modifier.height((8f * scale).dp))
                        TouchpadSurface(
                            profile = activeProfile,
                            accentColor = effectiveAccent,
                            width = (174f * scale).dp,
                            height = (98f * scale).dp,
                            onTouchpadChange = { x, y, active, clicked ->
                                viewModel.updateTouchpad(x, y, active, clicked)
                            },
                            onPointerVector = { x, y ->
                                if (activeProfile == ControllerProfile.WII) {
                                    viewModel.updateRightStick(x, y)
                                }
                            }
                        )
                    }
                }

                // RIGHT CLUSTER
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
                                accentColor = effectiveAccent,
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

        // Slide-over Console Guide Overlay Drawer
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
            onOpenThemes = onOpenThemes,
            onOpenHelp = onOpenHelp,
            onToggleGyro = { viewModel.toggleGyro() },
            onToggleTouchpad = { viewModel.toggleTouchpad() },
            onToggleHaptics = { viewModel.setHapticsEnabled(!hapticsEnabled) },
            onSelectProfile = { viewModel.setProfile(it) }
        )
    }
}

@Composable
private fun ConsoleSpecialFeatureBar(
    profile: ControllerProfile,
    accent: Color,
    isGyroEnabled: Boolean,
    turboEnabled: Boolean,
    micMuted: Boolean,
    onWiiShake: () -> Unit,
    onZeroGyro: () -> Unit,
    onToggleTurbo: () -> Unit,
    onToggleMicMute: () -> Unit,
    onCaptureOrTv: () -> Unit
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        when (profile) {
            ControllerProfile.WII -> {
                SpecialPill("SHAKE", Color(0xFF38BDF8), active = true, onClick = onWiiShake)
                if (isGyroEnabled) SpecialPill("ZERO GYRO", accent, active = false, onClick = onZeroGyro)
            }
            ControllerProfile.WII_U -> {
                SpecialPill("TV / VIEW", accent, active = false, onClick = onCaptureOrTv)
                if (isGyroEnabled) SpecialPill("ZERO GYRO", accent, active = false, onClick = onZeroGyro)
            }
            ControllerProfile.SWITCH -> {
                SpecialPill("CAPTURE", accent, active = false, onClick = onCaptureOrTv)
                if (isGyroEnabled) SpecialPill("ZERO GYRO", accent, active = false, onClick = onZeroGyro)
            }
            ControllerProfile.SNES -> {
                SpecialPill(
                    label = if (turboEnabled) "TURBO ON" else "TURBO",
                    accent = Color(0xFFFACC15),
                    active = turboEnabled,
                    onClick = onToggleTurbo
                )
            }
            ControllerProfile.PLAYSTATION -> {
                SpecialPill(
                    label = if (micMuted) "MIC MUTED" else "MIC LIVE",
                    accent = if (micMuted) Color(0xFFFF9800) else accent,
                    active = micMuted,
                    onClick = onToggleMicMute
                )
                if (isGyroEnabled) SpecialPill("ZERO GYRO", accent, active = false, onClick = onZeroGyro)
            }
            ControllerProfile.XBOX -> {
                SpecialPill("SHARE", accent, active = false, onClick = onCaptureOrTv)
            }
            ControllerProfile.NINTENDO_3DS -> {
                if (isGyroEnabled) SpecialPill("ZERO GYRO", accent, active = false, onClick = onZeroGyro)
            }
            else -> {
                if (isGyroEnabled) SpecialPill("ZERO GYRO", accent, active = false, onClick = onZeroGyro)
            }
        }
    }
}

@Composable
private fun SpecialPill(
    label: String,
    accent: Color,
    active: Boolean,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(if (active) accent.copy(alpha = 0.30f) else Color.White.copy(alpha = 0.06f))
            .border(1.dp, if (active) accent else Color.White.copy(alpha = 0.16f), RoundedCornerShape(50))
            .clickable { onClick() }
            .padding(horizontal = 9.dp, vertical = 4.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = if (active) Color.White else Color.White.copy(alpha = 0.72f),
            fontSize = 9.sp,
            fontWeight = FontWeight.ExtraBold,
            letterSpacing = 0.7.sp
        )
    }
}
