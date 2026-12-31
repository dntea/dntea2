package com.focuslock.app.ui

import android.content.Intent
import android.os.Bundle
import android.view.WindowManager
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.focuslock.app.FocusLockApp
import com.focuslock.app.core.InstalledAppsProvider
import com.focuslock.app.service.FocusLockService
import com.focuslock.app.ui.screens.LockScreen
import com.focuslock.app.ui.theme.FocusLockDarkTheme

class LockScreenActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        configureImmersiveMode()

        val repository = (application as FocusLockApp).repository
        if (!repository.state.value.isLocked && !repository.state.value.lastSessionCompleted) {
            finish()
            return
        }

        setContent {
            FocusLockDarkTheme {
                val uiState by repository.state.collectAsState()

                LaunchedEffect(uiState.keepScreenOn, uiState.isLocked) {
                    if (uiState.keepScreenOn && uiState.isLocked) {
                        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                    } else {
                        window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                    }
                }

                LockScreen(
                    state = uiState,
                    onSessionExpired = {
                        repository.checkAndClearIfExpired()
                        FocusLockService.stop(this@LockScreenActivity)
                    },
                    onLaunchWhitelistApp = { pkg ->
                        repository.markWhitelistedAppLaunch()
                        val launched = InstalledAppsProvider.launchApp(this@LockScreenActivity, pkg)
                        if (!launched) {
                            Toast.makeText(
                                this@LockScreenActivity,
                                "无法打开该应用，请在应用信息中允许「关联启动」",
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                    },
                    onEmergencyUnlock = {
                        repository.stopLockSession(completed = false)
                        FocusLockService.stop(this@LockScreenActivity)
                        returnToHome()
                    },
                    onFinishCompleted = {
                        repository.clearLastSessionCompletedFlag()
                        FocusLockService.stop(this@LockScreenActivity)
                        returnToHome()
                    }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        configureImmersiveMode()
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) {
            configureImmersiveMode()
        }
    }

    private fun configureImmersiveMode() {
        WindowCompat.setDecorFitsSystemWindows(window, false)
        val controller = WindowCompat.getInsetsController(window, window.decorView)
        controller.systemBarsBehavior =
            WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        controller.hide(WindowInsetsCompat.Type.systemBars())
    }

    private fun returnToHome() {
        val homeIntent = Intent(this, MainActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        }
        startActivity(homeIntent)
        finish()
    }
}
