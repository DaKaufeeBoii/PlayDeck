package com.example.universalcontroller

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.universalcontroller.ui.screens.ConsoleBootScreen
import com.example.universalcontroller.ui.screens.ConsoleHubScreen
import com.example.universalcontroller.ui.screens.ControllerSurfaceScreen
import com.example.universalcontroller.ui.screens.HelpCenterDialog
import com.example.universalcontroller.ui.screens.SettingsDialog
import com.example.universalcontroller.ui.screens.ThemeStudioDialog
import com.example.universalcontroller.ui.theme.UniversalControllerTheme
import com.example.universalcontroller.viewmodel.AppDestination
import com.example.universalcontroller.viewmodel.ControllerViewModel

class MainActivity : ComponentActivity() {

    private val controllerViewModel: ControllerViewModel by viewModels()

    private val requestPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { _ ->
        controllerViewModel.onBluetoothPermissionsGranted()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Keep screen awake for uninterrupted gaming session
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)

        // Enable immersive fullscreen
        hideSystemUI()

        // Check and request runtime permissions for Bluetooth
        checkPermissions()

        setContent {
            UniversalControllerTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = Color.Black
                ) {
                    val viewModel = controllerViewModel
                    val destination by viewModel.destination.collectAsState()
                    val activeProfile by viewModel.activeProfile.collectAsState()

                    var showSettingsDialog by remember { mutableStateOf(false) }
                    var showThemeDialog by remember { mutableStateOf(false) }
                    var showHelpDialog by remember { mutableStateOf(false) }

                    BackHandler(enabled = destination != AppDestination.ConsoleHub) {
                        viewModel.returnToConsoleHub()
                    }

                    AnimatedContent(
                        targetState = destination,
                        transitionSpec = {
                            fadeIn(tween(260)).togetherWith(fadeOut(tween(220)))
                        },
                        label = "rootDestination"
                    ) { target ->
                        when (target) {
                            AppDestination.ConsoleHub -> {
                                ConsoleHubScreen(
                                    viewModel = viewModel,
                                    onOpenSettings = { showSettingsDialog = true },
                                    onOpenThemes = { showThemeDialog = true },
                                    onOpenHelp = { showHelpDialog = true }
                                )
                            }
                            is AppDestination.Launching -> {
                                ConsoleBootScreen(
                                    profile = target.profile,
                                    onSkip = { viewModel.skipBootTransition() }
                                )
                            }
                            AppDestination.ControllerSurface -> {
                                ControllerSurfaceScreen(
                                    viewModel = viewModel,
                                    onOpenSettings = { showSettingsDialog = true },
                                    onOpenThemes = { showThemeDialog = true },
                                    onOpenHelp = { showHelpDialog = true }
                                )
                            }
                        }
                    }

                    if (showSettingsDialog) {
                        SettingsDialog(
                            viewModel = viewModel,
                            onRequestBluetoothPermission = { checkPermissions() },
                            onDismiss = { showSettingsDialog = false }
                        )
                    }

                    if (showThemeDialog) {
                        ThemeStudioDialog(
                            viewModel = viewModel,
                            onDismiss = { showThemeDialog = false }
                        )
                    }

                    if (showHelpDialog) {
                        HelpCenterDialog(
                            accentColor = activeProfile.accentColor,
                            onDismiss = { showHelpDialog = false }
                        )
                    }
                }
            }
        }
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) {
            hideSystemUI()
        }
    }

    private fun hideSystemUI() {
        WindowCompat.setDecorFitsSystemWindows(window, false)
        val controller = WindowInsetsControllerCompat(window, window.decorView)
        controller.hide(WindowInsetsCompat.Type.systemBars())
        controller.systemBarsBehavior =
            WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
    }

    private fun checkPermissions() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val permissionsNeeded = mutableListOf<String>()
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.BLUETOOTH_CONNECT) != PackageManager.PERMISSION_GRANTED) {
                permissionsNeeded.add(Manifest.permission.BLUETOOTH_CONNECT)
            }
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.BLUETOOTH_ADVERTISE) != PackageManager.PERMISSION_GRANTED) {
                permissionsNeeded.add(Manifest.permission.BLUETOOTH_ADVERTISE)
            }
            if (permissionsNeeded.isNotEmpty()) {
                requestPermissionLauncher.launch(permissionsNeeded.toTypedArray())
            }
        }
    }
}
