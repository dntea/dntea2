package com.focuslock.app.ui

import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.WindowManager
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.Lifecycle
import com.focuslock.app.FocusLockApp
import com.focuslock.app.core.InstalledAppsProvider
import com.focuslock.app.core.LockRepository
import com.focuslock.app.core.WindowGuardPolicy
import com.focuslock.app.service.FocusLockService
import com.focuslock.app.service.LockOverlayGuard
import com.focuslock.app.ui.screens.LockScreen
import com.focuslock.app.ui.theme.FocusLockDarkTheme
import java.lang.ref.WeakReference

class LockScreenActivity : ComponentActivity() {

    private lateinit var repository: LockRepository
    private val mainHandler = Handler(Looper.getMainLooper())

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        activeActivityRef = WeakReference(this)
        configureImmersiveMode()

        repository = (application as FocusLockApp).repository
        if (!repository.state.value.isLocked && !repository.state.value.lastSessionCompleted) {
            LockOverlayGuard.hide(applicationContext)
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
                        LockOverlayGuard.hide(applicationContext)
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
                        LockOverlayGuard.hide(applicationContext)
                        FocusLockService.stop(this@LockScreenActivity)
                        returnToHome()
                    },
                    onFinishCompleted = {
                        repository.clearLastSessionCompletedFlag()
                        LockOverlayGuard.hide(applicationContext)
                        FocusLockService.stop(this@LockScreenActivity)
                        returnToHome()
                    }
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        activeActivityRef = WeakReference(this)
        configureImmersiveMode()
        window.decorView.post {
            if (!isFinishing && !isDestroyed) {
                checkWindowModeAndEnforceFullscreen()
            }
        }
    }

    override fun onDestroy() {
        if (activeActivityRef?.get() === this) {
            activeActivityRef = null
        }
        super.onDestroy()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        configureImmersiveMode()
        window.decorView.post {
            if (!isFinishing && !isDestroyed) {
                checkWindowModeAndEnforceFullscreen()
            }
        }
    }

    override fun onMultiWindowModeChanged(isInMultiWindowMode: Boolean, newConfig: Configuration) {
        super.onMultiWindowModeChanged(isInMultiWindowMode, newConfig)
        window.decorView.post {
            if (!isFinishing && !isDestroyed) {
                checkWindowModeAndEnforceFullscreen()
            }
        }
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        window.decorView.post {
            if (!isFinishing && !isDestroyed) {
                checkWindowModeAndEnforceFullscreen()
            }
        }
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) {
            configureImmersiveMode()
        }
        window.decorView.post {
            if (!isFinishing && !isDestroyed) {
                checkWindowModeAndEnforceFullscreen()
            }
        }
    }

    private fun checkWindowModeAndEnforceFullscreen() {
        if (!::repository.isInitialized) return
        if (!repository.state.value.isLocked || repository.checkAndClearIfExpired()) {
            repository.isLockScreenInMultiWindow = false
            LockOverlayGuard.hide(applicationContext)
            return
        }

        val (windowWidthPx, windowHeightPx, screenWidthPx, screenHeightPx) = measureWindowAndScreenBounds()
        val isImeVisible = ViewCompat.getRootWindowInsets(window.decorView)
            ?.isVisible(WindowInsetsCompat.Type.ime()) == true

        val isSmallOrSplit = WindowGuardPolicy.isSmallWindowOrSplitScreen(
            isInMultiWindowMode = isInMultiWindowMode,
            windowWidthPx = windowWidthPx,
            windowHeightPx = windowHeightPx,
            screenWidthPx = screenWidthPx,
            screenHeightPx = screenHeightPx,
            isImeVisible = isImeVisible
        )

        if (isSmallOrSplit) {
            repository.isLockScreenInMultiWindow = true
            LockOverlayGuard.show(applicationContext, "锁屏期间不支持小窗或分屏模式")

            if (repository.canAutoRelaunchFullscreen()) {
                val appCtx = applicationContext
                mainHandler.postDelayed({
                    if (repository.state.value.isLocked && !repository.checkAndClearIfExpired()) {
                        relaunchFullscreen(appCtx)
                    }
                }, RELAUNCH_DELAY_MS)
                finishAndRemoveTask()
            }
        } else {
            repository.isLockScreenInMultiWindow = false
            if (lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) {
                LockOverlayGuard.hide(applicationContext)
            }
        }
    }

    private fun measureWindowAndScreenBounds(): IntArray {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val currentBounds = windowManager.currentWindowMetrics.bounds
            val maxBounds = windowManager.maximumWindowMetrics.bounds
            intArrayOf(
                currentBounds.width(),
                currentBounds.height(),
                maxBounds.width(),
                maxBounds.height()
            )
        } else {
            val dm = resources.displayMetrics
            intArrayOf(
                window.decorView.width,
                window.decorView.height,
                dm.widthPixels,
                dm.heightPixels
            )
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

    companion object {
        private const val RELAUNCH_DELAY_MS = 280L
        private const val MANUAL_RESTORE_DELAY_MS = 180L

        @Volatile
        private var activeActivityRef: WeakReference<LockScreenActivity>? = null

        fun finishSmallWindowAndRelaunchFullscreen(context: Context) {
            val appCtx = context.applicationContext
            Handler(Looper.getMainLooper()).post {
                val active = activeActivityRef?.get()
                if (active != null && !active.isFinishing && !active.isDestroyed) {
                    try {
                        active.finishAndRemoveTask()
                    } catch (_: Exception) {
                        try {
                            active.finish()
                        } catch (_: Exception) {
                            // Ignore
                        }
                    }
                    Handler(Looper.getMainLooper()).postDelayed({
                        relaunchFullscreen(appCtx)
                    }, MANUAL_RESTORE_DELAY_MS)
                } else {
                    relaunchFullscreen(appCtx)
                }
            }
        }

        fun relaunchFullscreen(context: Context) {
            val intent = Intent(context, LockScreenActivity::class.java).apply {
                addFlags(
                    Intent.FLAG_ACTIVITY_NEW_TASK or
                        Intent.FLAG_ACTIVITY_CLEAR_TASK or
                        Intent.FLAG_ACTIVITY_NO_ANIMATION
                )
            }
            try {
                context.startActivity(intent)
            } catch (_: Exception) {
                // Full-screen LockOverlayGuard remains visible as fallback
            }
        }
    }
}
