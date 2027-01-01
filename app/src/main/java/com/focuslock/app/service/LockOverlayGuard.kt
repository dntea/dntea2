package com.focuslock.app.service

import android.content.Context
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import com.focuslock.app.core.LockRepository
import com.focuslock.app.core.LockSessionCalculator
import com.focuslock.app.ui.LockScreenActivity

object LockOverlayGuard {

    private const val COLOR_BG = 0xFF0E1014.toInt()
    private const val COLOR_CARD = 0xFF1A1D24.toInt()
    private const val COLOR_CORAL = 0xFFF07167.toInt()
    private const val COLOR_TEXT_PRIMARY = 0xFFF5F3EF.toInt()
    private const val COLOR_TEXT_SECONDARY = 0xFF9EA3AE.toInt()
    private const val TICK_INTERVAL_MS = 500L

    private val mainHandler = Handler(Looper.getMainLooper())
    private var overlayView: View? = null
    private var titleTextView: TextView? = null
    private var countdownTextView: TextView? = null
    private var windowManager: WindowManager? = null
    private var appContext: Context? = null

    private val tickerRunnable = object : Runnable {
        override fun run() {
            val ctx = appContext ?: return
            if (overlayView == null) return

            val repository = LockRepository.getInstance(ctx)
            val state = repository.state.value
            if (!state.isLocked || repository.checkAndClearIfExpired()) {
                hideInternal()
                return
            }

            val snapshot = LockSessionCalculator.computeSnapshot(
                isLocked = state.isLocked,
                endTimestampMs = state.lockEndTimeMs,
                totalDurationMs = state.lockTotalDurationMs,
                nowMs = System.currentTimeMillis()
            )
            countdownTextView?.text = "剩余 ${snapshot.formattedTime}"
            mainHandler.postDelayed(this, TICK_INTERVAL_MS)
        }
    }

    fun show(context: Context, reason: String = "已阻止小窗 / 非白名单访问") {
        val safeCtx = context.applicationContext
        mainHandler.post {
            showInternal(safeCtx, reason)
        }
    }

    fun hide(context: Context? = null) {
        if (context != null) {
            appContext = context.applicationContext
        }
        mainHandler.post {
            hideInternal()
        }
    }

    private fun showInternal(ctx: Context, reason: String) {
        appContext = ctx
        if (!Settings.canDrawOverlays(ctx)) return

        val repository = LockRepository.getInstance(ctx)
        val state = repository.state.value
        if (!state.isLocked || repository.checkAndClearIfExpired()) {
            hideInternal()
            return
        }

        if (overlayView != null) {
            titleTextView?.text = reason
            mainHandler.removeCallbacks(tickerRunnable)
            mainHandler.post(tickerRunnable)
            return
        }

        val wm = ctx.getSystemService(Context.WINDOW_SERVICE) as? WindowManager ?: return
        val view = buildShieldView(ctx, reason)

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            PixelFormat.OPAQUE
        ).apply {
            gravity = Gravity.CENTER
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                layoutInDisplayCutoutMode =
                    WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            }
        }

        try {
            wm.addView(view, params)
            windowManager = wm
            overlayView = view
            mainHandler.removeCallbacks(tickerRunnable)
            mainHandler.post(tickerRunnable)
        } catch (_: Exception) {
            overlayView = null
            titleTextView = null
            countdownTextView = null
        }
    }

    private fun hideInternal() {
        mainHandler.removeCallbacks(tickerRunnable)
        val view = overlayView ?: return
        val wm = windowManager
        overlayView = null
        titleTextView = null
        countdownTextView = null
        try {
            wm?.removeViewImmediate(view)
        } catch (_: Exception) {
            try {
                wm?.removeView(view)
            } catch (_: Exception) {
                // Ignore if already detached
            }
        }
    }

    private fun buildShieldView(ctx: Context, reason: String): View {
        fun dp(value: Int): Int = TypedValue.applyDimension(
            TypedValue.COMPLEX_UNIT_DIP,
            value.toFloat(),
            ctx.resources.displayMetrics
        ).toInt()

        val root = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setBackgroundColor(COLOR_BG)
            setPadding(dp(28), dp(48), dp(28), dp(48))
            isClickable = true
            isFocusable = true
            isFocusableInTouchMode = true
        }

        val badge = TextView(ctx).apply {
            text = "专注锁屏保护"
            setTextColor(COLOR_CORAL)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
            typeface = Typeface.DEFAULT_BOLD
            setPadding(dp(16), dp(7), dp(16), dp(7))
            background = GradientDrawable().apply {
                setColor(COLOR_CARD)
                cornerRadius = dp(999).toFloat()
            }
        }

        val title = TextView(ctx).apply {
            text = reason
            setTextColor(COLOR_TEXT_PRIMARY)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 20f)
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
        }
        titleTextView = title

        val subtitle = TextView(ctx).apply {
            text = "锁屏专注期间不可通过小窗或分屏绕过限制"
            setTextColor(COLOR_TEXT_SECONDARY)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
            gravity = Gravity.CENTER
        }

        val countdown = TextView(ctx).apply {
            text = ""
            setTextColor(COLOR_TEXT_PRIMARY)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 38f)
            typeface = Typeface.DEFAULT_BOLD
            fontFeatureSettings = "tnum"
            gravity = Gravity.CENTER
        }
        countdownTextView = countdown

        val restoreButton = Button(ctx).apply {
            text = "恢复全屏锁屏"
            isAllCaps = false
            setTextColor(COLOR_BG)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 16f)
            typeface = Typeface.DEFAULT_BOLD
            setPadding(dp(32), dp(14), dp(32), dp(14))
            background = GradientDrawable().apply {
                setColor(COLOR_CORAL)
                cornerRadius = dp(18).toFloat()
            }
            setOnClickListener {
                hideInternal()
                LockScreenActivity.finishSmallWindowAndRelaunchFullscreen(ctx)
            }
        }

        val lpBadge = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.WRAP_CONTENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        ).apply { bottomMargin = dp(24) }

        val lpTitle = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        ).apply { bottomMargin = dp(10) }

        val lpSubtitle = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        ).apply { bottomMargin = dp(28) }

        val lpCountdown = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        ).apply { bottomMargin = dp(36) }

        val lpButton = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.WRAP_CONTENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        )

        root.addView(badge, lpBadge)
        root.addView(title, lpTitle)
        root.addView(subtitle, lpSubtitle)
        root.addView(countdown, lpCountdown)
        root.addView(restoreButton, lpButton)
        return root
    }
}
