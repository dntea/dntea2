package com.focuslock.app.service

import android.accessibilityservice.AccessibilityService
import android.content.Context
import android.content.Intent
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.telecom.TelecomManager
import android.view.accessibility.AccessibilityEvent
import android.view.inputmethod.InputMethodManager
import com.focuslock.app.core.AccessDecision
import com.focuslock.app.core.InstalledAppsProvider
import com.focuslock.app.core.LockPolicyEngine
import com.focuslock.app.core.LockRepository
import com.focuslock.app.ui.LockScreenActivity

class LockAccessibilityService : AccessibilityService() {

    private lateinit var repository: LockRepository
    private val mainHandler = Handler(Looper.getMainLooper())
    private var lastBringToFrontElapsedMs: Long = 0L
    private var cachedLaunchableApps: Set<String> = emptySet()
    private var cachedHomeLaunchers: Set<String> = emptySet()
    private var lastCacheRefreshElapsedMs: Long = 0L

    override fun onCreate() {
        super.onCreate()
        repository = LockRepository.getInstance(this)
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event == null || event.eventType != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) {
            return
        }

        val currentState = repository.state.value
        if (!currentState.isLocked) {
            return
        }

        if (repository.checkAndClearIfExpired()) {
            FocusLockService.stop(this)
            return
        }

        val foregroundPkg = event.packageName?.toString()
        val nowElapsed = SystemClock.elapsedRealtime()
        refreshPackageCachesIfNeeded(nowElapsed)

        val dynamicSystemAllowed = buildDynamicSystemAllowed()
        val activeImePackages = getEnabledImePackages()

        val decision = LockPolicyEngine.evaluate(
            packageName = foregroundPkg,
            isLocked = true,
            selfPackage = packageName,
            whitelistedPackages = currentState.whitelistedPackages,
            dynamicSystemAllowed = dynamicSystemAllowed,
            activeImePackages = activeImePackages,
            homeLauncherPackages = cachedHomeLaunchers,
            launchableAppPackages = cachedLaunchableApps.ifEmpty { null },
            withinWhitelistLaunchGrace = repository.isWithinWhitelistLaunchGrace(nowElapsed)
        )

        if (decision == AccessDecision.BLOCK) {
            if (nowElapsed - lastBringToFrontElapsedMs >= DEBOUNCE_MS) {
                lastBringToFrontElapsedMs = nowElapsed
                val isHomeLauncher = foregroundPkg != null && foregroundPkg in cachedHomeLaunchers
                val kickedHome = if (!isHomeLauncher) {
                    performGlobalAction(GLOBAL_ACTION_HOME)
                } else {
                    false
                }

                if (repository.isLockScreenInMultiWindow) {
                    LockOverlayGuard.show(applicationContext, "已拦截非白名单应用")
                    LockScreenActivity.relaunchFullscreen(this)
                } else {
                    bringLockScreenToFront()
                    if (kickedHome) {
                        mainHandler.postDelayed({
                            if (repository.state.value.isLocked && !repository.checkAndClearIfExpired()) {
                                bringLockScreenToFront()
                            }
                        }, HOME_FOLLOW_UP_DELAY_MS)
                    }
                }
            }
        }
    }

    private fun refreshPackageCachesIfNeeded(nowElapsed: Long) {
        if (lastCacheRefreshElapsedMs == 0L || nowElapsed - lastCacheRefreshElapsedMs >= CACHE_TTL_MS) {
            cachedLaunchableApps = InstalledAppsProvider.loadLaunchablePackageNames(this)
            cachedHomeLaunchers = InstalledAppsProvider.loadHomeLauncherPackages(this)
            lastCacheRefreshElapsedMs = nowElapsed
        }
    }

    override fun onInterrupt() {
        // No ongoing feedback to interrupt
    }

    private fun buildDynamicSystemAllowed(): Set<String> {
        val result = HashSet<String>(2)
        try {
            val telecom = getSystemService(Context.TELECOM_SERVICE) as? TelecomManager
            val defaultDialer = telecom?.defaultDialerPackage
            if (!defaultDialer.isNullOrBlank()) {
                result.add(defaultDialer)
            }
        } catch (_: Exception) {
            // Safely ignore on ROMs restricting TelecomManager access
        }
        return result
    }

    private fun getEnabledImePackages(): Set<String> {
        return try {
            val imm = getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
            imm?.enabledInputMethodList
                ?.mapNotNull { it.packageName }
                ?.toSet()
                .orEmpty()
        } catch (_: Exception) {
            emptySet()
        }
    }

    private fun bringLockScreenToFront() {
        val intent = Intent(this, LockScreenActivity::class.java).apply {
            addFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_REORDER_TO_FRONT or
                    Intent.FLAG_ACTIVITY_SINGLE_TOP or
                    Intent.FLAG_ACTIVITY_NO_ANIMATION
            )
        }
        try {
            startActivity(intent)
        } catch (_: Exception) {
            // Ignored if OS temporarily rejects background activity start
        }
    }

    companion object {
        private const val DEBOUNCE_MS = 350L
        private const val CACHE_TTL_MS = 30_000L
        private const val HOME_FOLLOW_UP_DELAY_MS = 250L
    }
}
