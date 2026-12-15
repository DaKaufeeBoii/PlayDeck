package com.example.universalcontroller.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.universalcontroller.model.ControllerProfile

@Composable
fun TouchpadSurface(
    modifier: Modifier = Modifier,
    profile: ControllerProfile = ControllerProfile.PLAYSTATION,
    accentColor: Color = profile.accentColor,
    width: Dp = 196.dp,
    height: Dp = 112.dp,
    onTouchpadChange: (x: Float, y: Float, active: Boolean, clicked: Boolean) -> Unit,
    onPointerVector: (x: Float, y: Float) -> Unit = { _, _ -> }
) {
    var touchPos by remember { mutableStateOf<Offset?>(null) }
    var lastTapMs by remember { mutableStateOf(0L) }

    val surfaceTitle = when (profile) {
        ControllerProfile.WII_U -> "WII U GAMEPAD LCD"
        ControllerProfile.WII -> "WII IR POINTER PAD"
        ControllerProfile.NINTENDO_3DS -> "3DS BOTTOM TOUCH LCD"
        ControllerProfile.PLAYSTATION -> "DUALSENSE TOUCHPAD"
        else -> "TOUCHPAD / TRACKPAD"
    }

    val surfaceHint = when (profile) {
        ControllerProfile.WII -> "Drag to aim IR cursor"
        ControllerProfile.WII_U, ControllerProfile.NINTENDO_3DS -> "Tap / drag · Double-tap click"
        else -> "Trackpad · Double-tap click"
    }

    val shape = RoundedCornerShape(16.dp)

    Box(
        modifier = modifier
            .width(width)
            .height(height)
            .clip(shape)
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFF141A24),
                        Color(0xFF0B0E14)
                    )
                )
            )
            .border(
                width = 1.5.dp,
                color = if (touchPos != null) accentColor else accentColor.copy(alpha = 0.42f),
                shape = shape
            )
            .pointerInput(profile) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    down.consume()
                    val now = System.currentTimeMillis()
                    val isClick = (now - lastTapMs) < 260L

                    fun update(pos: Offset, clicked: Boolean) {
                        val nx = (pos.x / this.size.width.toFloat()).coerceIn(0f, 1f)
                        val ny = (pos.y / this.size.height.toFloat()).coerceIn(0f, 1f)
                        touchPos = Offset(
                            pos.x.coerceIn(0f, this.size.width.toFloat()),
                            pos.y.coerceIn(0f, this.size.height.toFloat())
                        )
                        onTouchpadChange(nx, ny, true, clicked)
                        if (profile == ControllerProfile.WII) {
                            onPointerVector(((nx - 0.5f) * 2f).coerceIn(-1f, 1f), ((0.5f - ny) * 2f).coerceIn(-1f, 1f))
                        }
                    }

                    update(down.position, isClick)
                    val id = down.id
                    while (true) {
                        val event = awaitPointerEvent(PointerEventPass.Main)
                        val change = event.changes.firstOrNull { it.id == id } ?: break
                        if (!change.pressed) {
                            change.consume()
                            break
                        }
                        change.consume()
                        update(change.position, isClick)
                    }

                    lastTapMs = System.currentTimeMillis()
                    touchPos = null
                    onTouchpadChange(0f, 0f, false, false)
                    if (profile == ControllerProfile.WII) {
                        onPointerVector(0f, 0f)
                    }
                }
            }
    ) {
        // Precision grid + reticle lines
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cols = 6
            val rows = 4
            for (c in 1 until cols) {
                val x = (this.size.width / cols) * c
                drawLine(Color.White.copy(alpha = 0.045f), Offset(x, 0f), Offset(x, this.size.height), 1.dp.toPx())
            }
            for (r in 1 until rows) {
                val y = (this.size.height / rows) * r
                drawLine(Color.White.copy(alpha = 0.045f), Offset(0f, y), Offset(this.size.width, y), 1.dp.toPx())
            }
            touchPos?.let { p ->
                drawLine(accentColor.copy(alpha = 0.45f), Offset(p.x, 0f), Offset(p.x, this.size.height), 1.dp.toPx())
                drawLine(accentColor.copy(alpha = 0.45f), Offset(0f, p.y), Offset(this.size.width, p.y), 1.dp.toPx())
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = surfaceTitle,
                    color = accentColor.copy(alpha = 0.85f),
                    fontSize = 9.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 0.9.sp
                )
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(if (touchPos != null) Color(0xFF00E676) else accentColor.copy(alpha = 0.4f))
                )
            }

            Text(
                text = surfaceHint,
                color = Color.White.copy(alpha = 0.36f),
                fontSize = 9.sp,
                fontWeight = FontWeight.Medium
            )
        }

        touchPos?.let { pos ->
            Box(
                modifier = Modifier
                    .offset { IntOffset((pos.x - 14.dp.toPx()).toInt(), (pos.y - 14.dp.toPx()).toInt()) }
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.radialGradient(
                            colors = listOf(Color.White.copy(alpha = 0.85f), accentColor.copy(alpha = 0.65f), Color.Transparent)
                        )
                    )
            )
        }
    }
}
