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
import androidx.compose.foundation.shape.RoundedCornerShape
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
import com.example.universalcontroller.viewmodel.CButtonDir

@Composable
fun ActionButtonGroup(
    modifier: Modifier = Modifier,
    size: Dp = 155.dp,
    profile: ControllerProfile = ControllerProfile.XBOX,
    onButtonChange: (buttonMask: Int, pressed: Boolean) -> Unit,
    onCButtonChange: (dir: CButtonDir, pressed: Boolean) -> Unit = { _, _ -> }
) {
    when (profile) {
        ControllerProfile.GAMECUBE -> GameCubeActionGroup(size, onButtonChange, modifier)
        ControllerProfile.N64 -> N64ActionGroup(size, onButtonChange, onCButtonChange, modifier)
        ControllerProfile.WII -> WiiActionGroup(size, onButtonChange, modifier)
        else -> DiamondActionGroup(size, profile, onButtonChange, modifier)
    }
}

@Composable
private fun DiamondActionGroup(
    size: Dp,
    profile: ControllerProfile,
    onButtonChange: (Int, Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val labels = profile.buttonLabels
    val buttonSize = size * 0.315f
    val offsetDist = size * 0.325f

    val southColor = when (profile) {
        ControllerProfile.XBOX -> Color(0xFF22C55E)
        ControllerProfile.PLAYSTATION -> Color(0xFF38A1FF)
        ControllerProfile.SWITCH -> Color(0xFF00C3E3)
        ControllerProfile.WII_U -> Color(0xFF29D4FF)
        ControllerProfile.SNES -> Color(0xFFFACC15) // SFC Yellow B
        ControllerProfile.NINTENDO_3DS -> Color(0xFFFACC15)
        ControllerProfile.UNIVERSAL -> profile.accentColor
        else -> profile.accentColor
    }
    val eastColor = when (profile) {
        ControllerProfile.XBOX -> Color(0xFFEF4444)
        ControllerProfile.PLAYSTATION -> Color(0xFFF43F5E)
        ControllerProfile.SWITCH -> Color(0xFFE60012)
        ControllerProfile.WII_U -> Color(0xFF009AC7)
        ControllerProfile.SNES -> Color(0xFFEF4444) // SFC Red A
        ControllerProfile.NINTENDO_3DS -> Color(0xFFEF4444)
        ControllerProfile.UNIVERSAL -> profile.primaryColor
        else -> profile.primaryColor
    }
    val westColor = when (profile) {
        ControllerProfile.XBOX -> Color(0xFF3B82F6)
        ControllerProfile.PLAYSTATION -> Color(0xFFEC4899)
        ControllerProfile.SWITCH -> Color(0xFF00C3E3)
        ControllerProfile.WII_U -> Color(0xFF29D4FF)
        ControllerProfile.SNES -> Color(0xFF22C55E) // SFC Green Y
        ControllerProfile.NINTENDO_3DS -> Color(0xFF22C55E)
        ControllerProfile.UNIVERSAL -> profile.accentColor
        else -> profile.accentColor
    }
    val northColor = when (profile) {
        ControllerProfile.XBOX -> Color(0xFFFACC15)
        ControllerProfile.PLAYSTATION -> Color(0xFF22C55E)
        ControllerProfile.SWITCH -> Color(0xFFE60012)
        ControllerProfile.WII_U -> Color(0xFF009AC7)
        ControllerProfile.SNES -> Color(0xFF3B82F6) // SFC Blue X
        ControllerProfile.NINTENDO_3DS -> Color(0xFF3B82F6)
        ControllerProfile.UNIVERSAL -> profile.primaryColor
        else -> profile.primaryColor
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
private fun GameCubeActionGroup(
    size: Dp,
    onButtonChange: (Int, Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    // Iconic GameCube asymmetric cluster: Giant Green A, tucked Red B, Kidney Silver X & Y
    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        // Large center Green A
        ActionSingleButton(
            modifier = Modifier.offset(x = (-size * 0.03f), y = (size * 0.04f)),
            label = "A",
            size = size * 0.42f,
            accentColor = Color(0xFF10B981),
            filledTint = Color(0xFF065F46),
            mask = ControllerButtons.BTN_A,
            onPress = onButtonChange
        )
        // Smaller Red B tucked lower-left
        ActionSingleButton(
            modifier = Modifier.offset(x = (-size * 0.34f), y = (size * 0.24f)),
            label = "B",
            size = size * 0.27f,
            accentColor = Color(0xFFEF4444),
            filledTint = Color(0xFF7F1D1D),
            mask = ControllerButtons.BTN_B,
            onPress = onButtonChange
        )
        // Curved/pill Silver X on right
        ActionSingleButton(
            modifier = Modifier.offset(x = (size * 0.32f), y = (-size * 0.06f)),
            label = "X",
            size = size * 0.28f,
            widthOverride = size * 0.24f,
            heightOverride = size * 0.34f,
            shape = RoundedCornerShape(50),
            accentColor = Color(0xFFE2E8F0),
            mask = ControllerButtons.BTN_X,
            onPress = onButtonChange
        )
        // Curved/pill Silver Y on top
        ActionSingleButton(
            modifier = Modifier.offset(x = (-size * 0.08f), y = (-size * 0.31f)),
            label = "Y",
            size = size * 0.28f,
            widthOverride = size * 0.36f,
            heightOverride = size * 0.24f,
            shape = RoundedCornerShape(50),
            accentColor = Color(0xFFE2E8F0),
            mask = ControllerButtons.BTN_Y,
            onPress = onButtonChange
        )
    }
}

@Composable
private fun N64ActionGroup(
    size: Dp,
    onButtonChange: (Int, Boolean) -> Unit,
    onCButtonChange: (CButtonDir, Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    // Authentic N64: 4 Yellow C-Buttons upper-right + Blue A & Green B lower-left
    val cSize = size * 0.22f
    val cCenterX = size * 0.14f
    val cCenterY = -size * 0.18f
    val cSpread = size * 0.21f

    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        // Blue A (bottom-left)
        ActionSingleButton(
            modifier = Modifier.offset(x = (-size * 0.26f), y = (size * 0.24f)),
            label = "A",
            size = size * 0.31f,
            accentColor = Color(0xFF3B82F6),
            filledTint = Color(0xFF1E3A8A),
            mask = ControllerButtons.BTN_A,
            onPress = onButtonChange
        )
        // Green B (mid-left)
        ActionSingleButton(
            modifier = Modifier.offset(x = (-size * 0.34f), y = (-size * 0.08f)),
            label = "B",
            size = size * 0.29f,
            accentColor = Color(0xFF10B981),
            filledTint = Color(0xFF065F46),
            mask = ControllerButtons.BTN_B,
            onPress = onButtonChange
        )

        // 4-Way Yellow C-Button Diamond
        CButtonNode(
            modifier = Modifier.offset(x = cCenterX, y = cCenterY - cSpread),
            label = "▲",
            size = cSize,
            onPressChange = { onCButtonChange(CButtonDir.UP, it) }
        )
        CButtonNode(
            modifier = Modifier.offset(x = cCenterX, y = cCenterY + cSpread),
            label = "▼",
            size = cSize,
            onPressChange = { onCButtonChange(CButtonDir.DOWN, it) }
        )
        CButtonNode(
            modifier = Modifier.offset(x = cCenterX - cSpread, y = cCenterY),
            label = "◀",
            size = cSize,
            onPressChange = { onCButtonChange(CButtonDir.LEFT, it) }
        )
        CButtonNode(
            modifier = Modifier.offset(x = cCenterX + cSpread, y = cCenterY),
            label = "▶",
            size = cSize,
            onPressChange = { onCButtonChange(CButtonDir.RIGHT, it) }
        )
    }
}

@Composable
private fun WiiActionGroup(
    size: Dp,
    onButtonChange: (Int, Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    // Iconic Wii Remote cluster: Big glowing A dome + B Trigger + 1 & 2 buttons
    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        ActionSingleButton(
            modifier = Modifier.offset(x = (-size * 0.08f), y = (-size * 0.14f)),
            label = "A",
            size = size * 0.42f,
            accentColor = Color(0xFF38BDF8),
            filledTint = Color(0xFF0369A1),
            mask = ControllerButtons.BTN_A,
            onPress = onButtonChange
        )
        ActionSingleButton(
            modifier = Modifier.offset(x = (size * 0.30f), y = (-size * 0.14f)),
            label = "B",
            size = size * 0.30f,
            accentColor = Color(0xFFE2E8F0),
            mask = ControllerButtons.BTN_B,
            onPress = onButtonChange
        )
        ActionSingleButton(
            modifier = Modifier.offset(x = (-size * 0.18f), y = (size * 0.28f)),
            label = "1",
            size = size * 0.27f,
            accentColor = Color(0xFF7CE8FF),
            mask = ControllerButtons.BTN_X,
            onPress = onButtonChange
        )
        ActionSingleButton(
            modifier = Modifier.offset(x = (size * 0.16f), y = (size * 0.28f)),
            label = "2",
            size = size * 0.27f,
            accentColor = Color(0xFF7CE8FF),
            mask = ControllerButtons.BTN_Y,
            onPress = onButtonChange
        )
    }
}

@Composable
private fun CButtonNode(
    modifier: Modifier = Modifier,
    label: String,
    size: Dp,
    onPressChange: (Boolean) -> Unit
) {
    var isPressed by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(if (isPressed) 0.88f else 1f, tween(80), label = "cScale")
    val yellow = Color(0xFFF6C300)

    Box(
        modifier = modifier
            .size(size)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .shadow(if (isPressed) 10.dp else 4.dp, CircleShape, ambientColor = yellow, spotColor = yellow)
            .clip(CircleShape)
            .background(
                Brush.radialGradient(
                    colors = if (isPressed) listOf(Color(0xFFFEF08A), yellow)
                    else listOf(yellow, Color(0xFFB45309))
                )
            )
            .border(1.4.dp, Color.White.copy(alpha = if (isPressed) 0.85f else 0.35f), CircleShape)
            .pointerInput(label) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    down.consume()
                    isPressed = true
                    onPressChange(true)
                    val id = down.id
                    while (true) {
                        val event = awaitPointerEvent(PointerEventPass.Main)
                        val change = event.changes.firstOrNull { it.id == id } ?: break
                        if (!change.pressed) {
                            change.consume()
                            break
                        }
                    }
                    isPressed = false
                    onPressChange(false)
                }
            },
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = Color(0xFF1E1B0C),
            fontSize = 11.sp,
            fontWeight = FontWeight.Black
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
    filledTint: Color? = null,
    widthOverride: Dp? = null,
    heightOverride: Dp? = null,
    shape: Shape = CircleShape
) {
    var isPressed by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.89f else 1f,
        animationSpec = tween(75),
        label = "btnScale"
    )

    val w = widthOverride ?: size
    val h = heightOverride ?: size

    Box(
        modifier = modifier
            .size(width = w, height = h)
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
                    colors = when {
                        isPressed -> listOf(accentColor.copy(alpha = 0.82f), filledTint ?: Color(0xFF1F2430))
                        filledTint != null -> listOf(filledTint.copy(alpha = 0.85f), Color(0xFF131720))
                        else -> listOf(Color(0xFF282E3A), Color(0xFF12161E))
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
                    val pointerId = down.id
                    while (true) {
                        val event = awaitPointerEvent(PointerEventPass.Main)
                        val change = event.changes.firstOrNull { it.id == pointerId } ?: break
                        if (!change.pressed) {
                            change.consume()
                            break
                        }
                    }
                    isPressed = false
                    onPress(mask, false)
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
