package com.example.universalcontroller.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

@Composable
fun ThumbStick(
    modifier: Modifier = Modifier,
    size: Dp = 126.dp,
    label: String = "L",
    accentColor: Color = Color(0xFF107C10),
    capColor: Color? = null,
    isOctagonalGate: Boolean = false,
    isCirclePad: Boolean = false,
    deadzone: Float = 0.06f,
    onValueChange: (x: Float, y: Float) -> Unit,
    onClick: () -> Unit = {}
) {
    var thumbOffset by remember { mutableStateOf(Offset.Zero) }
    var isActive by remember { mutableStateOf(false) }
    var lastTapUpMs by remember { mutableStateOf(0L) }

    Box(
        modifier = modifier
            .size(size)
            .pointerInput(size, deadzone) {
                val center = Offset(this.size.width / 2f, this.size.height / 2f)
                val maxRadius = min(this.size.width, this.size.height) / 2f
                val thumbRadius = maxRadius * 0.40f
                val maxDist = (maxRadius - thumbRadius).coerceAtLeast(1f)

                fun emitFromPos(pos: Offset) {
                    val delta = pos - center
                    val dist = delta.getDistance()
                    val clampedDist = min(dist, maxDist)
                    val angle = atan2(delta.y, delta.x)
                    thumbOffset = Offset(cos(angle) * clampedDist, sin(angle) * clampedDist)

                    val normDist = clampedDist / maxDist
                    if (normDist < deadzone) {
                        onValueChange(0f, 0f)
                    } else {
                        val scaled = (normDist - deadzone) / (1f - deadzone)
                        val nx = (cos(angle) * scaled).coerceIn(-1f, 1f)
                        val ny = (-sin(angle) * scaled).coerceIn(-1f, 1f)
                        onValueChange(nx, ny)
                    }
                }

                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    down.consume()
                    isActive = true
                    emitFromPos(down.position)

                    val now = System.currentTimeMillis()
                    if (now - lastTapUpMs < 260L) {
                        onClick()
                    }

                    val pointerId = down.id
                    while (true) {
                        val event = awaitPointerEvent(PointerEventPass.Main)
                        val change = event.changes.firstOrNull { it.id == pointerId } ?: break
                        if (!change.pressed) {
                            change.consume()
                            break
                        }
                        change.consume()
                        emitFromPos(change.position)
                    }

                    lastTapUpMs = System.currentTimeMillis()
                    isActive = false
                    thumbOffset = Offset.Zero
                    onValueChange(0f, 0f)
                }
            },
        contentAlignment = Alignment.Center
    ) {
        // Sculpted Analog Gate Well
        Canvas(modifier = Modifier.fillMaxSize()) {
            val center = Offset(this.size.width / 2f, this.size.height / 2f)
            val radius = this.size.minDimension / 2f - 3.dp.toPx()

            // Outer recessed well
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFF0A0D12), Color(0xFF1A1F29), Color(0xFF11151C)),
                    center = center,
                    radius = radius
                ),
                radius = radius,
                center = center
            )

            // Active glow ring
            drawCircle(
                color = if (isActive) accentColor.copy(alpha = 0.85f) else accentColor.copy(alpha = 0.28f),
                radius = radius,
                center = center,
                style = Stroke(width = if (isActive) 2.6.dp.toPx() else 1.5.dp.toPx())
            )

            if (isOctagonalGate) {
                drawOctagonRing(
                    center = center,
                    radius = radius * 0.84f,
                    color = if (isActive) accentColor.copy(alpha = 0.7f) else Color.White.copy(alpha = 0.28f),
                    strokeWidthPx = 2.dp.toPx()
                )
            } else {
                // Subtle inner concentric precision guide
                drawCircle(
                    color = Color.White.copy(alpha = 0.08f),
                    radius = radius * 0.65f,
                    center = center,
                    style = Stroke(width = 1.dp.toPx())
                )
            }

            // Cardinal tick marks
            val tickLen = 7.dp.toPx()
            val inset = 5.dp.toPx()
            val tickColor = if (isActive) accentColor.copy(alpha = 0.65f) else Color.White.copy(alpha = 0.16f)
            drawLine(tickColor, Offset(center.x, center.y - radius + inset), Offset(center.x, center.y - radius + inset + tickLen), 1.6.dp.toPx())
            drawLine(tickColor, Offset(center.x, center.y + radius - inset - tickLen), Offset(center.x, center.y + radius - inset), 1.6.dp.toPx())
            drawLine(tickColor, Offset(center.x - radius + inset, center.y), Offset(center.x - radius + inset + tickLen, center.y), 1.6.dp.toPx())
            drawLine(tickColor, Offset(center.x + radius - inset - tickLen, center.y), Offset(center.x + radius - inset, center.y), 1.6.dp.toPx())
        }

        // Tactile Stick Cap
        val capSize = if (isCirclePad) size * 0.54f else size * 0.46f
        val primaryCap = capColor ?: if (isCirclePad) Color(0xFFCBD5E1) else Color(0xFF333B4A)
        val innerCap = if (capColor != null) {
            capColor.copy(alpha = 0.72f)
        } else if (isCirclePad) {
            Color(0xFF94A3B8)
        } else {
            Color(0xFF171B24)
        }

        Box(
            modifier = Modifier
                .offset { IntOffset(thumbOffset.x.toInt(), thumbOffset.y.toInt()) }
                .size(capSize)
                .shadow(
                    elevation = if (isActive) 12.dp else 6.dp,
                    shape = CircleShape,
                    ambientColor = if (isActive) accentColor else Color.Black,
                    spotColor = if (isActive) accentColor else Color.Black
                )
                .clip(CircleShape)
                .background(
                    Brush.radialGradient(
                        colors = listOf(primaryCap, innerCap)
                    )
                )
                .border(
                    width = 1.6.dp,
                    color = if (isActive) accentColor else Color.White.copy(alpha = 0.24f),
                    shape = CircleShape
                ),
            contentAlignment = Alignment.Center
        ) {
            // Inner concave ring texture
            Box(
                modifier = Modifier
                    .size(capSize * 0.68f)
                    .clip(CircleShape)
                    .border(1.dp, Color.White.copy(alpha = 0.12f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = label,
                    color = if (isCirclePad || capColor != null) Color(0xFF0F172A) else Color.White.copy(alpha = 0.88f),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            }
        }
    }
}
