package com.focuslock.app.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import com.focuslock.app.R
import com.focuslock.app.core.LockRepository
import com.focuslock.app.core.LockSessionCalculator
import com.focuslock.app.ui.LockScreenActivity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class FocusLockService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var tickerJob: Job? = null
    private lateinit var repository: LockRepository
    private lateinit var notificationManager: NotificationManager

    override fun onCreate() {
        super.onCreate()
        repository = LockRepository.getInstance(this)
        notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        ensureNotificationChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            stopTickerAndSelf()
            return START_NOT_STICKY
        }

        val state = repository.state.value
        if (!state.isLocked || repository.checkAndClearIfExpired()) {
            stopTickerAndSelf()
            return START_NOT_STICKY
        }

        val initialSnapshot = LockSessionCalculator.computeSnapshot(
            isLocked = state.isLocked,
            endTimestampMs = state.lockEndTimeMs,
            totalDurationMs = state.lockTotalDurationMs,
            nowMs = System.currentTimeMillis()
        )
        val notification = buildNotification(initialSnapshot.formattedTime, state.focusNote)

        val fgsType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
        } else {
            0
        }
        ServiceCompat.startForeground(this, NOTIFICATION_ID, notification, fgsType)

        startTicker()
        return START_STICKY
    }

    private fun startTicker() {
        if (tickerJob?.isActive == true) return
        tickerJob = serviceScope.launch {
            while (isActive) {
                val now = System.currentTimeMillis()
                if (repository.checkAndClearIfExpired(now)) {
                    stopTickerAndSelf()
                    break
                }

                val state = repository.state.value
                if (!state.isLocked) {
                    stopTickerAndSelf()
                    break
                }

                val snapshot = LockSessionCalculator.computeSnapshot(
                    isLocked = state.isLocked,
                    endTimestampMs = state.lockEndTimeMs,
                    totalDurationMs = state.lockTotalDurationMs,
                    nowMs = now
                )
                try {
                    notificationManager.notify(
                        NOTIFICATION_ID,
                        buildNotification(snapshot.formattedTime, state.focusNote)
                    )
                } catch (_: Exception) {
                    // Ignore transient notification failures on restricted ROMs
                }

                delay(1000L)
            }
        }
    }

    private fun stopTickerAndSelf() {
        tickerJob?.cancel()
        tickerJob = null
        LockOverlayGuard.hide(applicationContext)
        ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun ensureNotificationChannel() {
        val channel = NotificationChannel(
            CHANNEL_ID,
            getString(R.string.notification_channel_name),
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = getString(R.string.notification_channel_description)
            setShowBadge(false)
            enableLights(false)
            enableVibration(false)
        }
        notificationManager.createNotificationChannel(channel)
    }

    private fun buildNotification(formattedRemaining: String, focusNote: String): Notification {
        val contentIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, LockScreenActivity::class.java).apply {
                addFlags(
                    Intent.FLAG_ACTIVITY_NEW_TASK or
                        Intent.FLAG_ACTIVITY_REORDER_TO_FRONT or
                        Intent.FLAG_ACTIVITY_SINGLE_TOP
                )
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val contentText = if (focusNote.isNotBlank()) {
            "$focusNote · 点击返回锁屏界面"
        } else {
            "仅允许使用白名单应用 · 点击返回锁屏界面"
        }

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification_lock)
            .setContentTitle("专注锁屏中 · 剩余 $formattedRemaining")
            .setContentText(contentText)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setContentIntent(contentIntent)
            .build()
    }

    override fun onDestroy() {
        tickerJob?.cancel()
        serviceScope.cancel()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        const val CHANNEL_ID = "focus_lock_channel"
        const val NOTIFICATION_ID = 1001
        private const val ACTION_STOP = "com.focuslock.app.action.STOP_FOCUS_SERVICE"

        fun start(context: Context) {
            val intent = Intent(context, FocusLockService::class.java)
            try {
                ContextCompat.startForegroundService(context, intent)
            } catch (_: Exception) {
                try {
                    context.startService(intent)
                } catch (_: Exception) {
                    // Ignored when background start is blocked by OEM policy
                }
            }
        }

        fun stop(context: Context) {
            val intent = Intent(context, FocusLockService::class.java).apply {
                action = ACTION_STOP
            }
            try {
                context.stopService(intent)
            } catch (_: Exception) {
                // Ignored
            }
        }
    }
}
