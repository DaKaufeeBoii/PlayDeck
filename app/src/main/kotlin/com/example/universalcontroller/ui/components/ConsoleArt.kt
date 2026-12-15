package com.example.universalcontroller.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.universalcontroller.model.ControllerProfile
import kotlin.math.cos
import kotlin.math.sin

/**
 * Custom vector hardware artwork for each console controller in the Hero & Carousel.
 */
@Composable
fun ConsoleHeroArtwork(
    profile: ControllerProfile,
    modifier: Modifier = Modifier,
    animateFloat: Boolean = true
) {
    val infinite = rememberInfiniteTransition(label = "heroFloat")
    val floatY by infinite.animateFloat(
        initialValue = -5f,
        targetValue = 5f,
        animationSpec = infiniteRepeatable(
            animation = tween(2600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "floatY"
    )
    val glowPulse by infinite.animateFloat(
        initialValue = 0.45f,
        targetValue = 0.85f,
        animationSpec = infiniteRepeatable(
            animation = tween(2200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "glowPulse"
    )

    val yShift = if (animateFloat) floatY else 0f

    Canvas(modifier = modifier) {
        val cx = size.width / 2f
        val cy = size.height / 2f + yShift

        // Ambient console spotlight behind silhouette
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    profile.glowColor.copy(alpha = 0.34f * glowPulse),
                    profile.primaryColor.copy(alpha = 0.12f),
                    Color.Transparent
                ),
                center = Offset(cx, cy),
                radius = size.minDimension * 0.54f
            ),
            radius = size.minDimension * 0.54f,
            center = Offset(cx, cy)
        )

        // Floor shadow reflection
        drawOval(
            brush = Brush.radialGradient(
                colors = listOf(profile.glowColor.copy(alpha = 0.28f), Color.Transparent),
                center = Offset(cx, size.height * 0.88f),
                radius = size.width * 0.38f
            ),
            topLeft = Offset(cx - size.width * 0.32f, size.height * 0.82f),
            size = Size(size.width * 0.64f, size.height * 0.12f)
        )

        drawControllerSilhouette(profile, Offset(cx, cy), size.minDimension * 0.78f, glowPulse)
    }
}

@Composable
fun ConsoleCardBadge(
    profile: ControllerProfile,
    size: Dp = 44.dp,
    isFocused: Boolean = false
) {
    Canvas(modifier = Modifier.size(size)) {
        val center = Offset(this.size.width / 2f, this.size.height / 2f)
        drawControllerSilhouette(
            profile = profile,
            center = center,
            scale = this.size.minDimension * 0.88f,
            glowAlpha = if (isFocused) 0.95f else 0.55f
        )
    }
}

@Composable
fun ConsoleBootEmblem(
    profile: ControllerProfile,
    pulseProgress: Float,
    modifier: Modifier = Modifier
) {
    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cx = size.width / 2f
            val cy = size.height * 0.44f
            val orbRadius = size.minDimension * 0.22f

            // Elliptical floor glow reflection (inspired by Xbox launch screen)
            drawOval(
                brush = Brush.radialGradient(
                    colors = listOf(
                        profile.glowColor.copy(alpha = 0.45f * pulseProgress),
                        profile.primaryColor.copy(alpha = 0.14f * pulseProgress),
                        Color.Transparent
                    ),
                    center = Offset(cx, size.height * 0.77f),
                    radius = orbRadius * 2.1f
                ),
                topLeft = Offset(cx - orbRadius * 2.0f, size.height * 0.70f),
                size = Size(orbRadius * 4.0f, orbRadius * 0.75f)
            )

            // Expanding shockwave ring
            val ringRadius = orbRadius * (1.05f + pulseProgress * 0.95f)
            drawCircle(
                color = profile.accentColor.copy(alpha = (1f - pulseProgress) * 0.45f),
                radius = ringRadius,
                center = Offset(cx, cy),
                style = Stroke(width = 2.dp.toPx())
            )

            // Outer translucent glass orb
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        profile.accentColor.copy(alpha = 0.36f),
                        profile.primaryColor.copy(alpha = 0.88f),
                        Color(0xFF07090D)
                    ),
                    center = Offset(cx - orbRadius * 0.22f, cy - orbRadius * 0.22f),
                    radius = orbRadius * 1.25f
                ),
                radius = orbRadius,
                center = Offset(cx, cy)
            )

            // Specular highlight arc
            drawCircle(
                brush = Brush.linearGradient(
                    colors = listOf(Color.White.copy(alpha = 0.55f), Color.Transparent),
                    start = Offset(cx - orbRadius, cy - orbRadius),
                    end = Offset(cx + orbRadius * 0.3f, cy + orbRadius * 0.3f)
                ),
                radius = orbRadius,
                center = Offset(cx, cy),
                style = Stroke(width = 1.8.dp.toPx())
            )

            // Inner console hardware silhouette inside orb
            drawControllerSilhouette(
                profile = profile,
                center = Offset(cx, cy),
                scale = orbRadius * 1.25f,
                glowAlpha = 0.95f
            )
        }
    }
}

private fun DrawScope.drawControllerSilhouette(
    profile: ControllerProfile,
    center: Offset,
    scale: Float,
    glowAlpha: Float
) {
    val bodyStroke = Color.White.copy(alpha = 0.35f)
    val bodyFill = Brush.linearGradient(
        colors = listOf(
            Color(0xFF2B3242),
            Color(0xFF141822)
        ),
        start = Offset(center.x, center.y - scale * 0.4f),
        end = Offset(center.x, center.y + scale * 0.4f)
    )

    when (profile) {
        ControllerProfile.WII_U -> {
            // Wide Wii U GamePad tablet silhouette + backlit Cyan LCD screen
            val w = scale * 1.18f
            val h = scale * 0.64f
            val tl = Offset(center.x - w / 2f, center.y - h / 2f)
            drawRoundRect(
                brush = bodyFill,
                topLeft = tl,
                size = Size(w, h),
                cornerRadius = CornerRadius(h * 0.26f, h * 0.26f)
            )
            drawRoundRect(
                color = profile.accentColor.copy(alpha = 0.65f * glowAlpha),
                topLeft = tl,
                size = Size(w, h),
                cornerRadius = CornerRadius(h * 0.26f, h * 0.26f),
                style = Stroke(width = 2.dp.toPx())
            )
            // Center LCD Touchscreen
            val sw = w * 0.48f
            val sh = h * 0.66f
            val stl = Offset(center.x - sw / 2f, center.y - sh / 2f - h * 0.03f)
            drawRoundRect(
                brush = Brush.linearGradient(
                    colors = listOf(
                        profile.primaryColor.copy(alpha = 0.85f),
                        profile.accentColor.copy(alpha = 0.42f)
                    ),
                    start = stl,
                    end = Offset(stl.x + sw, stl.y + sh)
                ),
                topLeft = stl,
                size = Size(sw, sh),
                cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
            )
            drawRoundRect(
                color = Color.White.copy(alpha = 0.55f),
                topLeft = stl,
                size = Size(sw, sh),
                cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx()),
                style = Stroke(width = 1.2.dp.toPx())
            )
            // Upper Left & Right Sticks + D-pad/Buttons
            drawCircle(Color(0xFF455066), radius = h * 0.11f, center = Offset(tl.x + w * 0.13f, tl.y + h * 0.30f))
            drawCircle(Color(0xFF455066), radius = h * 0.11f, center = Offset(tl.x + w * 0.87f, tl.y + h * 0.30f))
            drawCircle(profile.accentColor, radius = h * 0.045f, center = Offset(center.x, tl.y + h * 0.84f))
            drawAbxyDots(Offset(tl.x + w * 0.87f, tl.y + h * 0.63f), h * 0.12f, nintendoColors = false, accent = profile.accentColor)
        }

        ControllerProfile.SWITCH -> {
            // Switch Neon Blue left + Obsidian screen + Neon Red right
            val w = scale * 1.15f
            val h = scale * 0.54f
            val tl = Offset(center.x - w / 2f, center.y - h / 2f)
            val joyW = w * 0.21f
            // Left Neon Cyan Joy-Con
            drawRoundRect(
                color = Color(0xFF00B8E6),
                topLeft = tl,
                size = Size(joyW, h),
                cornerRadius = CornerRadius(joyW * 0.7f, joyW * 0.7f)
            )
            // Right Neon Red Joy-Con
            drawRoundRect(
                color = Color(0xFFE60012),
                topLeft = Offset(tl.x + w - joyW, tl.y),
                size = Size(joyW, h),
                cornerRadius = CornerRadius(joyW * 0.7f, joyW * 0.7f)
            )
            // Center tablet screen
            drawRoundRect(
                color = Color(0xFF10141C),
                topLeft = Offset(tl.x + joyW * 0.82f, tl.y + h * 0.03f),
                size = Size(w - joyW * 1.64f, h * 0.94f),
                cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
            )
            drawRoundRect(
                color = Color.White.copy(alpha = 0.28f),
                topLeft = Offset(tl.x + joyW * 0.82f, tl.y + h * 0.03f),
                size = Size(w - joyW * 1.64f, h * 0.94f),
                cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx()),
                style = Stroke(width = 1.2.dp.toPx())
            )
            // Sticks
            drawCircle(Color(0xFF171A21), radius = h * 0.11f, center = Offset(tl.x + joyW * 0.48f, tl.y + h * 0.34f))
            drawCircle(Color(0xFF171A21), radius = h * 0.11f, center = Offset(tl.x + w - joyW * 0.48f, tl.y + h * 0.65f))
        }

        ControllerProfile.GAMECUBE -> {
            // Iconic Indigo GameCube body with octagonal stick, yellow C-stick, green A & red B
            val w = scale * 0.95f
            val h = scale * 0.68f
            drawStandardPadHull(center, w, h, Color(0xFF563CC9), Color(0xFF392396), Color(0xFFA78BFA))
            // Left Octagonal gate stick
            val lStick = Offset(center.x - w * 0.28f, center.y - h * 0.12f)
            drawOctagonRing(lStick, h * 0.16f, Color.White.copy(alpha = 0.5f))
            drawCircle(Color(0xFFD5DAE3), radius = h * 0.11f, center = lStick)
            // Yellow C-Stick
            drawCircle(Color(0xFFF6C300), radius = h * 0.10f, center = Offset(center.x + w * 0.17f, center.y + h * 0.18f))
            // Giant Green A & Red B
            val aPos = Offset(center.x + w * 0.28f, center.y - h * 0.11f)
            drawCircle(Color(0xFF1DD1A1), radius = h * 0.13f, center = aPos)
            drawCircle(Color(0xFFFF4757), radius = h * 0.07f, center = Offset(aPos.x - h * 0.17f, aPos.y + h * 0.11f))
            drawCircle(Color(0xFFCED6E0), radius = h * 0.06f, center = Offset(aPos.x + h * 0.17f, aPos.y - h * 0.04f))
            drawCircle(Color(0xFFCED6E0), radius = h * 0.06f, center = Offset(aPos.x - h * 0.04f, aPos.y - h * 0.18f))
        }

        ControllerProfile.WII -> {
            // Pearl White Wii Remote + Nunchuk silhouette with ice-blue LED bar
            val rW = scale * 0.28f
            val rH = scale * 0.84f
            val remoteTopLeft = Offset(center.x + scale * 0.09f, center.y - rH / 2f)
            drawRoundRect(
                brush = Brush.linearGradient(listOf(Color(0xFFF1F5F9), Color(0xFFCBD5E1))),
                topLeft = remoteTopLeft,
                size = Size(rW, rH),
                cornerRadius = CornerRadius(rW * 0.28f, rW * 0.28f)
            )
            // Blue glow border
            drawRoundRect(
                color = profile.accentColor.copy(alpha = glowAlpha),
                topLeft = remoteTopLeft,
                size = Size(rW, rH),
                cornerRadius = CornerRadius(rW * 0.28f, rW * 0.28f),
                style = Stroke(width = 1.6.dp.toPx())
            )
            // Big A button & Player LEDs
            drawCircle(Color(0xFF00A8E8), radius = rW * 0.22f, center = Offset(remoteTopLeft.x + rW / 2f, remoteTopLeft.y + rH * 0.42f))
            for (i in 0..3) {
                drawCircle(
                    color = if (i == 0) Color(0xFF00D2FF) else Color(0xFF94A3B8),
                    radius = 2.dp.toPx(),
                    center = Offset(remoteTopLeft.x + rW * (0.23f + i * 0.18f), remoteTopLeft.y + rH * 0.88f)
                )
            }
            // Nunchuk silhouette on left
            val nW = scale * 0.25f
            val nH = scale * 0.60f
            val nTopLeft = Offset(center.x - scale * 0.36f, center.y - nH * 0.42f)
            drawRoundRect(
                brush = Brush.linearGradient(listOf(Color(0xFFE2E8F0), Color(0xFF94A3B8))),
                topLeft = nTopLeft,
                size = Size(nW, nH),
                cornerRadius = CornerRadius(nW * 0.45f, nW * 0.45f)
            )
            drawCircle(Color(0xFF475569), radius = nW * 0.32f, center = Offset(nTopLeft.x + nW / 2f, nTopLeft.y + nH * 0.26f))
        }

        ControllerProfile.N64 -> {
            // Iconic Three-Prong N64 Trident Controller
            val w = scale * 0.94f
            val h = scale * 0.72f
            val path = Path().apply {
                moveTo(center.x - w * 0.44f, center.y - h * 0.26f)
                quadraticTo(center.x, center.y - h * 0.44f, center.x + w * 0.44f, center.y - h * 0.26f)
                lineTo(center.x + w * 0.46f, center.y + h * 0.34f)
                lineTo(center.x + w * 0.24f, center.y + h * 0.34f)
                lineTo(center.x + w * 0.16f, center.y + h * 0.08f)
                lineTo(center.x + w * 0.09f, center.y + h * 0.42f)
                lineTo(center.x - w * 0.09f, center.y + h * 0.42f)
                lineTo(center.x - w * 0.16f, center.y + h * 0.08f)
                lineTo(center.x - w * 0.24f, center.y + h * 0.34f)
                lineTo(center.x - w * 0.46f, center.y + h * 0.34f)
                close()
            }
            drawPath(path, brush = bodyFill)
            drawPath(path, color = profile.primaryColor.copy(alpha = 0.75f * glowAlpha), style = Stroke(width = 2.dp.toPx(), join = StrokeJoin.Round))
            // Center stick + Red Start + Yellow C-pad + Blue A / Green B
            drawCircle(Color(0xFF94A3B8), radius = h * 0.11f, center = Offset(center.x, center.y + h * 0.06f))
            drawCircle(Color(0xFFE53935), radius = h * 0.08f, center = Offset(center.x, center.y - h * 0.16f))
            drawCircle(Color(0xFF2D6BFF), radius = h * 0.075f, center = Offset(center.x + w * 0.21f, center.y + h * 0.06f))
            drawCircle(Color(0xFF10B981), radius = h * 0.07f, center = Offset(center.x + w * 0.16f, center.y - h * 0.07f))
            drawAbxyDots(Offset(center.x + w * 0.31f, center.y - h * 0.11f), h * 0.10f, nintendoColors = false, accent = Color(0xFFFFC400))
        }

        ControllerProfile.NINTENDO_3DS -> {
            // Dual-screen 3DS clamshell silhouette
            val w = scale * 0.88f
            val h = scale * 0.80f
            val topRect = Offset(center.x - w * 0.46f, center.y - h * 0.48f)
            val botRect = Offset(center.x - w * 0.48f, center.y + h * 0.03f)
            // Top screen lid
            drawRoundRect(
                brush = bodyFill,
                topLeft = topRect,
                size = Size(w * 0.92f, h * 0.46f),
                cornerRadius = CornerRadius(10.dp.toPx(), 10.dp.toPx())
            )
            drawRoundRect(
                color = profile.primaryColor.copy(alpha = 0.65f * glowAlpha),
                topLeft = topRect,
                size = Size(w * 0.92f, h * 0.46f),
                cornerRadius = CornerRadius(10.dp.toPx(), 10.dp.toPx()),
                style = Stroke(width = 1.6.dp.toPx())
            )
            drawRoundRect(
                color = Color(0xFF0EA5E9).copy(alpha = 0.35f),
                topLeft = Offset(topRect.x + w * 0.14f, topRect.y + h * 0.06f),
                size = Size(w * 0.64f, h * 0.34f),
                cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
            )
            // Bottom control deck
            drawRoundRect(
                brush = bodyFill,
                topLeft = botRect,
                size = Size(w * 0.96f, h * 0.45f),
                cornerRadius = CornerRadius(10.dp.toPx(), 10.dp.toPx())
            )
            drawRoundRect(
                color = profile.accentColor.copy(alpha = 0.65f * glowAlpha),
                topLeft = botRect,
                size = Size(w * 0.96f, h * 0.45f),
                cornerRadius = CornerRadius(10.dp.toPx(), 10.dp.toPx()),
                style = Stroke(width = 1.6.dp.toPx())
            )
            drawRoundRect(
                color = Color(0xFF38BDF8).copy(alpha = 0.4f),
                topLeft = Offset(center.x - w * 0.22f, botRect.y + h * 0.06f),
                size = Size(w * 0.44f, h * 0.33f),
                cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
            )
            drawCircle(Color(0xFFCBD5E1), radius = h * 0.08f, center = Offset(botRect.x + w * 0.12f, botRect.y + h * 0.16f))
            drawAbxyDots(Offset(botRect.x + w * 0.84f, botRect.y + h * 0.20f), h * 0.10f, nintendoColors = true, accent = profile.accentColor)
        }

        ControllerProfile.SNES -> {
            // Classic dog-bone SNES silhouette with 4-color SFC buttons
            val w = scale * 1.08f
            val h = scale * 0.48f
            val circleR = h * 0.56f
            drawRoundRect(
                color = Color(0xFF9CA3AF),
                topLeft = Offset(center.x - w * 0.28f, center.y - h * 0.44f),
                size = Size(w * 0.56f, h * 0.82f),
                cornerRadius = CornerRadius(8.dp.toPx(), 8.dp.toPx())
            )
            drawCircle(Color(0xFF6B7280), radius = circleR, center = Offset(center.x - w * 0.28f, center.y + h * 0.02f))
            drawCircle(Color(0xFF6B7280), radius = circleR, center = Offset(center.x + w * 0.28f, center.y + h * 0.02f))
            drawCircle(profile.primaryColor.copy(alpha = 0.65f * glowAlpha), radius = circleR, center = Offset(center.x - w * 0.28f, center.y + h * 0.02f), style = Stroke(1.6.dp.toPx()))
            drawCircle(profile.primaryColor.copy(alpha = 0.65f * glowAlpha), radius = circleR, center = Offset(center.x + w * 0.28f, center.y + h * 0.02f), style = Stroke(1.6.dp.toPx()))
            drawAbxyDots(Offset(center.x + w * 0.28f, center.y + h * 0.02f), h * 0.26f, nintendoColors = true, accent = profile.accentColor)
        }

        ControllerProfile.PLAYSTATION -> {
            // DualSense with V-lightbar around touchpad & symmetrical L3/R3
            val w = scale * 0.98f
            val h = scale * 0.68f
            drawStandardPadHull(center, w, h, Color(0xFFE2E8F0), Color(0xFF94A3B8), profile.accentColor.copy(alpha = glowAlpha))
            // Center black touchpad + glowing blue lightbar edges
            val tpW = w * 0.34f
            val tpH = h * 0.32f
            val tpTl = Offset(center.x - tpW / 2f, center.y - h * 0.34f)
            drawRoundRect(Color(0xFF0F172A), topLeft = tpTl, size = Size(tpW, tpH), cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx()))
            drawLine(
                color = Color(0xFF38A1FF).copy(alpha = glowAlpha),
                start = Offset(tpTl.x - 2.dp.toPx(), tpTl.y + 3.dp.toPx()),
                end = Offset(tpTl.x + 2.dp.toPx(), tpTl.y + tpH),
                strokeWidth = 2.4.dp.toPx(),
                cap = StrokeCap.Round
            )
            drawLine(
                color = Color(0xFF38A1FF).copy(alpha = glowAlpha),
                start = Offset(tpTl.x + tpW + 2.dp.toPx(), tpTl.y + 3.dp.toPx()),
                end = Offset(tpTl.x + tpW - 2.dp.toPx(), tpTl.y + tpH),
                strokeWidth = 2.4.dp.toPx(),
                cap = StrokeCap.Round
            )
            drawCircle(Color(0xFF1E293B), radius = h * 0.13f, center = Offset(center.x - w * 0.14f, center.y + h * 0.14f))
            drawCircle(Color(0xFF1E293B), radius = h * 0.13f, center = Offset(center.x + w * 0.14f, center.y + h * 0.14f))
            drawAbxyDots(Offset(center.x + w * 0.29f, center.y - h * 0.08f), h * 0.14f, nintendoColors = false, accent = profile.accentColor, isPlayStation = true)
        }

        ControllerProfile.XBOX -> {
            // Xbox Series X|S with glowing Nexus sphere & asymmetrical sticks
            val w = scale * 0.98f
            val h = scale * 0.68f
            drawStandardPadHull(center, w, h, Color(0xFF232924), Color(0xFF111512), profile.accentColor.copy(alpha = glowAlpha))
            // Glowing Nexus orb
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFF86EFAC), Color(0xFF107C10)),
                    center = Offset(center.x, center.y - h * 0.22f),
                    radius = h * 0.12f
                ),
                radius = h * 0.10f,
                center = Offset(center.x, center.y - h * 0.22f)
            )
            drawCircle(Color(0xFF333B34), radius = h * 0.14f, center = Offset(center.x - w * 0.27f, center.y - h * 0.08f))
            drawCircle(Color(0xFF333B34), radius = h * 0.13f, center = Offset(center.x + w * 0.13f, center.y + h * 0.14f))
            drawAbxyDots(Offset(center.x + w * 0.29f, center.y - h * 0.10f), h * 0.14f, nintendoColors = false, accent = profile.accentColor)
        }

        ControllerProfile.UNIVERSAL -> {
            val w = scale * 0.98f
            val h = scale * 0.68f
            drawStandardPadHull(center, w, h, Color(0xFF27223B), Color(0xFF13111E), profile.accentColor.copy(alpha = glowAlpha))
            drawCircle(profile.accentColor.copy(alpha = 0.8f), radius = h * 0.09f, center = Offset(center.x, center.y - h * 0.18f))
            drawCircle(Color(0xFF36314F), radius = h * 0.13f, center = Offset(center.x - w * 0.27f, center.y - h * 0.08f))
            drawCircle(Color(0xFF36314F), radius = h * 0.13f, center = Offset(center.x + w * 0.13f, center.y + h * 0.14f))
            drawAbxyDots(Offset(center.x + w * 0.29f, center.y - h * 0.10f), h * 0.14f, nintendoColors = false, accent = profile.accentColor)
        }
    }
}

private fun DrawScope.drawStandardPadHull(
    center: Offset,
    w: Float,
    h: Float,
    topColor: Color,
    bottomColor: Color,
    borderColor: Color
) {
    val path = Path().apply {
        moveTo(center.x - w * 0.32f, center.y - h * 0.42f)
        quadraticTo(center.x, center.y - h * 0.48f, center.x + w * 0.32f, center.y - h * 0.42f)
        cubicTo(
            center.x + w * 0.50f, center.y - h * 0.34f,
            center.x + w * 0.54f, center.y + h * 0.25f,
            center.x + w * 0.40f, center.y + h * 0.44f
        )
        quadraticTo(center.x + w * 0.28f, center.y + h * 0.48f, center.x + w * 0.19f, center.y + h * 0.22f)
        lineTo(center.x - w * 0.19f, center.y + h * 0.22f)
        quadraticTo(center.x - w * 0.28f, center.y + h * 0.48f, center.x - w * 0.40f, center.y + h * 0.44f)
        cubicTo(
            center.x - w * 0.54f, center.y + h * 0.25f,
            center.x - w * 0.50f, center.y - h * 0.34f,
            center.x - w * 0.32f, center.y - h * 0.42f
        )
        close()
    }
    drawPath(
        path = path,
        brush = Brush.verticalGradient(
            colors = listOf(topColor, bottomColor),
            startY = center.y - h * 0.48f,
            endY = center.y + h * 0.48f
        )
    )
    drawPath(
        path = path,
        color = borderColor,
        style = Stroke(width = 2.dp.toPx(), join = StrokeJoin.Round)
    )
}

private fun DrawScope.drawAbxyDots(
    center: Offset,
    dist: Float,
    nintendoColors: Boolean,
    accent: Color,
    isPlayStation: Boolean = false
) {
    val r = dist * 0.32f
    val south = when {
        nintendoColors -> Color(0xFFFACC15)
        isPlayStation -> Color(0xFF38A1FF)
        else -> Color(0xFF22C55E)
    }
    val east = when {
        nintendoColors -> Color(0xFFEF4444)
        isPlayStation -> Color(0xFFF43F5E)
        else -> Color(0xFFEF4444)
    }
    val west = when {
        nintendoColors -> Color(0xFF22C55E)
        isPlayStation -> Color(0xFFEC4899)
        else -> Color(0xFF3B82F6)
    }
    val north = when {
        nintendoColors -> Color(0xFF3B82F6)
        isPlayStation -> Color(0xFF22C55E)
        else -> accent
    }
    drawCircle(south, radius = r, center = Offset(center.x, center.y + dist))
    drawCircle(east, radius = r, center = Offset(center.x + dist, center.y))
    drawCircle(west, radius = r, center = Offset(center.x - dist, center.y))
    drawCircle(north, radius = r, center = Offset(center.x, center.y - dist))
}

fun DrawScope.drawOctagonRing(center: Offset, radius: Float, color: Color, strokeWidthPx: Float = 2f) {
    val path = Path()
    for (i in 0 until 8) {
        val angle = Math.toRadians(i * 45.0 + 22.5)
        val x = center.x + cos(angle).toFloat() * radius
        val y = center.y + sin(angle).toFloat() * radius
        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
    }
    path.close()
    drawPath(path, color = color, style = Stroke(width = strokeWidthPx, join = StrokeJoin.Round))
}
