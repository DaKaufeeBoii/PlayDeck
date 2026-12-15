package com.example.universalcontroller.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.universalcontroller.model.ArtworkPreset
import com.example.universalcontroller.ui.components.ControllerArtworkBackdrop
import com.example.universalcontroller.ui.components.drawPresetArtwork
import com.example.universalcontroller.viewmodel.ControllerViewModel

private val ACCENT_SWATCHES: List<Pair<String, Long?>> = listOf(
    "Auto" to null,
    "Cyan" to 0xFF29D4FF,
    "Crimson" to 0xFFE60012,
    "Emerald" to 0xFF22C55E,
    "Indigo" to 0xFF8B5CF6,
    "Gold" to 0xFFFACC15
)

@Composable
fun ThemeStudioDialog(
    viewModel: ControllerViewModel,
    onDismiss: () -> Unit
) {
    val activeProfile by viewModel.activeProfile.collectAsState()
    val themeConfig by viewModel.themeConfig.collectAsState()

    val effectiveAccent = themeConfig.customAccentHex?.let { Color(it) } ?: activeProfile.accentColor

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            viewModel.importCustomWallpaper(uri)
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(0.78f)
                .clip(RoundedCornerShape(22.dp))
                .background(Color(0xFF0E131B).copy(alpha = 0.97f))
                .border(1.4.dp, effectiveAccent.copy(alpha = 0.45f), RoundedCornerShape(22.dp))
                .padding(20.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "THEME & ARTWORK STUDIO",
                            color = effectiveAccent,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 1.4.sp
                        )
                        Text(
                            text = "Customize Controller Backdrop & Glass Keys",
                            color = Color.White,
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.08f))
                            .clickable { onDismiss() },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close", tint = Color.White, modifier = Modifier.size(18.dp))
                    }
                }

                // Live Preview Strip (Gboard-style live preview)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(92.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .border(1.dp, effectiveAccent.copy(alpha = 0.35f), RoundedCornerShape(16.dp))
                ) {
                    ControllerArtworkBackdrop(profile = activeProfile, theme = themeConfig)
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 20.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Sample glass stick / buttons preview
                        Box(
                            modifier = Modifier
                                .size(54.dp)
                                .clip(CircleShape)
                                .background(Color(0xFF1A202C).copy(alpha = themeConfig.buttonAlpha))
                                .then(
                                    if (themeConfig.showKeyBorders) Modifier.border(1.4.dp, effectiveAccent.copy(alpha = 0.65f), CircleShape)
                                    else Modifier
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("L", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        }

                        Text(
                            text = "${themeConfig.preset.title} · LIVE PREVIEW",
                            color = Color.White.copy(alpha = 0.85f),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("A", "B").forEach { lbl ->
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(CircleShape)
                                        .background(Color(0xFF1F2430).copy(alpha = themeConfig.buttonAlpha))
                                        .then(
                                            if (themeConfig.showKeyBorders) Modifier.border(1.4.dp, effectiveAccent, CircleShape)
                                            else Modifier
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(lbl, color = effectiveAccent, fontWeight = FontWeight.ExtraBold, fontSize = 14.sp)
                                }
                            }
                        }
                    }
                }

                // Artwork Preset Strip + Gallery Picker
                Text(
                    text = "GAME ARTWORK & BACKDROPS",
                    color = Color.White.copy(alpha = 0.6f),
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp
                )
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(vertical = 2.dp)
                ) {
                    items(ArtworkPreset.entries) { preset ->
                        val selected = themeConfig.preset == preset
                        Box(
                            modifier = Modifier
                                .width(136.dp)
                                .height(74.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .border(
                                    width = if (selected) 2.dp else 1.dp,
                                    color = if (selected) effectiveAccent else Color.White.copy(alpha = 0.14f),
                                    shape = RoundedCornerShape(14.dp)
                                )
                                .clickable {
                                    if (preset == ArtworkPreset.CUSTOM_GALLERY) {
                                        photoPicker.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                        )
                                    } else {
                                        viewModel.updateThemeConfig(themeConfig.copy(preset = preset))
                                    }
                                }
                        ) {
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                drawPresetArtwork(preset, activeProfile)
                            }
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(Color.Black.copy(alpha = 0.35f))
                                    .padding(8.dp),
                                contentAlignment = Alignment.BottomStart
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    if (preset == ArtworkPreset.CUSTOM_GALLERY) {
                                        Icon(Icons.Rounded.Image, contentDescription = null, tint = Color.White, modifier = Modifier.size(13.dp))
                                    }
                                    Text(
                                        text = preset.title,
                                        color = Color.White,
                                        fontSize = 11.sp,
                                        fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }

                // Sliders & Gboard Controls
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(18.dp)
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Artwork Dim: ${(themeConfig.backgroundDim * 100).toInt()}%",
                            color = Color.White,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Slider(
                            value = themeConfig.backgroundDim,
                            onValueChange = { viewModel.updateThemeConfig(themeConfig.copy(backgroundDim = it)) },
                            valueRange = 0f..0.85f,
                            colors = SliderDefaults.colors(thumbColor = effectiveAccent, activeTrackColor = effectiveAccent)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Button Opacity: ${(themeConfig.buttonAlpha * 100).toInt()}%",
                            color = Color.White,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Slider(
                            value = themeConfig.buttonAlpha,
                            onValueChange = { viewModel.updateThemeConfig(themeConfig.copy(buttonAlpha = it)) },
                            valueRange = 0.25f..1.0f,
                            colors = SliderDefaults.colors(thumbColor = effectiveAccent, activeTrackColor = effectiveAccent)
                        )
                    }
                }

                // Key Borders Switch + Accent Tint Swatches
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Key Borders", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                        Switch(
                            checked = themeConfig.showKeyBorders,
                            onCheckedChange = { viewModel.updateThemeConfig(themeConfig.copy(showKeyBorders = it)) },
                            colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = effectiveAccent)
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text("Tint:", color = Color.White.copy(alpha = 0.65f), fontSize = 12.sp)
                        ACCENT_SWATCHES.forEach { (name, hex) ->
                            val swatchColor = hex?.let { Color(it) } ?: activeProfile.accentColor
                            val selected = themeConfig.customAccentHex == hex
                            Box(
                                modifier = Modifier
                                    .size(26.dp)
                                    .clip(CircleShape)
                                    .background(swatchColor)
                                    .border(
                                        width = if (selected) 2.4.dp else 1.dp,
                                        color = if (selected) Color.White else Color.White.copy(alpha = 0.25f),
                                        shape = CircleShape
                                    )
                                    .clickable {
                                        viewModel.updateThemeConfig(themeConfig.copy(customAccentHex = hex))
                                    }
                            )
                        }
                    }
                }
            }
        }
    }
}
