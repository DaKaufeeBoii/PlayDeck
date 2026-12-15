package com.example.universalcontroller.ui.components

import android.graphics.BitmapFactory
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import com.example.universalcontroller.model.ArtworkPreset
import com.example.universalcontroller.model.ControllerProfile
import com.example.universalcontroller.model.ControllerThemeConfig
import java.io.File
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun ControllerArtworkBackdrop(
    profile: ControllerProfile,
    theme: ControllerThemeConfig,
    modifier: Modifier = Modifier
) {
    val customBitmap = remember(theme.customImagePath, theme.preset) {
        if (theme.preset == ArtworkPreset.CUSTOM_GALLERY && !theme.customImagePath.isNullOrBlank()) {
            val file = File(theme.customImagePath)
            if (file.exists()) {
                BitmapFactory.decodeFile(file.absolutePath)?.asImageBitmap()
            } else null
        } else null
    }

    Box(modifier = modifier.fillMaxSize().background(profile.surfaceColor)) {
        if (customBitmap != null) {
            Image(
                bitmap = customBitmap,
                contentDescription = "Custom Controller Wallpaper",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawPresetArtwork(theme.preset, profile)
            }
        }

        // Gboard-style adjustable scrim overlay
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = theme.backgroundDim))
        )
    }
}

fun DrawScope.drawPresetArtwork(preset: ArtworkPreset, profile: ControllerProfile) {
    when (preset) {
        ArtworkPreset.HYRULE_AURORA -> {
            drawRect(
                Brush.linearGradient(
                    colors = listOf(Color(0xFF041C1A), Color(0xFF08332E), Color(0xFF0B1320))
                )
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFF10B981).copy(alpha = 0.45f), Color.Transparent),
                    center = Offset(size.width * 0.28f, size.height * 0.25f),
                    radius = size.width * 0.55f
                ),
                radius = size.width * 0.55f,
                center = Offset(size.width * 0.28f, size.height * 0.25f)
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFFFBBF24).copy(alpha = 0.30f), Color.Transparent),
                    center = Offset(size.width * 0.72f, size.height * 0.65f),
                    radius = size.width * 0.48f
                ),
                radius = size.width * 0.48f,
                center = Offset(size.width * 0.72f, size.height * 0.65f)
            )
            // Golden geometric triad motif in center
            val cx = size.width / 2f
            val cy = size.height * 0.48f
            val r = size.minDimension * 0.24f
            drawTriangle(Offset(cx, cy - r * 0.55f), r * 0.52f, Color(0xFFFBBF24).copy(alpha = 0.35f))
            drawTriangle(Offset(cx - r * 0.52f, cy + r * 0.38f), r * 0.52f, Color(0xFFFBBF24).copy(alpha = 0.35f))
            drawTriangle(Offset(cx + r * 0.52f, cy + r * 0.38f), r * 0.52f, Color(0xFFFBBF24).copy(alpha = 0.35f))
        }

        ArtworkPreset.INKOPOLIS_SPLAT -> {
            drawRect(Color(0xFF0D0F1A))
            drawCircle(
                brush = Brush.radialGradient(listOf(Color(0xFF06B6D4).copy(alpha = 0.55f), Color.Transparent)),
                radius = size.minDimension * 0.52f,
                center = Offset(size.width * 0.22f, size.height * 0.32f)
            )
            drawCircle(
                brush = Brush.radialGradient(listOf(Color(0xFFEC4899).copy(alpha = 0.52f), Color.Transparent)),
                radius = size.minDimension * 0.55f,
                center = Offset(size.width * 0.78f, size.height * 0.68f)
            )
            // Arcade splatter droplets
            val drops = listOf(
                Triple(0.18f, 0.72f, 24f) to Color(0xFF22D3EE),
                Triple(0.32f, 0.20f, 16f) to Color(0xFF22D3EE),
                Triple(0.68f, 0.26f, 22f) to Color(0xFFF472B6),
                Triple(0.84f, 0.38f, 14f) to Color(0xFFFACC15),
                Triple(0.50f, 0.78f, 18f) to Color(0xFFA855F7)
            )
            drops.forEach { (pos, col) ->
                drawCircle(
                    color = col.copy(alpha = 0.28f),
                    radius = pos.third.dp.toPx(),
                    center = Offset(size.width * pos.first, size.height * pos.second)
                )
            }
        }

        ArtworkPreset.SYNTHWAVE_GRID -> {
            drawRect(
                Brush.verticalGradient(
                    colors = listOf(Color(0xFF100720), Color(0xFF2D104A), Color(0xFF090414))
                )
            )
            val sunCenter = Offset(size.width / 2f, size.height * 0.42f)
            drawCircle(
                brush = Brush.verticalGradient(listOf(Color(0xFFFDE047), Color(0xFFF43F5E), Color(0xFFA855F7))),
                radius = size.minDimension * 0.25f,
                center = sunCenter,
                alpha = 0.55f
            )
            // Perspective grid lines
            val horizonY = size.height * 0.58f
            for (i in -6..6) {
                drawLine(
                    color = Color(0xFFEC4899).copy(alpha = 0.25f),
                    start = Offset(size.width / 2f + i * 28.dp.toPx(), horizonY),
                    end = Offset(size.width / 2f + i * 92.dp.toPx(), size.height),
                    strokeWidth = 1.2.dp.toPx()
                )
            }
            for (r in 0..4) {
                val y = horizonY + (r * r) * 7.dp.toPx()
                if (y < size.height) {
                    drawLine(
                        color = Color(0xFF38BDF8).copy(alpha = 0.22f),
                        start = Offset(0f, y),
                        end = Offset(size.width, y),
                        strokeWidth = 1.dp.toPx()
                    )
                }
            }
        }

        ArtworkPreset.COSMIC_NEBULA -> {
            drawRect(
                Brush.radialGradient(
                    colors = listOf(Color(0xFF1E1B4B), Color(0xFF090D1F), Color(0xFF030408)),
                    center = Offset(size.width * 0.5f, size.height * 0.4f),
                    radius = size.width * 0.75f
                )
            )
            drawCircle(
                brush = Brush.radialGradient(listOf(Color(0xFF6366F1).copy(alpha = 0.34f), Color.Transparent)),
                radius = size.width * 0.42f,
                center = Offset(size.width * 0.35f, size.height * 0.45f)
            )
            drawCircle(
                brush = Brush.radialGradient(listOf(Color(0xFFC084FC).copy(alpha = 0.28f), Color.Transparent)),
                radius = size.width * 0.36f,
                center = Offset(size.width * 0.72f, size.height * 0.35f)
            )
            for (i in 0..38) {
                val sx = ((i * 197 + 43) % 100) / 100f * size.width
                val sy = ((i * 313 + 71) % 100) / 100f * size.height
                val sr = if (i % 5 == 0) 2.dp.toPx() else 1.1.dp.toPx()
                drawCircle(Color.White.copy(alpha = if (i % 3 == 0) 0.55f else 0.25f), radius = sr, center = Offset(sx, sy))
            }
        }

        ArtworkPreset.CARBON_ESPORTS -> {
            drawRect(Color(0xFF0B0E13))
            val step = 14.dp.toPx()
            var x = 0f
            while (x < size.width) {
                var y = 0f
                while (y < size.height) {
                    drawRect(
                        color = Color.White.copy(alpha = 0.03f),
                        topLeft = Offset(x, y),
                        size = Size(step * 0.48f, step * 0.48f)
                    )
                    y += step
                }
                x += step
            }
            drawCircle(
                brush = Brush.radialGradient(listOf(profile.accentColor.copy(alpha = 0.24f), Color.Transparent)),
                radius = size.width * 0.55f,
                center = Offset(size.width / 2f, size.height * 0.12f)
            )
        }

        else -> {
            // CONSOLE_SIGNATURE & CUSTOM_GALLERY fallback
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(
                        profile.primaryColor.copy(alpha = 0.30f),
                        profile.surfaceColor,
                        Color(0xFF05070B)
                    ),
                    center = Offset(size.width / 2f, size.height * 0.25f),
                    radius = size.width * 0.75f
                )
            )
        }
    }
}

private fun DrawScope.drawTriangle(center: Offset, radius: Float, color: Color) {
    val path = Path()
    for (i in 0..2) {
        val angle = Math.toRadians(i * 120.0 - 90.0)
        val x = center.x + cos(angle).toFloat() * radius
        val y = center.y + sin(angle).toFloat() * radius
        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
    }
    path.close()
    drawPath(path, color = color, style = Stroke(width = 2.dp.toPx()))
}
