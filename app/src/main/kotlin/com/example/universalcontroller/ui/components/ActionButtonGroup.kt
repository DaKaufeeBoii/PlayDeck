package com.example.universalcontroller.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.universalcontroller.model.ControllerButtons
import com.example.universalcontroller.model.ControllerProfile

@Composable
fun ActionButtonGroup(
    modifier: Modifier = Modifier,
    size: Dp = 155.dp,
    profile: ControllerProfile = ControllerProfile.XBOX,
    onButtonChange: (buttonMask: Int, pressed: Boolean) -> Unit
) {
    val labels = profile.buttonLabels
    val buttonSize = size * 0.315f
    val offsetDist = size * 0.325f

    val southColor = when (profile) {
        ControllerProfile.XBOX -> Color(0xFF22C55E)
        ControllerProfile.PLAYSTATION -> Color(0xFF38A1FF)
        ControllerProfile.SWITCH -> Color(0xFF00C3E3)
        ControllerProfile.UNIVERSAL -> profile.accentColor
    }
    val eastColor = when (profile) {
        ControllerProfile.XBOX -> Color(0xFFEF4444)
        ControllerProfile.PLAYSTATION -> Color(0xFFF43F5E)
        ControllerProfile.SWITCH -> Color(0xFFE60012)
        ControllerProfile.UNIVERSAL -> profile.primaryColor
    }
    val westColor = when (profile) {
        ControllerProfile.XBOX -> Color(0xFF3B82F6)
        ControllerProfile.PLAYSTATION -> Color(0xFFEC4899)
        ControllerProfile.SWITCH -> Color(0xFF00C3E3)
        ControllerProfile.UNIVERSAL -> profile.accentColor
    }
    val northColor = when (profile) {
        ControllerProfile.XBOX -> Color(0xFFFACC15)
        ControllerProfile.PLAYSTATION -> Color(0xFF22C55E)
        ControllerProfile.SWITCH -> Color(0xFFE60012)
        ControllerProfile.UNIVERSAL -> profile.primaryColor
    }

    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        ActionSingleButton(
            modifier = Modifier.offset(y = offsetDist),
            label = labels.south,
            size = buttonSize,
            accentColor = southColor,
            mask = ControllerButtons.BTN_A,
            onPress = onButtonChange
        )
        ActionSingleButton(
            modifier = Modifier.offset(x = offsetDist),
            label = labels.east,
            size = buttonSize,
            accentColor = eastColor,
            mask = ControllerButtons.BTN_B,
            onPress = onButtonChange
        )
        ActionSingleButton(
            modifier = Modifier.offset(x = -offsetDist),
            label = labels.west,
            size = buttonSize,
            accentColor = westColor,
            mask = ControllerButtons.BTN_X,
            onPress = onButtonChange
        )
        ActionSingleButton(
            modifier = Modifier.offset(y = -offsetDist),
            label = labels.north,
            size = buttonSize,
            accentColor = northColor,
            mask = ControllerButtons.BTN_Y,
            onPress = onButtonChange
        )
    }
}

@Composable
fun ActionSingleButton(
    modifier: Modifier = Modifier,
    label: String,
    size: Dp,
    accentColor: Color,
    mask: Int,
    onPress: (buttonMask: Int, pressed: Boolean) -> Unit,
    shape: Shape = CircleShape
) {
    var isPressed by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.89f else 1f,
        animationSpec = tween(75),
        label = "btnScale"
    )

    Box(
        modifier = modifier
            .size(size)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .shadow(
                elevation = if (isPressed) 14.dp else 5.dp,
                shape = shape,
                ambientColor = if (isPressed) accentColor else Color.Black,
                spotColor = if (isPressed) accentColor else Color.Black
            )
            .clip(shape)
            .background(
                Brush.radialGradient(
                    colors = if (isPressed) {
                        listOf(accentColor.copy(alpha = 0.82f), Color(0xFF1F2430))
                    } else {
                        listOf(Color(0xFF282E3A), Color(0xFF12161E))
                    }
                )
            )
            .border(
                width = if (isPressed) 2.dp else 1.5.dp,
                color = if (isPressed) Color.White.copy(alpha = 0.85f) else accentColor.copy(alpha = 0.52f),
                shape = shape
            )
            .pointerInput(mask) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    down.consume()
                    isPressed = true
                    onPress(mask, true)
                    try {
                        val pointerId = down.id
                        while (true) {
                            val event = awaitPointerEvent(PointerEventPass.Main)
                            val change = event.changes.firstOrNull { it.id == pointerId } ?: break
                            if (!change.pressed) {
                                change.consume()
                                break
                            }
                        }
                    } finally {
                        isPressed = false
                        onPress(mask, false)
                    }
                }
            },
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = if (isPressed) Color.White else accentColor,
            fontSize = if (label.length > 1) {
                (size.value * 0.24f).coerceIn(9f, 13f).sp
            } else {
                (size.value * 0.38f).coerceIn(12f, 20f).sp
            },
            fontWeight = FontWeight.ExtraBold
        )
    }
}
