package com.example.universalcontroller.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun ShoulderCluster(
    modifier: Modifier = Modifier,
    bumperLabel: String = "LB",
    triggerLabel: String = "LT",
    accentColor: Color = Color(0xFF107C10),
    isRightSide: Boolean = false,
    compactWidth: Dp = 62.dp,
    height: Dp = 44.dp,
    onBumperPress: (pressed: Boolean) -> Unit,
    onTriggerChange: (value: Float) -> Unit
) {
    var bumperPressed by remember { mutableStateOf(false) }
    var triggerValue by remember { mutableStateOf(0f) }

    val bumperScale by animateFloatAsState(if (bumperPressed) 0.93f else 1f, tween(70), label = "bumperScale")
    val triggerScale by animateFloatAsState(if (triggerValue > 0.05f) 0.95f else 1f, tween(70), label = "triggerScale")

    val shape = RoundedCornerShape(14.dp)

    Row(
        modifier = modifier.height(height),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        val bumper = @Composable {
            Box(
                modifier = Modifier
                    .width(compactWidth)
                    .fillMaxHeight()
                    .graphicsLayer {
                        scaleX = bumperScale
                        scaleY = bumperScale
                    }
                    .clip(shape)
                    .background(
                        Brush.verticalGradient(
                            colors = if (bumperPressed) {
                                listOf(accentColor.copy(alpha = 0.72f), accentColor.copy(alpha = 0.35f))
                            } else {
                                listOf(Color(0xFF282E3A), Color(0xFF141820))
                            }
                        )
                    )
                    .border(
                        width = if (bumperPressed) 1.6.dp else 1.2.dp,
                        color = if (bumperPressed) Color.White.copy(alpha = 0.8f) else accentColor.copy(alpha = 0.42f),
                        shape = shape
                    )
                    .pointerInput(bumperLabel) {
                        awaitEachGesture {
                            val down = awaitFirstDown(requireUnconsumed = false)
                            down.consume()
                            bumperPressed = true
                            onBumperPress(true)
                            try {
                                val id = down.id
                                while (true) {
                                    val event = awaitPointerEvent(PointerEventPass.Main)
                                    val ch = event.changes.firstOrNull { it.id == id } ?: break
                                    if (!ch.pressed) {
                                        ch.consume()
                                        break
                                    }
                                }
                            } finally {
                                bumperPressed = false
                                onBumperPress(false)
                            }
                        }
                    },
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = bumperLabel,
                    color = Color.White,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            }
        }

        val trigger = @Composable {
            Box(
                modifier = Modifier
                    .width(compactWidth + 4.dp)
                    .fillMaxHeight()
                    .graphicsLayer {
                        scaleX = triggerScale
                        scaleY = triggerScale
                    }
                    .clip(shape)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(Color(0xFF1E242E), Color(0xFF0E1117))
                        )
                    )
                    .border(
                        width = if (triggerValue > 0.05f) 1.6.dp else 1.2.dp,
                        color = if (triggerValue > 0.05f) accentColor else accentColor.copy(alpha = 0.42f),
                        shape = shape
                    )
                    .pointerInput(triggerLabel) {
                        awaitEachGesture {
                            val down = awaitFirstDown(requireUnconsumed = false)
                            down.consume()
                            // Tap gives instant full pull; dragging vertically >16px modulates analog depth
                            val startY = down.position.y
                            var dragged = false
                            triggerValue = 1f
                            onTriggerChange(1f)
                            try {
                                val id = down.id
                                while (true) {
                                    val event = awaitPointerEvent(PointerEventPass.Main)
                                    val ch = event.changes.firstOrNull { it.id == id } ?: break
                                    if (!ch.pressed) {
                                        ch.consume()
                                        break
                                    }
                                    if (kotlin.math.abs(ch.position.y - startY) > 16f) {
                                        dragged = true
                                    }
                                    if (dragged) {
                                        ch.consume()
                                        val v = (ch.position.y / this.size.height.toFloat()).coerceIn(0.15f, 1f)
                                        triggerValue = v
                                        onTriggerChange(v)
                                    }
                                }
                            } finally {
                                triggerValue = 0f
                                onTriggerChange(0f)
                            }
                        }
                    }
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .fillMaxHeight(triggerValue)
                        .align(Alignment.BottomCenter)
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    accentColor.copy(alpha = 0.9f),
                                    accentColor.copy(alpha = 0.45f)
                                )
                            )
                        )
                )

                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = if (triggerValue in 0.05f..0.95f) "${(triggerValue * 100).toInt()}%" else triggerLabel,
                        color = Color.White,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }
        }

        if (isRightSide) {
            trigger()
            bumper()
        } else {
            bumper()
            trigger()
        }
    }
}
