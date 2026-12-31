package com.focuslock.app.ui

import android.Manifest
import android.content.Intent
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.focuslock.app.FocusLockApp
import com.focuslock.app.core.PermissionHelper
import com.focuslock.app.core.PermissionStatus
import com.focuslock.app.service.FocusLockService
import com.focuslock.app.ui.screens.HomeScreen
import com.focuslock.app.ui.screens.SettingsScreen
import com.focuslock.app.ui.screens.WhitelistScreen
import com.focuslock.app.ui.theme.FocusLockTheme

class MainActivity : ComponentActivity() {

    private var permissionStatus by mutableStateOf(PermissionStatus())

    private val notificationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) {
        permissionStatus = PermissionHelper.getStatus(this)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val repository = (application as FocusLockApp).repository
        permissionStatus = PermissionHelper.getStatus(this)

        setContent {
            FocusLockTheme {
                val navController = rememberNavController()
                val uiState by repository.state.collectAsState()

                NavHost(
                    navController = navController,
                    startDestination = ROUTE_HOME
                ) {
                    composable(ROUTE_HOME) {
                        HomeScreen(
                            state = uiState,
                            permissionStatus = permissionStatus,
                            onDurationChange = { repository.setSelectedDurationMinutes(it) },
                            onFocusNoteChange = { repository.setFocusNote(it) },
                            onOpenWhitelist = { navController.navigate(ROUTE_WHITELIST) },
                            onOpenSettings = { navController.navigate(ROUTE_SETTINGS) },
                            onRequestAccessibility = { PermissionHelper.openAccessibilitySettings(this@MainActivity) },
                            onRequestOverlay = { PermissionHelper.openOverlaySettings(this@MainActivity) },
                            onRequestNotification = { requestNotificationPermission() },
                            onStartLock = {
                                repository.startLockSession(
                                    durationMinutes = uiState.selectedDurationMinutes,
                                    note = uiState.focusNote
                                )
                                FocusLockService.start(this@MainActivity)
                                openLockScreen()
                            }
                        )
                    }

                    composable(ROUTE_WHITELIST) {
                        WhitelistScreen(
                            selectedPackages = uiState.whitelistedPackages,
                            onTogglePackage = { repository.toggleWhitelistPackage(it) },
                            onBack = { navController.popBackStack() }
                        )
                    }

                    composable(ROUTE_SETTINGS) {
                        SettingsScreen(
                            state = uiState,
                            permissionStatus = permissionStatus,
                            onExitModeChange = { repository.setEmergencyExitMode(it) },
                            onEmergencyPhraseChange = { repository.setEmergencyPhrase(it) },
                            onLongPressSecondsChange = { repository.setLongPressSeconds(it) },
                            onResumeOnBootChange = { repository.setResumeOnBoot(it) },
                            onKeepScreenOnChange = { repository.setKeepScreenOn(it) },
                            onRequestAccessibility = { PermissionHelper.openAccessibilitySettings(this@MainActivity) },
                            onRequestOverlay = { PermissionHelper.openOverlaySettings(this@MainActivity) },
                            onRequestNotification = { requestNotificationPermission() },
                            onRequestBatteryOptimization = {
                                PermissionHelper.requestIgnoreBatteryOptimizations(this@MainActivity)
                            },
                            onOpenAppDetails = { PermissionHelper.openAppDetailsSettings(this@MainActivity) },
                            onBack = { navController.popBackStack() }
                        )
                    }
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        permissionStatus = PermissionHelper.getStatus(this)

        val repository = (application as FocusLockApp).repository
        if (repository.state.value.isLocked && !repository.checkAndClearIfExpired()) {
            FocusLockService.start(this)
            openLockScreen()
        }
    }

    private fun requestNotificationPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            !PermissionHelper.hasNotificationPermission(this)
        ) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            PermissionHelper.openNotificationSettings(this)
        }
    }

    private fun openLockScreen() {
        val intent = Intent(this, LockScreenActivity::class.java).apply {
            addFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_REORDER_TO_FRONT or
                    Intent.FLAG_ACTIVITY_SINGLE_TOP
            )
        }
        startActivity(intent)
    }

    companion object {
        private const val ROUTE_HOME = "home"
        private const val ROUTE_WHITELIST = "whitelist"
        private const val ROUTE_SETTINGS = "settings"
    }
}
