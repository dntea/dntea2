package com.focuslock.app.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.focuslock.app.core.LockRepository
import com.focuslock.app.ui.LockScreenActivity

class BootReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action ?: return
        if (action != Intent.ACTION_BOOT_COMPLETED &&
            action != Intent.ACTION_LOCKED_BOOT_COMPLETED
        ) {
            return
        }

        val repository = LockRepository.getInstance(context)
        val state = repository.state.value
        if (!state.isLocked || !state.resumeOnBoot) {
            return
        }
        if (repository.checkAndClearIfExpired()) {
            return
        }

        FocusLockService.start(context)
        val lockIntent = Intent(context, LockScreenActivity::class.java).apply {
            addFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_REORDER_TO_FRONT or
                    Intent.FLAG_ACTIVITY_SINGLE_TOP
            )
        }
        try {
            context.startActivity(lockIntent)
        } catch (_: Exception) {
            // Foreground service notification remains as fallback
        }
    }
}
