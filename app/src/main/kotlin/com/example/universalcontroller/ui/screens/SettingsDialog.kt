package com.example.universalcontroller.ui.screens

import android.annotation.SuppressLint
import android.net.Uri
import androidx.compose.ui.platform.LocalContext
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.codescanner.GmsBarcodeScannerOptions
import com.google.mlkit.vision.codescanner.GmsBarcodeScanning
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.universalcontroller.BuildConfig
import com.example.universalcontroller.model.KeyboardPreset
import com.example.universalcontroller.model.StickCurve
import com.example.universalcontroller.transport.TransportMode
import com.example.universalcontroller.viewmodel.ControllerViewModel

private enum class SettingsTab(val label: String) {
    CONNECTION("Connection"),
    TUNING("Controls & Motion"),
    UPDATES("Updates")
}

@Composable
fun SettingsDialog(
    viewModel: ControllerViewModel,
    onRequestBluetoothPermission: () -> Unit = {},
    onDismiss: () -> Unit
) {
    val activeProfile by viewModel.activeProfile.collectAsState()
    val transportMode by viewModel.transportMode.collectAsState()
    val isConnected by viewModel.isConnected.collectAsState()
    val statusMessage by viewModel.statusMessage.collectAsState()
    val pollingRateHz by viewModel.pollingRateHz.collectAsState()
    val bondedDevices by viewModel.bluetoothBondedDevices.collectAsState()
    val connectedDevice by viewModel.bluetoothConnectedDevice.collectAsState()
    val isSdpRegistered by viewModel.isBluetoothSdpRegistered.collectAsState()
    val isBluetoothEnabled by viewModel.isBluetoothEnabled.collectAsState()
    val hasBluetoothPermission by viewModel.hasBluetoothPermission.collectAsState()
    val bluetoothKeyboardMode by viewModel.bluetoothKeyboardMode.collectAsState()
    val discoveredPcHosts by viewModel.discoveredPcHosts.collectAsState()
    val isScanningPcHosts by viewModel.isScanningPcHosts.collectAsState()
    val tuning by viewModel.tuning.collectAsState()
    val showTouchpad by viewModel.showTouchpad.collectAsState()
    val isGyroEnabled by viewModel.isGyroEnabled.collectAsState()
    val hapticsEnabled by viewModel.hapticsEnabled.collectAsState()
    val availableUpdate by viewModel.availableUpdate.collectAsState()
    val isCheckingUpdate by viewModel.isCheckingUpdate.collectAsState()
    val updateDownloadProgress by viewModel.updateDownloadProgress.collectAsState()
    val updateStatusMessage by viewModel.updateStatusMessage.collectAsState()

    var activeTab by remember { mutableStateOf(SettingsTab.CONNECTION) }
    var ipInput by remember { mutableStateOf(viewModel.hostIp) }
    var portInput by remember { mutableStateOf(viewModel.hostPort.toString()) }
    var pinInput by remember { mutableStateOf(viewModel.pairPin) }
    var qrError by remember { mutableStateOf<String?>(null) }
    var gyroSensitivity by remember { mutableStateOf(viewModel.motionSensor.sensitivity) }
    val context = LocalContext.current

    val primary = activeProfile.primaryColor
    val accent = activeProfile.accentColor

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(0.76f)
                .clip(RoundedCornerShape(22.dp))
                .background(Color(0xFF0E131B).copy(alpha = 0.97f))
                .border(1.4.dp, accent.copy(alpha = 0.4f), RoundedCornerShape(22.dp))
                .padding(20.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "CONSOLE SYSTEM SETTINGS",
                            color = accent,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 1.4.sp
                        )
                        Text(
                            text = "${activeProfile.displayName} · Link & Tuning",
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
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Close",
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Tab Switcher
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color.Black.copy(alpha = 0.35f))
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    SettingsTab.entries.forEach { tab ->
                        val selected = activeTab == tab
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(9.dp))
                                .background(
                                    if (selected) primary.copy(alpha = 0.55f) else Color.Transparent
                                )
                                .border(
                                    1.dp,
                                    if (selected) accent.copy(alpha = 0.7f) else Color.Transparent,
                                    RoundedCornerShape(9.dp)
                                )
                                .clickable { activeTab = tab }
                                .padding(vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = tab.label,
                                color = if (selected) Color.White else Color.White.copy(alpha = 0.58f),
                                fontSize = 11.sp,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                when (activeTab) {
                    SettingsTab.CONNECTION -> {
                        Text(
                            text = "TRANSPORT MODE",
                            color = Color.White.copy(alpha = 0.55f),
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.sp
                        )
                        Spacer(modifier = Modifier.height(6.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            val orderedModes = listOf(
                                TransportMode.BLUETOOTH_HID,
                                TransportMode.WIFI_UDP,
                                TransportMode.USB_WIRED
                            )
                            orderedModes.forEach { mode ->
                                val isSelected = (transportMode == mode)
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(
                                            if (isSelected) primary.copy(alpha = 0.45f)
                                            else Color.White.copy(alpha = 0.06f)
                                        )
                                        .border(
                                            1.dp,
                                            if (isSelected) accent else Color.White.copy(alpha = 0.1f),
                                            RoundedCornerShape(10.dp)
                                        )
                                        .clickable { viewModel.setTransportMode(mode) }
                                        .padding(vertical = 10.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = when (mode) {
                                            TransportMode.BLUETOOTH_HID -> "Bluetooth (No App)"
                                            TransportMode.WIFI_UDP -> "Wi-Fi (Server)"
                                            TransportMode.USB_WIRED -> "USB (Server)"
                                        },
                                        color = Color.White,
                                        fontSize = 11.sp,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        when (transportMode) {
                            TransportMode.WIFI_UDP -> {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Button(
                                            onClick = { viewModel.scanForPcHosts() },
                                            enabled = !isScanningPcHosts,
                                            modifier = Modifier.weight(1f),
                                            colors = ButtonDefaults.buttonColors(containerColor = primary)
                                        ) {
                                            Text(
                                                text = if (isScanningPcHosts) "Scanning Wi-Fi..." else "Scan Wi-Fi",
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                        Button(
                                            onClick = {
                                                qrError = null
                                                val options = GmsBarcodeScannerOptions.Builder()
                                                    .setBarcodeFormats(Barcode.FORMAT_QR_CODE)
                                                    .enableAutoZoom()
                                                    .build()
                                                GmsBarcodeScanning.getClient(context, options)
                                                    .startScan()
                                                    .addOnSuccessListener { barcode ->
                                                        val raw = barcode.rawValue ?: return@addOnSuccessListener
                                                        val parsed = Uri.parse(raw)
                                                        if (parsed.scheme == "playdeck" && parsed.host == "pair") {
                                                            val scannedIp = parsed.getQueryParameter("ip")
                                                            val scannedPort = parsed.getQueryParameter("port")?.toIntOrNull() ?: 27960
                                                            val scannedPin = parsed.getQueryParameter("pin").orEmpty()
                                                            if (!scannedIp.isNullOrBlank()) {
                                                                ipInput = scannedIp
                                                                portInput = scannedPort.toString()
                                                                pinInput = scannedPin
                                                                viewModel.connectToDiscoveredPc(scannedIp, scannedPort, scannedPin)
                                                            }
                                                        } else {
                                                            qrError = "Not a PlayDeck PC QR code"
                                                        }
                                                    }
                                                    .addOnFailureListener { e ->
                                                        qrError = e.localizedMessage ?: "QR scanner unavailable"
                                                    }
                                            },
                                            modifier = Modifier.weight(1f),
                                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1E293B))
                                        ) {
                                            Text("Scan QR Code", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                        }
                                    }

                                    if (!qrError.isNullOrBlank()) {
                                        Text(qrError!!, color = Color(0xFFFCA5A5), fontSize = 10.sp)
                                    }

                                    discoveredPcHosts.forEach { host ->
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(Color.White.copy(alpha = 0.06f))
                                                .padding(horizontal = 10.dp, vertical = 7.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(host.name, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                                Text("${host.ip}:${host.port}", color = Color.Gray, fontSize = 10.sp)
                                            }
                                            Button(
                                                onClick = {
                                                    ipInput = host.ip
                                                    portInput = host.port.toString()
                                                    viewModel.connectToDiscoveredPc(host.ip, host.port)
                                                },
                                                colors = ButtonDefaults.buttonColors(containerColor = primary),
                                                shape = RoundedCornerShape(6.dp),
                                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                                            ) {
                                                Text("Connect", fontSize = 11.sp)
                                            }
                                        }
                                    }

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        OutlinedTextField(
                                            value = ipInput,
                                            onValueChange = {
                                                ipInput = it
                                                viewModel.hostIp = it
                                            },
                                            label = { Text("PC IP") },
                                            colors = OutlinedTextFieldDefaults.colors(
                                                focusedTextColor = Color.White,
                                                unfocusedTextColor = Color.White,
                                                focusedBorderColor = accent,
                                                unfocusedBorderColor = Color.White.copy(alpha = 0.25f),
                                                focusedLabelColor = accent,
                                                unfocusedLabelColor = Color.Gray
                                            ),
                                            modifier = Modifier.weight(2f),
                                            singleLine = true
                                        )
                                        OutlinedTextField(
                                            value = portInput,
                                            onValueChange = {
                                                portInput = it
                                                it.toIntOrNull()?.let { p -> viewModel.hostPort = p }
                                            },
                                            label = { Text("Port") },
                                            colors = OutlinedTextFieldDefaults.colors(
                                                focusedTextColor = Color.White,
                                                unfocusedTextColor = Color.White,
                                                focusedBorderColor = accent,
                                                unfocusedBorderColor = Color.White.copy(alpha = 0.25f),
                                                focusedLabelColor = accent,
                                                unfocusedLabelColor = Color.Gray
                                            ),
                                            modifier = Modifier.weight(1f),
                                            singleLine = true
                                        )
                                        OutlinedTextField(
                                            value = pinInput,
                                            onValueChange = {
                                                pinInput = it.uppercase().take(6)
                                                viewModel.pairPin = pinInput
                                            },
                                            label = { Text("PIN") },
                                            colors = OutlinedTextFieldDefaults.colors(
                                                focusedTextColor = Color.White,
                                                unfocusedTextColor = Color.White,
                                                focusedBorderColor = accent,
                                                unfocusedBorderColor = Color.White.copy(alpha = 0.25f),
                                                focusedLabelColor = accent,
                                                unfocusedLabelColor = Color.Gray
                                            ),
                                            modifier = Modifier.weight(1.1f),
                                            singleLine = true
                                        )
                                    }
                                }
                            }

                            TransportMode.USB_WIRED -> {
                                Text(
                                    text = "Connect via USB cable with USB Debugging enabled, then forward port 8080:",
                                    color = Color.White.copy(alpha = 0.78f),
                                    fontSize = 12.sp
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(Color(0xFF070A0F))
                                        .border(1.dp, Color.White.copy(alpha = 0.1f), RoundedCornerShape(8.dp))
                                        .padding(10.dp)
                                ) {
                                    Text(
                                        text = "adb reverse tcp:8080 tcp:8080",
                                        color = Color(0xFF00E676),
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }

                            TransportMode.BLUETOOTH_HID -> {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text(
                                        text = "Zero-server mode: works natively on Windows, macOS, Linux, Steam Deck, Android & iPadOS with no PC software or Python scripts.",
                                        color = Color.White.copy(alpha = 0.72f),
                                        fontSize = 11.sp
                                    )

                                    ToggleSettingRow(
                                        label = "Universal Keyboard Mode (WASD + Keys)",
                                        checked = bluetoothKeyboardMode,
                                        accent = accent,
                                        onCheckedChange = { viewModel.setBluetoothKeyboardMode(it) }
                                    )
                                    if (bluetoothKeyboardMode) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            KeyboardPreset.entries.forEach { preset ->
                                                val sel = tuning.keyboardPreset == preset
                                                Box(
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .clip(RoundedCornerShape(7.dp))
                                                        .background(if (sel) primary else Color.White.copy(alpha = 0.06f))
                                                        .border(1.dp, if (sel) accent else Color.Transparent, RoundedCornerShape(7.dp))
                                                        .clickable { viewModel.setKeyboardPreset(preset) }
                                                        .padding(vertical = 6.dp, horizontal = 4.dp),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Text(
                                                        text = preset.label.substringBefore(" /"),
                                                        color = Color.White,
                                                        fontSize = 9.sp,
                                                        fontWeight = if (sel) FontWeight.Bold else FontWeight.Normal
                                                    )
                                                }
                                            }
                                        }
                                        Text(
                                            text = tuning.keyboardPreset.summary,
                                            color = Color.White.copy(alpha = 0.55f),
                                            fontSize = 10.sp
                                        )
                                    } else {
                                        Text(
                                            text = "Enable if a PC game ignores DirectInput gamepads.",
                                            color = Color.White.copy(alpha = 0.55f),
                                            fontSize = 10.sp
                                        )
                                    }

                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(if (isSdpRegistered) Color(0xFF0F3D23) else Color(0xFF263238))
                                            .padding(horizontal = 10.dp, vertical = 7.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "Driverless HID Gamepad Service",
                                            color = Color.White,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        Text(
                                            text = when {
                                                !hasBluetoothPermission -> "Permission Needed"
                                                !isBluetoothEnabled -> "Bluetooth Off"
                                                isSdpRegistered -> "Active"
                                                else -> "Registering..."
                                            },
                                            color = if (isSdpRegistered) Color(0xFF69F0AE) else Color(0xFFFFD54F),
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }

                                    if (!hasBluetoothPermission) {
                                        Button(
                                            onClick = onRequestBluetoothPermission,
                                            modifier = Modifier.fillMaxWidth(),
                                            colors = ButtonDefaults.buttonColors(containerColor = primary)
                                        ) {
                                            Text("Grant Bluetooth Permission", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                        }
                                    } else if (!isBluetoothEnabled) {
                                        Button(
                                            onClick = { viewModel.requestEnableBluetooth() },
                                            modifier = Modifier.fillMaxWidth(),
                                            colors = ButtonDefaults.buttonColors(containerColor = primary)
                                        ) {
                                            Text("Turn On Bluetooth", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                        }
                                    }

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Button(
                                            onClick = { viewModel.makePhoneDiscoverable() },
                                            modifier = Modifier.weight(1f),
                                            colors = ButtonDefaults.buttonColors(containerColor = primary)
                                        ) {
                                            Text("Make Discoverable", fontSize = 11.sp)
                                        }
                                        Button(
                                            onClick = { viewModel.openBluetoothSettings() },
                                            modifier = Modifier.weight(1f),
                                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1E293B))
                                        ) {
                                            Text("Bluetooth Settings", fontSize = 11.sp)
                                        }
                                    }

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = "PAIRED DEVICES (${bondedDevices.size})",
                                            color = Color.Gray,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = "Refresh",
                                            color = accent,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            modifier = Modifier.clickable { viewModel.refreshBluetoothDevices() }
                                        )
                                    }

                                    if (bondedDevices.isEmpty()) {
                                        Text(
                                            text = "No paired devices yet. Tap 'Make Discoverable' above, then pair from your laptop or target device's Bluetooth settings.",
                                            color = Color.White.copy(alpha = 0.55f),
                                            fontSize = 11.sp
                                        )
                                    }

                                    bondedDevices.forEach { device ->
                                        val isThisConnected = (connectedDevice?.address == device.address && isConnected)
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(
                                                    if (isThisConnected) Color(0xFF0F3D23) else Color.White.copy(alpha = 0.05f)
                                                )
                                                .padding(horizontal = 10.dp, vertical = 7.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                @SuppressLint("MissingPermission")
                                                Text(
                                                    text = device.name ?: "Unknown Host",
                                                    color = Color.White,
                                                    fontSize = 12.sp,
                                                    fontWeight = FontWeight.SemiBold
                                                )
                                                Text(device.address, color = Color.Gray, fontSize = 10.sp)
                                            }
                                            Button(
                                                onClick = {
                                                    if (isThisConnected) viewModel.disconnectBluetoothDevice()
                                                    else viewModel.connectBluetoothDevice(device)
                                                },
                                                colors = ButtonDefaults.buttonColors(
                                                    containerColor = if (isThisConnected) Color(0xFF16A34A) else primary
                                                ),
                                                shape = RoundedCornerShape(6.dp),
                                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                                            ) {
                                                Text(if (isThisConnected) "Disconnect" else "Connect", fontSize = 11.sp)
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(Color.Black.copy(alpha = 0.35f))
                                .padding(9.dp)
                        ) {
                            Text(
                                text = "Status: $statusMessage",
                                color = if (isConnected) Color(0xFF00E676) else Color(0xFFFFB74D),
                                fontSize = 11.sp
                            )
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Button(
                                onClick = { viewModel.connect() },
                                enabled = !isConnected,
                                modifier = Modifier.weight(1f),
                                colors = ButtonDefaults.buttonColors(containerColor = primary)
                            ) {
                                Text("Connect", fontWeight = FontWeight.Bold)
                            }
                            Button(
                                onClick = { viewModel.disconnect() },
                                enabled = isConnected,
                                modifier = Modifier.weight(1f),
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFB91C1C))
                            ) {
                                Text("Disconnect", fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    SettingsTab.TUNING -> {
                        Text(
                            text = "POLLING RATE: ${pollingRateHz}Hz (${1000 / pollingRateHz}ms)",
                            color = Color.White.copy(alpha = 0.6f),
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            listOf(60, 125, 250, 500).forEach { rate ->
                                val isSelected = (pollingRateHz == rate)
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(if (isSelected) primary else Color.White.copy(alpha = 0.06f))
                                        .border(1.dp, if (isSelected) accent else Color.Transparent, RoundedCornerShape(8.dp))
                                        .clickable { viewModel.setPollingRate(rate) }
                                        .padding(vertical = 8.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "${rate}Hz",
                                        color = Color.White,
                                        fontSize = 11.sp,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        ToggleSettingRow(
                            label = "Haptic Click & Force-Feedback Rumble",
                            checked = hapticsEnabled,
                            accent = accent,
                            onCheckedChange = { viewModel.setHapticsEnabled(it) }
                        )
                        ToggleSettingRow(
                            label = "6-Axis Gyroscope Motion Aiming",
                            checked = isGyroEnabled,
                            accent = accent,
                            onCheckedChange = { viewModel.toggleGyro() }
                        )
                        ToggleSettingRow(
                            label = "Center Touchpad / Trackpad",
                            checked = showTouchpad,
                            accent = accent,
                            onCheckedChange = { viewModel.toggleTouchpad() }
                        )

                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = "Gyro Sensitivity: ${String.format(java.util.Locale.US, "%.1f", gyroSensitivity)}x",
                            color = Color.White,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium
                        )
                        Slider(
                            value = gyroSensitivity,
                            onValueChange = {
                                gyroSensitivity = it
                                viewModel.motionSensor.sensitivity = it
                            },
                            valueRange = 0.5f..3.0f,
                            colors = SliderDefaults.colors(thumbColor = accent, activeTrackColor = primary)
                        )

                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Stick Deadzone: ${(tuning.stickDeadzone * 100).toInt()}%",
                            color = Color.White,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium
                        )
                        Slider(
                            value = tuning.stickDeadzone,
                            onValueChange = { viewModel.updateTuning(tuning.copy(stickDeadzone = it)) },
                            valueRange = 0.02f..0.25f,
                            colors = SliderDefaults.colors(thumbColor = accent, activeTrackColor = primary)
                        )

                        Text(
                            text = "Stick Response Curve",
                            color = Color.White.copy(alpha = 0.65f),
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            StickCurve.entries.forEach { curve ->
                                val sel = tuning.stickCurve == curve
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(if (sel) primary else Color.White.copy(alpha = 0.06f))
                                        .border(1.dp, if (sel) accent else Color.Transparent, RoundedCornerShape(8.dp))
                                        .clickable { viewModel.updateTuning(tuning.copy(stickCurve = curve)) }
                                        .padding(vertical = 7.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(curve.label, color = Color.White, fontSize = 11.sp, fontWeight = if (sel) FontWeight.Bold else FontWeight.Normal)
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "Control Scale: ${(tuning.controlScale * 100).toInt()}%",
                            color = Color.White,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium
                        )
                        Slider(
                            value = tuning.controlScale,
                            onValueChange = { viewModel.updateTuning(tuning.copy(controlScale = it)) },
                            valueRange = 0.80f..1.20f,
                            colors = SliderDefaults.colors(thumbColor = accent, activeTrackColor = primary)
                        )

                        Button(
                            onClick = { viewModel.resetTuning() },
                            modifier = Modifier.fillMaxWidth(),
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1E293B))
                        ) {
                            Text("Reset Stick & Layout Tuning", fontSize = 11.sp)
                        }
                    }

                    SettingsTab.UPDATES -> {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            GuideInfoBlock(
                                title = "PlayDeck v${BuildConfig.VERSION_NAME}",
                                body = "Source: github.com/DaKaufeeBoii/PlayDeck · Checks GitHub Releases for new APKs and installs directly inside the app."
                            )

                            Button(
                                onClick = { viewModel.checkForUpdates(force = true) },
                                enabled = !isCheckingUpdate && updateDownloadProgress == null,
                                modifier = Modifier.fillMaxWidth(),
                                colors = ButtonDefaults.buttonColors(containerColor = primary)
                            ) {
                                Text(
                                    text = if (isCheckingUpdate) "Checking GitHub Releases..." else "Check for Updates",
                                    fontWeight = FontWeight.Bold
                                )
                            }

                            if (!updateStatusMessage.isNullOrBlank()) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(Color.Black.copy(alpha = 0.35f))
                                        .padding(10.dp)
                                ) {
                                    Text(
                                        text = updateStatusMessage!!,
                                        color = if (availableUpdate != null) Color(0xFF00E676) else Color.White.copy(alpha = 0.85f),
                                        fontSize = 11.sp
                                    )
                                }
                            }

                            availableUpdate?.let { info ->
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(Color.White.copy(alpha = 0.05f))
                                        .border(1.dp, accent.copy(alpha = 0.4f), RoundedCornerShape(12.dp))
                                        .padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = "NEW VERSION · ${info.versionTag.uppercase()}",
                                        color = accent,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        letterSpacing = 1.sp
                                    )
                                    Text(
                                        text = info.title,
                                        color = Color.White,
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    if (info.sizeBytes > 0L) {
                                        val sizeMb = String.format(java.util.Locale.US, "%.1f MB", info.sizeBytes / (1024f * 1024f))
                                        Text(
                                            text = "APK Size: $sizeMb",
                                            color = Color.White.copy(alpha = 0.6f),
                                            fontSize = 11.sp
                                        )
                                    }
                                    if (info.releaseNotes.isNotBlank()) {
                                        Text(
                                            text = info.releaseNotes,
                                            color = Color.White.copy(alpha = 0.78f),
                                            fontSize = 11.sp,
                                            lineHeight = 16.sp
                                        )
                                    }
                                    if (updateDownloadProgress != null) {
                                        LinearProgressIndicator(
                                            progress = { updateDownloadProgress ?: 0f },
                                            modifier = Modifier.fillMaxWidth(),
                                            color = accent
                                        )
                                        Text(
                                            text = "Downloading APK (${((updateDownloadProgress ?: 0f) * 100).toInt()}%)...",
                                            color = Color.White.copy(alpha = 0.75f),
                                            fontSize = 11.sp
                                        )
                                    } else {
                                        Button(
                                            onClick = { viewModel.downloadAndInstallUpdate() },
                                            modifier = Modifier.fillMaxWidth(),
                                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF16A34A))
                                        ) {
                                            Text("Download & Install Update", fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ToggleSettingRow(
    label: String,
    checked: Boolean,
    accent: Color,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(text = label, color = Color.White, fontSize = 13.sp)
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = accent
            )
        )
    }
}

@Composable
private fun GuideInfoBlock(title: String, body: String) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(Color.White.copy(alpha = 0.05f))
            .border(1.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(10.dp))
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(text = title, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
        Text(text = body, color = Color.White.copy(alpha = 0.72f), fontSize = 11.sp, lineHeight = 16.sp)
    }
}
