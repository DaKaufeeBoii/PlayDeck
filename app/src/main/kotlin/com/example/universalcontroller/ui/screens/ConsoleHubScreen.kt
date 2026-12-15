package com.example.universalcontroller.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.HelpOutline
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Usb
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.universalcontroller.model.ConsoleCategory
import com.example.universalcontroller.model.ControllerProfile
import com.example.universalcontroller.transport.TransportMode
import com.example.universalcontroller.ui.components.ConsoleCardBadge
import com.example.universalcontroller.ui.components.ConsoleHeroArtwork
import com.example.universalcontroller.viewmodel.ControllerViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun ConsoleHubScreen(
    viewModel: ControllerViewModel,
    onOpenSettings: () -> Unit,
    onOpenThemes: () -> Unit,
    onOpenHelp: () -> Unit,
    modifier: Modifier = Modifier
) {
    val focusedProfile by viewModel.hubFocusedProfile.collectAsState()
    val isConnected by viewModel.isConnected.collectAsState()
    val latencyMs by viewModel.latencyMs.collectAsState()
    val transportMode by viewModel.transportMode.collectAsState()
    val availableUpdate by viewModel.availableUpdate.collectAsState()
    val updateProgress by viewModel.updateDownloadProgress.collectAsState()
    var showUpdateDialog by remember { mutableStateOf(false) }

    var selectedCategory by remember { mutableStateOf(ConsoleCategory.ALL) }
    val filteredProfiles = remember(selectedCategory) {
        ControllerProfile.entries.filter { selectedCategory in it.categories }
    }

    // Ensure focused profile stays inside current category filter
    LaunchedEffect(selectedCategory) {
        if (focusedProfile !in filteredProfiles && filteredProfiles.isNotEmpty()) {
            viewModel.focusHubProfile(filteredProfiles.first())
        }
    }

    val primaryGlow by animateColorAsState(
        targetValue = focusedProfile.glowColor,
        animationSpec = tween(550, easing = FastOutSlowInEasing),
        label = "primaryGlow"
    )
    val accentGlow by animateColorAsState(
        targetValue = focusedProfile.accentColor,
        animationSpec = tween(550, easing = FastOutSlowInEasing),
        label = "accentGlow"
    )
    val baseBg by animateColorAsState(
        targetValue = focusedProfile.surfaceColor,
        animationSpec = tween(550, easing = FastOutSlowInEasing),
        label = "baseBg"
    )

    var clockText by remember { mutableStateOf(formatNowTime()) }
    LaunchedEffect(Unit) {
        while (true) {
            clockText = formatNowTime()
            delay(15_000L)
        }
    }

    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(baseBg)
    ) {
        val compactHeight = maxHeight < 380.dp

        // Dynamic Console OS Atmospheric Canvas Backdrop
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(
                        primaryGlow.copy(alpha = 0.42f),
                        baseBg.copy(alpha = 0.94f),
                        Color(0xFF04060A)
                    ),
                    center = Offset(size.width * 0.72f, size.height * 0.35f),
                    radius = size.width * 0.78f
                )
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        accentGlow.copy(alpha = 0.16f),
                        Color.Transparent
                    ),
                    center = Offset(size.width * 0.18f, size.height * 0.85f),
                    radius = size.width * 0.45f
                ),
                radius = size.width * 0.45f,
                center = Offset(size.width * 0.18f, size.height * 0.85f)
            )
            // Subtle micro-grid texture for console dashboard depth
            val step = 28.dp.toPx()
            var x = step
            while (x < size.width) {
                var y = step
                while (y < size.height) {
                    drawCircle(
                        color = Color.White.copy(alpha = 0.035f),
                        radius = 1.dp.toPx(),
                        center = Offset(x, y)
                    )
                    y += step
                }
                x += step
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 24.dp, vertical = if (compactHeight) 10.dp else 14.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // 1. TOP CONSOLE OS HEADER
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Left: Brand + Category Tabs
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(Color.White.copy(alpha = 0.08f))
                            .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(50))
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(accentGlow)
                        )
                        Text(
                            text = "PLAYDECK",
                            color = Color.White,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 1.4.sp
                        )
                    }

                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(Color.Black.copy(alpha = 0.28f))
                            .border(1.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(50))
                            .padding(3.dp),
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        ConsoleCategory.entries.forEach { category ->
                            val selected = selectedCategory == category
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .background(
                                        if (selected) Color.White.copy(alpha = 0.18f)
                                        else Color.Transparent
                                    )
                                    .clickable { selectedCategory = category }
                                    .padding(horizontal = 11.dp, vertical = 5.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = category.label,
                                    color = if (selected) Color.White else Color.White.copy(alpha = 0.58f),
                                    fontSize = 11.sp,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                )
                            }
                        }
                    }
                }

                // Right: Update Pill (when available) + Transport Status Pill + Settings + Live Clock
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (availableUpdate != null) {
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(accentGlow.copy(alpha = 0.24f))
                                .border(1.dp, accentGlow, RoundedCornerShape(50))
                                .clickable { showUpdateDialog = true }
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Download,
                                contentDescription = "Update Available",
                                tint = accentGlow,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = "Update",
                                color = Color.White,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                    val transportIcon = when (transportMode) {
                        TransportMode.WIFI_UDP -> Icons.Rounded.Wifi
                        TransportMode.USB_WIRED -> Icons.Rounded.Usb
                        TransportMode.BLUETOOTH_HID -> Icons.Rounded.Bluetooth
                    }
                    val transportLabel = when (transportMode) {
                        TransportMode.WIFI_UDP -> "Wi-Fi UDP"
                        TransportMode.USB_WIRED -> "USB Wired"
                        TransportMode.BLUETOOTH_HID -> "Bluetooth"
                    }

                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(Color.White.copy(alpha = 0.08f))
                            .border(
                                1.dp,
                                if (isConnected) Color(0xFF00E676).copy(alpha = 0.45f)
                                else Color.White.copy(alpha = 0.14f),
                                RoundedCornerShape(50)
                            )
                            .clickable { onOpenSettings() }
                            .padding(horizontal = 11.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(if (isConnected) Color(0xFF00E676) else Color(0xFFFFB74D))
                        )
                        Icon(
                            imageVector = transportIcon,
                            contentDescription = transportLabel,
                            tint = Color.White.copy(alpha = 0.85f),
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = if (isConnected) "$transportLabel · ${latencyMs}ms" else "$transportLabel · Setup",
                            color = Color.White,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.08f))
                            .border(1.dp, Color.White.copy(alpha = 0.12f), CircleShape)
                            .clickable { onOpenThemes() },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Palette,
                            contentDescription = "Themes & Artwork",
                            tint = Color.White,
                            modifier = Modifier.size(16.dp)
                        )
                    }

                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.08f))
                            .border(1.dp, Color.White.copy(alpha = 0.12f), CircleShape)
                            .clickable { onOpenHelp() },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.HelpOutline,
                            contentDescription = "Connection Help",
                            tint = Color.White,
                            modifier = Modifier.size(16.dp)
                        )
                    }

                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.08f))
                            .border(1.dp, Color.White.copy(alpha = 0.12f), CircleShape)
                            .clickable { onOpenSettings() },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Settings,
                            contentDescription = "Connection & Settings",
                            tint = Color.White,
                            modifier = Modifier.size(16.dp)
                        )
                    }

                    Text(
                        text = clockText,
                        color = Color.White.copy(alpha = 0.85f),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 0.5.sp
                    )
                }
            }

            // 2. HERO SPOTLIGHT STAGE
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(vertical = if (compactHeight) 6.dp else 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Left Hero Typography & Actions
                AnimatedContent(
                    targetState = focusedProfile,
                    transitionSpec = {
                        (fadeIn(tween(260)) + slideInVertically(tween(260)) { it / 12 })
                            .togetherWith(fadeOut(tween(180)))
                    },
                    modifier = Modifier.weight(0.56f),
                    label = "heroInfo"
                ) { profile ->
                    Column(
                        verticalArrangement = Arrangement.Center,
                        modifier = Modifier.padding(end = 12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = profile.brandTag,
                                color = profile.accentColor,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = 1.6.sp
                            )
                            Text(
                                text = "•",
                                color = Color.White.copy(alpha = 0.35f),
                                fontSize = 11.sp
                            )
                            Text(
                                text = profile.emulatorHint,
                                color = Color.White.copy(alpha = 0.65f),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }

                        Spacer(modifier = Modifier.height(4.dp))

                        Text(
                            text = profile.displayName,
                            color = Color.White,
                            fontSize = if (compactHeight) 26.sp else 31.sp,
                            fontWeight = FontWeight.ExtraBold,
                            lineHeight = if (compactHeight) 30.sp else 35.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )

                        Spacer(modifier = Modifier.height(6.dp))

                        Text(
                            text = profile.tagline,
                            color = Color.White.copy(alpha = 0.76f),
                            fontSize = 13.sp,
                            lineHeight = 18.sp,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )

                        Spacer(modifier = Modifier.height(if (compactHeight) 8.dp else 12.dp))

                        // Feature Capability Chips
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            profile.capabilities.take(4).forEach { cap ->
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(Color.White.copy(alpha = 0.08f))
                                        .border(1.dp, Color.White.copy(alpha = 0.11f), RoundedCornerShape(8.dp))
                                        .padding(horizontal = 8.dp, vertical = 4.dp)
                                ) {
                                    Text(
                                        text = cap,
                                        color = Color.White.copy(alpha = 0.88f),
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(if (compactHeight) 10.dp else 14.dp))

                        // Launch CTA + Connection Setup Row
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                modifier = Modifier
                                    .shadow(
                                        elevation = 14.dp,
                                        shape = RoundedCornerShape(50),
                                        ambientColor = profile.glowColor,
                                        spotColor = profile.glowColor
                                    )
                                    .clip(RoundedCornerShape(50))
                                    .background(
                                        Brush.horizontalGradient(
                                            colors = listOf(profile.primaryColor, profile.accentColor)
                                        )
                                    )
                                    .border(1.2.dp, Color.White.copy(alpha = 0.55f), RoundedCornerShape(50))
                                    .clickable { viewModel.launchController(profile) }
                                    .padding(horizontal = 18.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.PlayArrow,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = "Launch Controller",
                                    color = Color.White,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }

                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .background(Color.White.copy(alpha = 0.08f))
                                    .border(1.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(50))
                                    .clickable { onOpenSettings() }
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Tune,
                                    contentDescription = null,
                                    tint = Color.White.copy(alpha = 0.9f),
                                    modifier = Modifier.size(15.dp)
                                )
                                Text(
                                    text = if (isConnected) "Link Active" else "Pair / Connect",
                                    color = Color.White.copy(alpha = 0.92f),
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }

                // Right Hero Interactive Hardware Visual
                Box(
                    modifier = Modifier
                        .weight(0.44f)
                        .fillMaxHeight()
                        .clickable { viewModel.launchController(focusedProfile) },
                    contentAlignment = Alignment.Center
                ) {
                    ConsoleHeroArtwork(
                        profile = focusedProfile,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }

            // 3. BOTTOM CONSOLE CAROUSEL DOCK
            LazyRow(
                state = listState,
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                items(filteredProfiles, key = { it.id }) { profile ->
                    val isSelected = profile == focusedProfile
                    val idx = filteredProfiles.indexOf(profile)
                    ConsoleCarouselCard(
                        profile = profile,
                        isSelected = isSelected,
                        compact = compactHeight,
                        onClick = {
                            if (isSelected) {
                                viewModel.launchController(profile)
                            } else {
                                viewModel.focusHubProfile(profile)
                                scope.launch {
                                    listState.animateScrollToItem((idx - 1).coerceAtLeast(0))
                                }
                            }
                        }
                    )
                }
            }
        }

        if (showUpdateDialog && availableUpdate != null) {
            val info = availableUpdate!!
            androidx.compose.ui.window.Dialog(onDismissRequest = { if (updateProgress == null) showUpdateDialog = false }) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .background(Color(0xFF0E131B).copy(alpha = 0.97f))
                        .border(1.4.dp, accentGlow.copy(alpha = 0.5f), RoundedCornerShape(20.dp))
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "UPDATE AVAILABLE · ${info.versionTag.uppercase()}",
                        color = accentGlow,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 1.2.sp
                    )
                    Text(
                        text = info.title,
                        color = Color.White,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold
                    )
                    if (info.releaseNotes.isNotBlank()) {
                        Text(
                            text = info.releaseNotes,
                            color = Color.White.copy(alpha = 0.75f),
                            fontSize = 12.sp,
                            maxLines = 5,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (updateProgress != null) {
                        LinearProgressIndicator(
                            progress = { updateProgress ?: 0f },
                            modifier = Modifier.fillMaxWidth(),
                            color = accentGlow
                        )
                        Text(
                            text = "Downloading PlayDeck-Controller.apk (${((updateProgress ?: 0f) * 100).toInt()}%)...",
                            color = Color.White.copy(alpha = 0.7f),
                            fontSize = 11.sp
                        )
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = { viewModel.downloadAndInstallUpdate() },
                                modifier = Modifier.weight(1f),
                                colors = ButtonDefaults.buttonColors(containerColor = focusedProfile.primaryColor)
                            ) {
                                Text("Download & Install", fontWeight = FontWeight.Bold)
                            }
                            Button(
                                onClick = {
                                    showUpdateDialog = false
                                    viewModel.dismissUpdate()
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1E293B))
                            ) {
                                Text("Later")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ConsoleCarouselCard(
    profile: ControllerProfile,
    isSelected: Boolean,
    compact: Boolean,
    onClick: () -> Unit
) {
    val scale by animateFloatAsState(
        targetValue = if (isSelected) 1.05f else 0.96f,
        animationSpec = tween(220, easing = FastOutSlowInEasing),
        label = "cardScale"
    )
    val cardHeight by animateDpAsState(
        targetValue = when {
            compact && isSelected -> 84.dp
            compact -> 76.dp
            isSelected -> 94.dp
            else -> 84.dp
        },
        animationSpec = tween(220),
        label = "cardHeight"
    )

    Box(
        modifier = Modifier
            .width(if (isSelected) 156.dp else 138.dp)
            .height(cardHeight)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .shadow(
                elevation = if (isSelected) 14.dp else 2.dp,
                shape = RoundedCornerShape(16.dp),
                ambientColor = if (isSelected) profile.glowColor else Color.Black,
                spotColor = if (isSelected) profile.glowColor else Color.Black
            )
            .clip(RoundedCornerShape(16.dp))
            .background(
                if (isSelected) {
                    Brush.verticalGradient(
                        colors = listOf(
                            profile.primaryColor.copy(alpha = 0.42f),
                            Color(0xFF101520).copy(alpha = 0.95f)
                        )
                    )
                } else {
                    Brush.verticalGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.10f),
                            Color(0xFF0A0D14).copy(alpha = 0.85f)
                        )
                    )
                }
            )
            .border(
                width = if (isSelected) 2.dp else 1.dp,
                color = if (isSelected) profile.accentColor else Color.White.copy(alpha = 0.12f),
                shape = RoundedCornerShape(16.dp)
            )
            .clickable { onClick() }
            .padding(horizontal = 10.dp, vertical = 8.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                ConsoleCardBadge(
                    profile = profile,
                    size = if (compact) 32.dp else 38.dp,
                    isFocused = isSelected
                )
                if (isSelected) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(profile.accentColor.copy(alpha = 0.22f))
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = "READY",
                            color = profile.accentColor,
                            fontSize = 8.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 0.8.sp
                        )
                    }
                }
            }

            Column {
                Text(
                    text = profile.shortName,
                    color = Color.White,
                    fontSize = 12.sp,
                    fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = if (isSelected) "Tap again to launch" else profile.brandTag,
                    color = if (isSelected) profile.accentColor else Color.White.copy(alpha = 0.48f),
                    fontSize = 9.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

private fun formatNowTime(): String {
    return SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())
}
