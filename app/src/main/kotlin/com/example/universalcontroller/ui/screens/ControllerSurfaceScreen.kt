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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.example.universalcontroller.model.ControllerButtons
import com.example.universalcontroller.model.ControllerLayoutStyle
import com.example.universalcontroller.model.ControllerProfile
import com.example.universalcontroller.ui.components.ActionButtonGroup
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
    val isGyroEnabled by viewModel.isGyroEnabled.collectAsState()
    val showTouchpad by viewModel.showTouchpad.collectAsState()
    val controllerState by viewModel.controllerState.collectAsState()
    val tuning by viewModel.tuning.collectAsState()

    val effectiveAccent = activeProfile.accentColor

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(activeProfile.surfaceColor)
    ) {
        val baseScale = min(maxWidth.value / 780f, maxHeight.value / 380f).coerceIn(0.75f, 1.15f)
        val scale = (baseScale * tuning.controlScale).coerceIn(0.65f, 1.35f)
        val stickSize = (112f * scale).dp
        val dpadSize = (114f * scale).dp
        val actionSize = (140f * scale).dp
        val shoulderHeight = (42f * scale).dp
        val shoulderWidth = (60f * scale).dp

        // Clean hardware ambient backdrop & edge accents
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(
                        activeProfile.glowColor.copy(alpha = 0.16f),
                        activeProfile.surfaceColor,
                        Color(0xFF04060A)
                    ),
                    center = Offset(size.width * 0.5f, size.height * 0.45f),
                    radius = size.width * 0.72f
                )
            )

            val inset = 8.dp.toPx()
            drawRoundRect(
                color = effectiveAccent.copy(alpha = 0.22f),
                topLeft = Offset(inset, inset),
                size = Size(size.width - inset * 2, size.height - inset * 2),
                cornerRadius = CornerRadius(24.dp.toPx(), 24.dp.toPx()),
                style = Stroke(width = 1.4.dp.toPx())
            )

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
                    val triggerPulse = maxOf(controllerState.leftTrigger, controllerState.rightTrigger)
                    val barAlpha = (0.48f + triggerPulse * 0.48f).coerceIn(0.45f, 0.96f)
                    drawLine(
                        color = Color(0xFF38A1FF).copy(alpha = barAlpha),
                        start = Offset(size.width * 0.34f, inset + 4.dp.toPx()),
                        end = Offset(size.width * 0.38f, size.height * 0.22f),
                        strokeWidth = 3.2.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                    drawLine(
                        color = Color(0xFF38A1FF).copy(alpha = barAlpha),
                        start = Offset(size.width * 0.66f, inset + 4.dp.toPx()),
                        end = Offset(size.width * 0.62f, size.height * 0.22f),
                        strokeWidth = 3.2.dp.toPx(),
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
            // TOP ROW: Left Shoulder | HUD Pill | Right Shoulder
            Row(
                modifier = Modifier.fillMaxWidth(),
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
                    onOpenGuide = { viewModel.returnToConsoleHub() },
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
                    .padding(bottom = 4.dp),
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
                                deadzone = tuning.stickDeadzone,
                                curveExponent = tuning.stickCurve.exponent,
                                onValueChange = { x, y -> viewModel.updateLeftStick(x, y) },
                                onClick = { viewModel.pulseButton(ControllerButtons.BTN_THUMB_L) }
                            )
                        }
                    }

                    ControllerLayoutStyle.ASYMMETRIC_XBOX -> {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy((14f * scale).dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            ThumbStick(
                                size = stickSize,
                                label = if (activeProfile.usesNintendoFaceOrder) "L" else "LS",
                                accentColor = effectiveAccent,
                                deadzone = tuning.stickDeadzone,
                                curveExponent = tuning.stickCurve.exponent,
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

                // CENTER DECK: System Bridge + Optional Touchpad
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
                        Spacer(modifier = Modifier.height((8f * scale).dp))
                        TouchpadSurface(
                            profile = activeProfile,
                            accentColor = effectiveAccent,
                            width = (174f * scale).dp,
                            height = (98f * scale).dp,
                            onTouchpadChange = { x, y, active, clicked ->
                                viewModel.updateTouchpad(x, y, active, clicked)
                            }
                        )
                    }
                }

                // RIGHT CLUSTER
                Row(
                    horizontalArrangement = Arrangement.spacedBy((14f * scale).dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ThumbStick(
                        size = stickSize,
                        label = when (activeProfile) {
                            ControllerProfile.PLAYSTATION -> "R3"
                            ControllerProfile.SWITCH -> "R"
                            else -> "RS"
                        },
                        accentColor = effectiveAccent,
                        deadzone = tuning.stickDeadzone,
                        curveExponent = tuning.stickCurve.exponent,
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
