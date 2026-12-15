package com.example.universalcontroller.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.atan2
import kotlin.math.sqrt

/**
 * Sculpted 8-way Cross D-Pad with instant multi-touch response and directional glow.
 */
@Composable
fun Dpad(
    modifier: Modifier = Modifier,
    size: Dp = 132.dp,
    accentColor: Color = Color(0xFF107C10),
    onDirectionChange: (up: Boolean, down: Boolean, left: Boolean, right: Boolean) -> Unit
) {
    var upActive by remember { mutableStateOf(false) }
    var downActive by remember { mutableStateOf(false) }
    var leftActive by remember { mutableStateOf(false) }
    var rightActive by remember { mutableStateOf(false) }

    fun updateDirection(offset: Offset, center: Offset, maxDist: Float) {
        val delta = offset - center
        val dist = sqrt(delta.x * delta.x + delta.y * delta.y)
        if (dist < maxDist * 0.14f || dist > maxDist * 1.45f) {
            if (upActive || downActive || leftActive || rightActive) {
                upActive = false
                downActive = false
                leftActive = false
                rightActive = false
                onDirectionChange(false, false, false, false)
            }
            return
        }

        val angle = Math.toDegrees(atan2(delta.y.toDouble(), delta.x.toDouble()))
        val u = angle in -157.5..-22.5
        val d = angle in 22.5..157.5
        val l = angle > 112.5 || angle < -112.5
        val r = angle in -67.5..67.5

        if (u != upActive || d != downActive || l != leftActive || r != rightActive) {
            upActive = u
            downActive = d
            leftActive = l
            rightActive = r
            onDirectionChange(u, d, l, r)
        }
    }

    Box(
        modifier = modifier
            .size(size)
            .pointerInput(size) {
                val center = Offset(this.size.width / 2f, this.size.height / 2f)
                val maxDist = this.size.width / 2f

                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    down.consume()
                    updateDirection(down.position, center, maxDist)
                    try {
                        val pointerId = down.id
                        while (true) {
                            val event = awaitPointerEvent(PointerEventPass.Main)
                            val change = event.changes.firstOrNull { it.id == pointerId } ?: break
                            if (!change.pressed) {
                                change.consume()
                                break
                            }
                            change.consume()
                            updateDirection(change.position, center, maxDist)
                        }
                    } finally {
                        upActive = false
                        downActive = false
                        leftActive = false
                        rightActive = false
                        onDirectionChange(false, false, false, false)
                    }
                }
            },
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = this.size.width
            val h = this.size.height
            val cx = w / 2f
            val cy = h / 2f
            val radius = this.size.minDimension / 2f - 2.dp.toPx()

            // Circular recessed D-Pad dish
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFF151922), Color(0xFF0A0D12)),
                    center = Offset(cx, cy),
                    radius = radius
                ),
                radius = radius,
                center = Offset(cx, cy)
            )
            drawCircle(
                color = accentColor.copy(alpha = if (upActive || downActive || leftActive || rightActive) 0.55f else 0.20f),
                radius = radius,
                center = Offset(cx, cy),
                style = Stroke(width = 1.5.dp.toPx())
            )

            // Cross arm dimensions
            val armThick = w * 0.31f
            val armSpan = w * 0.86f
            val corner = CornerRadius(7.dp.toPx(), 7.dp.toPx())

            // Horizontal bar
            drawRoundRect(
                brush = Brush.verticalGradient(listOf(Color(0xFF2D3443), Color(0xFF191D26))),
                topLeft = Offset(cx - armSpan / 2f, cy - armThick / 2f),
                size = Size(armSpan, armThick),
                cornerRadius = corner
            )
            // Vertical bar
            drawRoundRect(
                brush = Brush.horizontalGradient(listOf(Color(0xFF2D3443), Color(0xFF191D26))),
                topLeft = Offset(cx - armThick / 2f, cy - armSpan / 2f),
                size = Size(armThick, armSpan),
                cornerRadius = corner
            )

            // Subtle cross outline
            val crossPath = Path().apply {
                val hw = armThick / 2f
                val hs = armSpan / 2f
                moveTo(cx - hw, cy - hs)
                lineTo(cx + hw, cy - hs)
                lineTo(cx + hw, cy - hw)
                lineTo(cx + hs, cy - hw)
                lineTo(cx + hs, cy + hw)
                lineTo(cx + hw, cy + hw)
                lineTo(cx + hw, cy + hs)
                lineTo(cx - hw, cy + hs)
                lineTo(cx - hw, cy + hw)
                lineTo(cx - hs, cy + hw)
                lineTo(cx - hs, cy - hw)
                lineTo(cx - hw, cy - hw)
                close()
            }
            drawPath(
                path = crossPath,
                color = Color.White.copy(alpha = 0.16f),
                style = Stroke(width = 1.2.dp.toPx(), join = StrokeJoin.Round)
            )

            // Center pivot dimple
            drawCircle(
                brush = Brush.radialGradient(listOf(Color(0xFF12151C), Color(0xFF252B38))),
                radius = armThick * 0.28f,
                center = Offset(cx, cy)
            )

            // Active directional arm highlights + chevrons
            val dist = armSpan * 0.34f
            val chev = armThick * 0.24f

            // UP
            if (upActive) {
                drawCircle(accentColor.copy(alpha = 0.35f), radius = armThick * 0.48f, center = Offset(cx, cy - dist))
            }
            drawChevron(Offset(cx, cy - dist), chev, 0f, if (upActive) Color.White else Color.White.copy(alpha = 0.45f))

            // DOWN
            if (downActive) {
                drawCircle(accentColor.copy(alpha = 0.35f), radius = armThick * 0.48f, center = Offset(cx, cy + dist))
            }
            drawChevron(Offset(cx, cy + dist), chev, 180f, if (downActive) Color.White else Color.White.copy(alpha = 0.45f))

            // LEFT
            if (leftActive) {
                drawCircle(accentColor.copy(alpha = 0.35f), radius = armThick * 0.48f, center = Offset(cx - dist, cy))
            }
            drawChevron(Offset(cx - dist, cy), chev, 270f, if (leftActive) Color.White else Color.White.copy(alpha = 0.45f))

            // RIGHT
            if (rightActive) {
                drawCircle(accentColor.copy(alpha = 0.35f), radius = armThick * 0.48f, center = Offset(cx + dist, cy))
            }
            drawChevron(Offset(cx + dist, cy), chev, 90f, if (rightActive) Color.White else Color.White.copy(alpha = 0.45f))
        }
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawChevron(
    center: Offset,
    size: Float,
    rotationDeg: Float,
    color: Color
) {
    val path = Path()
    when (rotationDeg) {
        0f -> { // Up
            path.moveTo(center.x - size, center.y + size * 0.4f)
            path.lineTo(center.x, center.y - size * 0.5f)
            path.lineTo(center.x + size, center.y + size * 0.4f)
        }
        180f -> { // Down
            path.moveTo(center.x - size, center.y - size * 0.4f)
            path.lineTo(center.x, center.y + size * 0.5f)
            path.lineTo(center.x + size, center.y - size * 0.4f)
        }
        270f -> { // Left
            path.moveTo(center.x + size * 0.4f, center.y - size)
            path.lineTo(center.x - size * 0.5f, center.y)
            path.lineTo(center.x + size * 0.4f, center.y + size)
        }
        else -> { // Right
            path.moveTo(center.x - size * 0.4f, center.y - size)
            path.lineTo(center.x + size * 0.5f, center.y)
            path.lineTo(center.x - size * 0.4f, center.y + size)
        }
    }
    drawPath(
        path = path,
        color = color,
        style = Stroke(width = 2.2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
    )
}
