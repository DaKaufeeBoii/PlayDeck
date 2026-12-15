package com.example.universalcontroller.ui.screens

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.universalcontroller.model.ControllerProfile
import com.example.universalcontroller.ui.components.ConsoleBootEmblem
import kotlinx.coroutines.delay

/**
 * Full-bleed console boot splash inspired by Xbox / PlayStation launch screens.
 */
@Composable
fun ConsoleBootScreen(
    profile: ControllerProfile,
    onSkip: () -> Unit,
    modifier: Modifier = Modifier
) {
    var started by remember { mutableStateOf(false) }
    var showDots by remember { mutableStateOf(0) }

    LaunchedEffect(profile) {
        started = true
        while (true) {
            delay(180)
            showDots = (showDots + 1) % 4
        }
    }

    val pulseProgress by animateFloatAsState(
        targetValue = if (started) 1f else 0f,
        animationSpec = tween(durationMillis = 700, easing = FastOutSlowInEasing),
        label = "bootPulse"
    )
    val emblemScale by animateFloatAsState(
        targetValue = if (started) 1f else 0.72f,
        animationSpec = tween(durationMillis = 480, easing = FastOutSlowInEasing),
        label = "emblemScale"
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.radialGradient(
                    colors = listOf(
                        profile.surfaceColor,
                        Color(0xFF030406),
                        Color.Black
                    )
                )
            )
            .clickable(
                indication = null,
                interactionSource = remember { MutableInteractionSource() }
            ) { onSkip() },
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            ConsoleBootEmblem(
                profile = profile,
                pulseProgress = pulseProgress,
                modifier = Modifier
                    .size(210.dp)
                    .graphicsLayer {
                        scaleX = emblemScale
                        scaleY = emblemScale
                        alpha = (pulseProgress * 1.4f).coerceIn(0f, 1f)
                    }
            )

            Spacer(modifier = Modifier.height(6.dp))

            val dots = ".".repeat(showDots)
            Text(
                text = "Launching ${profile.displayName}$dots",
                color = Color.White.copy(alpha = 0.92f),
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 0.4.sp
            )

            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = profile.emulatorHint,
                color = profile.accentColor.copy(alpha = 0.8f),
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium,
                letterSpacing = 0.8.sp
            )
        }
    }
}
