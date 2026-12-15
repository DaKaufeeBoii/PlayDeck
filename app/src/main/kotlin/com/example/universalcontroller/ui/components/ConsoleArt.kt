package com.example.universalcontroller.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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

private fun DrawScope.drawControllerSilhouette(
    profile: ControllerProfile,
    center: Offset,
    scale: Float,
    glowAlpha: Float
) {
    when (profile) {
        ControllerProfile.SWITCH -> {
            val w = scale * 1.15f
            val h = scale * 0.54f
            val tl = Offset(center.x - w / 2f, center.y - h / 2f)
            val joyW = w * 0.21f
            drawRoundRect(
                color = Color(0xFF00B8E6),
                topLeft = tl,
                size = Size(joyW, h),
                cornerRadius = CornerRadius(joyW * 0.7f, joyW * 0.7f)
            )
            drawRoundRect(
                color = Color(0xFFE60012),
                topLeft = Offset(tl.x + w - joyW, tl.y),
                size = Size(joyW, h),
                cornerRadius = CornerRadius(joyW * 0.7f, joyW * 0.7f)
            )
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
            drawCircle(Color(0xFF171A21), radius = h * 0.11f, center = Offset(tl.x + joyW * 0.48f, tl.y + h * 0.34f))
            drawCircle(Color(0xFF171A21), radius = h * 0.11f, center = Offset(tl.x + w - joyW * 0.48f, tl.y + h * 0.65f))
        }

        ControllerProfile.PLAYSTATION -> {
            val w = scale * 0.98f
            val h = scale * 0.68f
            drawStandardPadHull(center, w, h, Color(0xFFE2E8F0), Color(0xFF94A3B8), profile.accentColor.copy(alpha = glowAlpha))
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
            drawAbxyDots(Offset(center.x + w * 0.29f, center.y - h * 0.08f), h * 0.14f, accent = profile.accentColor, isPlayStation = true)
        }

        ControllerProfile.XBOX -> {
            val w = scale * 0.98f
            val h = scale * 0.68f
            drawStandardPadHull(center, w, h, Color(0xFF232924), Color(0xFF111512), profile.accentColor.copy(alpha = glowAlpha))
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
            drawAbxyDots(Offset(center.x + w * 0.29f, center.y - h * 0.10f), h * 0.14f, accent = profile.accentColor)
        }

        ControllerProfile.UNIVERSAL -> {
            val w = scale * 0.98f
            val h = scale * 0.68f
            drawStandardPadHull(center, w, h, Color(0xFF27223B), Color(0xFF13111E), profile.accentColor.copy(alpha = glowAlpha))
            drawCircle(profile.accentColor.copy(alpha = 0.8f), radius = h * 0.09f, center = Offset(center.x, center.y - h * 0.18f))
            drawCircle(Color(0xFF36314F), radius = h * 0.13f, center = Offset(center.x - w * 0.27f, center.y - h * 0.08f))
            drawCircle(Color(0xFF36314F), radius = h * 0.13f, center = Offset(center.x + w * 0.13f, center.y + h * 0.14f))
            drawAbxyDots(Offset(center.x + w * 0.29f, center.y - h * 0.10f), h * 0.14f, accent = profile.accentColor)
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
    accent: Color,
    isPlayStation: Boolean = false
) {
    val r = dist * 0.32f
    val south = if (isPlayStation) Color(0xFF38A1FF) else Color(0xFF22C55E)
    val east = if (isPlayStation) Color(0xFFF43F5E) else Color(0xFFEF4444)
    val west = if (isPlayStation) Color(0xFFEC4899) else Color(0xFF3B82F6)
    val north = if (isPlayStation) Color(0xFF22C55E) else accent
    drawCircle(south, radius = r, center = Offset(center.x, center.y + dist))
    drawCircle(east, radius = r, center = Offset(center.x + dist, center.y))
    drawCircle(west, radius = r, center = Offset(center.x - dist, center.y))
    drawCircle(north, radius = r, center = Offset(center.x, center.y - dist))
}
