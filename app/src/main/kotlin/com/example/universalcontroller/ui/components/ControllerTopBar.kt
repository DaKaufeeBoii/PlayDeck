package com.example.universalcontroller.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.ScreenRotation
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.universalcontroller.model.ControllerButtons
import com.example.universalcontroller.model.ControllerProfile

@Composable
fun ControllerTopBar(
    modifier: Modifier = Modifier,
    activeProfile: ControllerProfile,
    isConnected: Boolean,
    latencyMs: Int,
    isGyroEnabled: Boolean,
    showTouchpad: Boolean,
    onOpenGuide: () -> Unit,
    onGyroToggle: () -> Unit,
    onTouchpadToggle: () -> Unit,
    onSettingsClick: () -> Unit
) {
    Row(
        modifier = modifier
            .height(38.dp)
            .clip(RoundedCornerShape(50))
            .background(Color(0xFF10151E).copy(alpha = 0.86f))
            .border(1.dp, activeProfile.accentColor.copy(alpha = 0.28f), RoundedCornerShape(50))
            .padding(horizontal = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Guide / Hub Menu button
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(50))
                .background(activeProfile.primaryColor.copy(alpha = 0.26f))
                .border(1.dp, activeProfile.accentColor.copy(alpha = 0.45f), RoundedCornerShape(50))
                .clickable { onOpenGuide() }
                .padding(horizontal = 9.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Apps,
                contentDescription = "Console Guide",
                tint = activeProfile.accentColor,
                modifier = Modifier.size(14.dp)
            )
            Text(
                text = activeProfile.shortName,
                color = Color.White,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(end = 2.dp)
            )
        }

        // Connection status capsule
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(50))
                .background(Color.White.copy(alpha = 0.06f))
                .clickable { onSettingsClick() }
                .padding(horizontal = 8.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(if (isConnected) Color(0xFF00E676) else Color(0xFFFFB74D))
            )
            Text(
                text = if (isConnected) "${latencyMs}ms" else "Connect",
                color = Color.White.copy(alpha = 0.88f),
                fontSize = 10.sp,
                fontWeight = FontWeight.SemiBold
            )
        }

        // Gyro Quick Toggle
        Box(
            modifier = Modifier
                .size(28.dp)
                .clip(CircleShape)
                .background(
                    if (isGyroEnabled) activeProfile.primaryColor.copy(alpha = 0.55f)
                    else Color.White.copy(alpha = 0.06f)
                )
                .clickable { onGyroToggle() },
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.ScreenRotation,
                contentDescription = "Gyro Aiming",
                tint = if (isGyroEnabled) Color.White else Color.White.copy(alpha = 0.45f),
                modifier = Modifier.size(14.dp)
            )
        }

        // Touch Screen / Pad Toggle
        Box(
            modifier = Modifier
                .size(28.dp)
                .clip(CircleShape)
                .background(
                    if (showTouchpad) activeProfile.accentColor.copy(alpha = 0.45f)
                    else Color.White.copy(alpha = 0.06f)
                )
                .clickable { onTouchpadToggle() },
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.TouchApp,
                contentDescription = "Touch Screen",
                tint = if (showTouchpad) Color.White else Color.White.copy(alpha = 0.45f),
                modifier = Modifier.size(14.dp)
            )
        }

        // Settings Gear
        Box(
            modifier = Modifier
                .size(28.dp)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.06f))
                .clickable { onSettingsClick() },
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.Settings,
                contentDescription = "Settings",
                tint = Color.White.copy(alpha = 0.9f),
                modifier = Modifier.size(14.dp)
            )
        }
    }
}

@Composable
fun SystemBridgeRow(
    profile: ControllerProfile,
    onSystemButtonChange: (buttonMask: Int, pressed: Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            SystemButton(
                label = profile.buttonLabels.select,
                accentColor = profile.accentColor,
                mask = ControllerButtons.BTN_BACK,
                onPress = onSystemButtonChange
            )

            GuideButton(
                label = profile.buttonLabels.guide,
                primaryColor = profile.primaryColor,
                accentColor = profile.accentColor,
                isN64Start = false,
                mask = ControllerButtons.BTN_GUIDE,
                onPress = onSystemButtonChange
            )

            SystemButton(
                label = profile.buttonLabels.start,
                accentColor = if (profile == ControllerProfile.N64) Color(0xFFE53935) else profile.accentColor,
                isHighlighted = profile == ControllerProfile.N64,
                mask = ControllerButtons.BTN_START,
                onPress = onSystemButtonChange
            )
        }

        // Iconic Wii 4-LED Player Indicator Bar
        if (profile == ControllerProfile.WII) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                for (i in 0..3) {
                    Box(
                        modifier = Modifier
                            .size(width = 10.dp, height = 4.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(if (i == 0) Color(0xFF38BDF8) else Color.White.copy(alpha = 0.16f))
                    )
                }
            }
        }
    }
}

@Composable
fun SystemButton(
    label: String,
    accentColor: Color,
    mask: Int,
    onPress: (buttonMask: Int, pressed: Boolean) -> Unit,
    isHighlighted: Boolean = false
) {
    var pressed by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(50)

    Box(
        modifier = Modifier
            .clip(shape)
            .background(
                when {
                    pressed -> accentColor.copy(alpha = 0.65f)
                    isHighlighted -> accentColor.copy(alpha = 0.35f)
                    else -> Color(0xFF1A202C).copy(alpha = 0.9f)
                }
            )
            .border(
                1.dp,
                if (pressed || isHighlighted) accentColor else Color.White.copy(alpha = 0.16f),
                shape
            )
            .pointerInput(mask) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    down.consume()
                    pressed = true
                    onPress(mask, true)
                    val id = down.id
                    while (true) {
                        val event = awaitPointerEvent(PointerEventPass.Main)
                        val ch = event.changes.firstOrNull { it.id == id } ?: break
                        if (!ch.pressed) {
                            ch.consume()
                            break
                        }
                    }
                    pressed = false
                    onPress(mask, false)
                }
            }
            .padding(horizontal = 11.dp, vertical = 5.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = Color.White,
            fontSize = 10.sp,
            fontWeight = FontWeight.ExtraBold,
            letterSpacing = 0.5.sp
        )
    }
}

@Composable
fun GuideButton(
    label: String,
    primaryColor: Color,
    accentColor: Color,
    isN64Start: Boolean = false,
    mask: Int,
    onPress: (buttonMask: Int, pressed: Boolean) -> Unit
) {
    var pressed by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .size(36.dp)
            .shadow(
                elevation = if (pressed) 12.dp else 6.dp,
                shape = CircleShape,
                ambientColor = accentColor,
                spotColor = accentColor
            )
            .clip(CircleShape)
            .background(
                Brush.radialGradient(
                    colors = if (pressed) {
                        listOf(accentColor, primaryColor)
                    } else {
                        listOf(primaryColor.copy(alpha = 0.95f), Color(0xFF101620))
                    }
                )
            )
            .border(1.5.dp, Color.White.copy(alpha = if (pressed) 0.9f else 0.42f), CircleShape)
            .pointerInput(mask) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    down.consume()
                    pressed = true
                    onPress(mask, true)
                    val id = down.id
                    while (true) {
                        val event = awaitPointerEvent(PointerEventPass.Main)
                        val ch = event.changes.firstOrNull { it.id == id } ?: break
                        if (!ch.pressed) {
                            ch.consume()
                            break
                        }
                    }
                    pressed = false
                    onPress(mask, false)
                }
            },
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = Color.White,
            fontSize = if (label.length > 3) 8.sp else 10.sp,
            fontWeight = FontWeight.Black
        )
    }
}
