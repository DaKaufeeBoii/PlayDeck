package com.example.universalcontroller.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.HelpOutline
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.ScreenRotation
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.universalcontroller.model.ControllerProfile

/**
 * Translucent Frosted Console Guide Overlay Drawer inspired by Xbox Series X|S Guide.
 */
@Composable
fun ConsoleGuideDrawer(
    visible: Boolean,
    activeProfile: ControllerProfile,
    isConnected: Boolean,
    statusMessage: String,
    isGyroEnabled: Boolean,
    showTouchpad: Boolean,
    hapticsEnabled: Boolean,
    onDismiss: () -> Unit,
    onReturnToHub: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenThemes: () -> Unit,
    onOpenHelp: () -> Unit,
    onToggleGyro: () -> Unit,
    onToggleTouchpad: () -> Unit,
    onToggleHaptics: () -> Unit,
    onSelectProfile: (ControllerProfile) -> Unit
) {
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(),
        exit = fadeOut()
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.56f))
                .clickable(
                    indication = null,
                    interactionSource = remember { MutableInteractionSource() }
                ) { onDismiss() }
        )
    }

    AnimatedVisibility(
        visible = visible,
        enter = slideInHorizontally(initialOffsetX = { -it }) + fadeIn(),
        exit = slideOutHorizontally(targetOffsetX = { -it }) + fadeOut()
    ) {
        Box(
            modifier = Modifier
                .fillMaxHeight()
                .padding(12.dp)
                .width(305.dp)
                .clip(RoundedCornerShape(22.dp))
                .background(Color(0xFF0E131B).copy(alpha = 0.94f))
                .border(1.4.dp, activeProfile.accentColor.copy(alpha = 0.45f), RoundedCornerShape(22.dp))
                .clickable(
                    indication = null,
                    interactionSource = remember { MutableInteractionSource() }
                ) { /* consume clicks inside drawer */ }
                .padding(14.dp)
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ConsoleCardBadge(profile = activeProfile, size = 28.dp, isFocused = true)
                        Column {
                            Text(
                                text = "CONSOLE GUIDE",
                                color = activeProfile.accentColor,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = 1.2.sp
                            )
                            Text(
                                text = activeProfile.shortName,
                                color = Color.White,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.08f))
                            .clickable { onDismiss() },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Close Guide",
                            tint = Color.White,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Primary Actions (Console Hub & Settings)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    GuideActionTile(
                        icon = Icons.Rounded.Home,
                        label = "Console Hub",
                        accentColor = activeProfile.accentColor,
                        highlighted = true,
                        modifier = Modifier.weight(1f),
                        onClick = {
                            onDismiss()
                            onReturnToHub()
                        }
                    )
                    GuideActionTile(
                        icon = Icons.Rounded.Settings,
                        label = if (isConnected) "Connected" else "Connect",
                        accentColor = if (isConnected) Color(0xFF00E676) else Color(0xFFFFB74D),
                        highlighted = false,
                        modifier = Modifier.weight(1f),
                        onClick = {
                            onDismiss()
                            onOpenSettings()
                        }
                    )
                }

                Spacer(modifier = Modifier.height(6.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    GuideActionTile(
                        icon = Icons.Rounded.Palette,
                        label = "Themes & Art",
                        accentColor = activeProfile.accentColor,
                        highlighted = false,
                        modifier = Modifier.weight(1f),
                        onClick = {
                            onDismiss()
                            onOpenThemes()
                        }
                    )
                    GuideActionTile(
                        icon = Icons.Rounded.HelpOutline,
                        label = "Help Guide",
                        accentColor = Color(0xFF38BDF8),
                        highlighted = false,
                        modifier = Modifier.weight(1f),
                        onClick = {
                            onDismiss()
                            onOpenHelp()
                        }
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Quick Hardware Toggles Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    GuideToggleChip(
                        icon = Icons.Rounded.ScreenRotation,
                        label = "Gyro",
                        active = isGyroEnabled,
                        accent = activeProfile.accentColor,
                        modifier = Modifier.weight(1f),
                        onClick = onToggleGyro
                    )
                    GuideToggleChip(
                        icon = Icons.Rounded.TouchApp,
                        label = "Screen",
                        active = showTouchpad,
                        accent = activeProfile.accentColor,
                        modifier = Modifier.weight(1f),
                        onClick = onToggleTouchpad
                    )
                    GuideToggleChip(
                        icon = Icons.Rounded.Vibration,
                        label = "Haptics",
                        active = hapticsEnabled,
                        accent = activeProfile.accentColor,
                        modifier = Modifier.weight(1f),
                        onClick = onToggleHaptics
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                Text(
                    text = "SWITCH CONSOLE PROFILE",
                    color = Color.White.copy(alpha = 0.52f),
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp
                )

                Spacer(modifier = Modifier.height(6.dp))

                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    items(ControllerProfile.entries, key = { it.id }) { profile ->
                        val selected = profile == activeProfile
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(
                                    if (selected) profile.primaryColor.copy(alpha = 0.30f)
                                    else Color.White.copy(alpha = 0.05f)
                                )
                                .border(
                                    width = if (selected) 1.4.dp else 1.dp,
                                    color = if (selected) profile.accentColor else Color.White.copy(alpha = 0.08f),
                                    shape = RoundedCornerShape(12.dp)
                                )
                                .clickable {
                                    onSelectProfile(profile)
                                    onDismiss()
                                }
                                .padding(horizontal = 10.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            ConsoleCardBadge(profile = profile, size = 28.dp, isFocused = selected)
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = profile.shortName,
                                    color = Color.White,
                                    fontSize = 12.sp,
                                    fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.SemiBold
                                )
                                Text(
                                    text = profile.emulatorHint,
                                    color = if (selected) profile.accentColor else Color.White.copy(alpha = 0.45f),
                                    fontSize = 9.sp
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = statusMessage,
                    color = if (isConnected) Color(0xFF00E676) else Color.White.copy(alpha = 0.55f),
                    fontSize = 10.sp,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun GuideActionTile(
    icon: ImageVector,
    label: String,
    accentColor: Color,
    highlighted: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(
                if (highlighted) accentColor.copy(alpha = 0.20f) else Color.White.copy(alpha = 0.07f)
            )
            .border(
                1.dp,
                if (highlighted) accentColor else Color.White.copy(alpha = 0.14f),
                RoundedCornerShape(12.dp)
            )
            .clickable { onClick() }
            .padding(horizontal = 10.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = accentColor,
            modifier = Modifier.size(16.dp)
        )
        Text(
            text = label,
            color = Color.White,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
private fun GuideToggleChip(
    icon: ImageVector,
    label: String,
    active: Boolean,
    accent: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(if (active) accent.copy(alpha = 0.26f) else Color.White.copy(alpha = 0.05f))
            .border(
                1.dp,
                if (active) accent.copy(alpha = 0.7f) else Color.White.copy(alpha = 0.10f),
                RoundedCornerShape(10.dp)
            )
            .clickable { onClick() }
            .padding(horizontal = 6.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = if (active) Color.White else Color.White.copy(alpha = 0.45f),
            modifier = Modifier.size(13.dp)
        )
        Spacer(modifier = Modifier.width(4.dp))
        Text(
            text = label,
            color = if (active) Color.White else Color.White.copy(alpha = 0.55f),
            fontSize = 10.sp,
            fontWeight = FontWeight.SemiBold
        )
    }
}
