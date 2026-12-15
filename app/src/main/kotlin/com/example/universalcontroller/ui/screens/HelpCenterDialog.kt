package com.example.universalcontroller.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Usb
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties

private enum class HelpTab(val title: String) {
    CONNECT("How to Connect"),
    NINTENDO("Wii U & Nintendo"),
    REAL_CONSOLES("Real Consoles FAQ")
}

@Composable
fun HelpCenterDialog(
    accentColor: Color,
    onDismiss: () -> Unit
) {
    var activeTab by remember { mutableStateOf(HelpTab.CONNECT) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(0.80f)
                .clip(RoundedCornerShape(22.dp))
                .background(Color(0xFF0E131B).copy(alpha = 0.97f))
                .border(1.4.dp, accentColor.copy(alpha = 0.45f), RoundedCornerShape(22.dp))
                .padding(20.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "PLAYDECK HELP & SETUP GUIDE",
                            color = accentColor,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 1.4.sp
                        )
                        Text(
                            text = "Connect Devices, Emulators & Console Compatibility",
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

                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color.Black.copy(alpha = 0.35f))
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    HelpTab.entries.forEach { tab ->
                        val selected = activeTab == tab
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(9.dp))
                                .background(if (selected) accentColor.copy(alpha = 0.35f) else Color.Transparent)
                                .border(
                                    1.dp,
                                    if (selected) accentColor else Color.Transparent,
                                    RoundedCornerShape(9.dp)
                                )
                                .clickable { activeTab = tab }
                                .padding(vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = tab.title,
                                color = if (selected) Color.White else Color.White.copy(alpha = 0.58f),
                                fontSize = 11.sp,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                when (activeTab) {
                    HelpTab.CONNECT -> {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            HelpStepCard(
                                icon = Icons.Rounded.Bluetooth,
                                accent = Color(0xFF00E676),
                                title = "Option 1: Direct Bluetooth HID (Recommended · Zero Software Needed)",
                                steps = listOf(
                                    "Works out-of-the-box on Windows, macOS, Linux, Steam Deck, Android, Android TV & iPadOS — no Python, no servers, no drivers.",
                                    "In Settings -> Connection, verify 'Driverless HID Gamepad Service' says Active (it starts automatically).",
                                    "Tap 'Make Discoverable', then pair your phone from your laptop or target device's Bluetooth settings.",
                                    "Once paired, PlayDeck auto-connects as a native Gamepad (or tap Connect next to your device in Paired Devices).",
                                    "PC game ignoring DirectInput? Toggle 'Universal Keyboard Mode (WASD + Keys)' in Settings -> Connection (Left Stick/D-Pad=WASD, Right Stick=Arrows, A=Space, B=Backspace, X=J, Y=K, LB/RB=Q/E, LT/RT=Shift/Enter, Start=Esc).",
                                    "Tip: If your phone was previously paired for audio/files, Remove Device on the PC first and re-pair while PlayDeck is open."
                                ),
                                codeSnippet = null
                            )
                            HelpStepCard(
                                icon = Icons.Rounded.Wifi,
                                accent = Color(0xFF38BDF8),
                                title = "Option 2: Wi-Fi Wireless (UDP · Optional PC Server for Gyro & Touch)",
                                steps = listOf(
                                    "Only needed if you want Cemu/Dolphin DSU motion & touch screen or ViGEm rumble over Wi-Fi.",
                                    "On Windows, install ViGEmBus driver and run: pip install -r pc_companion/requirements.txt",
                                    "Start the companion server on your PC: python companion_server.py --mode xbox",
                                    "In PlayDeck -> Settings -> Connection, select Wi-Fi (Server), enter your PC IP, and tap Connect."
                                ),
                                codeSnippet = "python companion_server.py --mode xbox"
                            )
                            HelpStepCard(
                                icon = Icons.Rounded.Usb,
                                accent = Color(0xFFA78BFA),
                                title = "Option 3: Wired USB (1ms Latency · Optional PC Server)",
                                steps = listOf(
                                    "Enable USB Debugging on your Android phone and plug in via USB cable.",
                                    "Run the ADB port tunnel on your PC, then start companion_server.py.",
                                    "In PlayDeck -> Settings -> Connection, pick USB (Server) and tap Connect."
                                ),
                                codeSnippet = "adb reverse tcp:8080 tcp:8080"
                            )
                        }
                    }

                    HelpTab.NINTENDO -> {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            HelpStepCard(
                                icon = Icons.Rounded.CheckCircle,
                                accent = Color(0xFF009AC7),
                                title = "Nintendo Wii U (Cemu) — Full Gyro + Center Touch LCD",
                                steps = listOf(
                                    "Run companion_server.py --mode xbox (it automatically starts a Cemuhook DSU Server on 127.0.0.1:26760).",
                                    "In Cemu -> Options -> Input settings -> Controller 1: Emulate 'Wii U GamePad' with XInput.",
                                    "Open Options -> GamePad motion source -> select DSU1 (127.0.0.1:26760) for BOTW gyro shrines & Splatoon!",
                                    "Use PlayDeck's center Wii U LCD pad to tap/drag the GamePad touch screen."
                                ),
                                codeSnippet = "DSU Motion Server: 127.0.0.1:26760 (Auto-started)"
                            )
                            HelpStepCard(
                                icon = Icons.Rounded.CheckCircle,
                                accent = Color(0xFF7CE8FF),
                                title = "Wii / GameCube (Dolphin) & N64 / SNES / 3DS",
                                steps = listOf(
                                    "Dolphin (Wii + Nunchuk): Enable Alternate Input Sources -> DSU Client (127.0.0.1:26760) for IR & MotionPlus. Tap SHAKE button for spin tricks!",
                                    "GameCube (Dolphin): Uses Octagonal Gate stick, Yellow C-Stick, analog L/R triggers, and Z bumper.",
                                    "SNES: Enable the TURBO toggle on the bridge for classic 16-bit rapid-fire!"
                                ),
                                codeSnippet = null
                            )
                        }
                    }

                    HelpTab.REAL_CONSOLES -> {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            HelpStepCard(
                                icon = Icons.Rounded.Info,
                                accent = Color(0xFF22C55E),
                                title = "Works Out-of-the-Box On:",
                                steps = listOf(
                                    "Windows, macOS, Linux PCs & Handhelds (Steam Deck, ROG Ally, Legion Go) via Bluetooth HID, Wi-Fi UDP, or USB.",
                                    "Android TV, Nvidia Shield TV, Google TV & Android handhelds (Retroid, Odin) via direct Bluetooth HID.",
                                    "PS Remote Play & Xbox Cloud / Remote Play running on PC or Android."
                                ),
                                codeSnippet = null
                            )
                            HelpStepCard(
                                icon = Icons.Rounded.Info,
                                accent = Color(0xFFF59E0B),
                                title = "Stock Unmodded Consoles (Switch, Wii U, PS5, Xbox):",
                                steps = listOf(
                                    "Stock Nintendo Switch & Wii U: Do NOT accept generic Android Bluetooth HID directly—Switch verifies Joy-Con/Pro SPI flash replies and Wii U uses a proprietary 5GHz Wi-Fi Direct chip for the GamePad.",
                                    "Modded Consoles: A homebrewed Switch running Mission Control or a modded Wii U running Bloopair / HID-to-VPAD CAN pair generic/HID gamepads.",
                                    "Stock PS5 & Xbox Series X|S: Require hardware security auth chips unless bridged through Remote Play or a physical USB adapter (e.g. GIMX / Titan Two)."
                                ),
                                codeSnippet = null
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HelpStepCard(
    icon: ImageVector,
    accent: Color,
    title: String,
    steps: List<String>,
    codeSnippet: String?
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(Color.White.copy(alpha = 0.05f))
            .border(1.dp, accent.copy(alpha = 0.28f), RoundedCornerShape(14.dp))
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(16.dp))
            Text(text = title, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold)
        }
        steps.forEachIndexed { idx, step ->
            Text(
                text = "${idx + 1}. $step",
                color = Color.White.copy(alpha = 0.78f),
                fontSize = 11.sp,
                lineHeight = 16.sp
            )
        }
        if (!codeSnippet.isNullOrBlank()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color(0xFF070A0F))
                    .padding(horizontal = 10.dp, vertical = 7.dp)
            ) {
                Text(
                    text = codeSnippet,
                    color = Color(0xFF00E676),
                    fontSize = 11.sp,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}
