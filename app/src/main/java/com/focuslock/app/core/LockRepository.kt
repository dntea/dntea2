package com.focuslock.app.core

import android.content.Context
import android.content.SharedPreferences
import android.os.SystemClock
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class EmergencyExitMode {
    PHRASE,
    LONG_PRESS;

    companion object {
        fun fromName(name: String?): EmergencyExitMode {
            return entries.firstOrNull { it.name == name } ?: PHRASE
        }
    }
}

data class LockConfigAndState(
    val isLocked: Boolean = false,
    val lockEndTimeMs: Long = 0L,
    val lockTotalDurationMs: Long = 0L,
    val focusNote: String = "",
    val selectedDurationMinutes: Int = DEFAULT_DURATION_MINUTES,
    val whitelistedPackages: Set<String> = emptySet(),
    val emergencyExitMode: EmergencyExitMode = EmergencyExitMode.PHRASE,
    val emergencyPhrase: String = DEFAULT_EMERGENCY_PHRASE,
    val longPressSeconds: Int = DEFAULT_LONG_PRESS_SECONDS,
    val resumeOnBoot: Boolean = true,
    val keepScreenOn: Boolean = false,
    val lastSessionCompleted: Boolean = false
) {
    companion object {
        const val DEFAULT_DURATION_MINUTES = 25
        const val DEFAULT_EMERGENCY_PHRASE = "我确定现在必须提前退出"
        const val DEFAULT_LONG_PRESS_SECONDS = 5
    }
}

class LockRepository private constructor(context: Context) {

    private val prefs: SharedPreferences = context.applicationContext.getSharedPreferences(
        PREFS_NAME,
        Context.MODE_PRIVATE
    )

    private val lock = Any()
    private val _state = MutableStateFlow(readStateFromPrefs())
    val state: StateFlow<LockConfigAndState> = _state.asStateFlow()

    @Volatile
    private var lastWhitelistLaunchElapsedMs: Long = 0L

    @Volatile
    var isLockScreenInMultiWindow: Boolean = false

    @Volatile
    private var lastFullscreenRelaunchElapsedMs: Long = 0L

    fun canAutoRelaunchFullscreen(
        nowElapsedMs: Long = SystemClock.elapsedRealtime(),
        cooldownMs: Long = 2_000L
    ): Boolean {
        val last = lastFullscreenRelaunchElapsedMs
        return if (last == 0L || nowElapsedMs - last >= cooldownMs) {
            lastFullscreenRelaunchElapsedMs = nowElapsedMs
            true
        } else {
            false
        }
    }

    fun markWhitelistedAppLaunch(elapsedMs: Long = SystemClock.elapsedRealtime()) {
        lastWhitelistLaunchElapsedMs = elapsedMs
    }

    fun isWithinWhitelistLaunchGrace(
        nowElapsedMs: Long = SystemClock.elapsedRealtime(),
        graceMs: Long = 2_000L
    ): Boolean {
        val last = lastWhitelistLaunchElapsedMs
        return last > 0L && (nowElapsedMs - last) in 0L..graceMs
    }

    private fun readStateFromPrefs(): LockConfigAndState {
        val rawWhitelist = prefs.getStringSet(KEY_WHITELIST, emptySet()).orEmpty()
        return LockConfigAndState(
            isLocked = prefs.getBoolean(KEY_IS_LOCKED, false),
            lockEndTimeMs = prefs.getLong(KEY_END_TIME_MS, 0L),
            lockTotalDurationMs = prefs.getLong(KEY_TOTAL_DURATION_MS, 0L),
            focusNote = prefs.getString(KEY_FOCUS_NOTE, "").orEmpty(),
            selectedDurationMinutes = prefs.getInt(
                KEY_SELECTED_DURATION_MIN,
                LockConfigAndState.DEFAULT_DURATION_MINUTES
            ).coerceIn(1, 240),
            whitelistedPackages = rawWhitelist.toSet(),
            emergencyExitMode = EmergencyExitMode.fromName(prefs.getString(KEY_EXIT_MODE, null)),
            emergencyPhrase = prefs.getString(
                KEY_EMERGENCY_PHRASE,
                LockConfigAndState.DEFAULT_EMERGENCY_PHRASE
            ).orEmpty().ifBlank { LockConfigAndState.DEFAULT_EMERGENCY_PHRASE },
            longPressSeconds = prefs.getInt(
                KEY_LONG_PRESS_SECONDS,
                LockConfigAndState.DEFAULT_LONG_PRESS_SECONDS
            ).let { if (it == 10) 10 else 5 },
            resumeOnBoot = prefs.getBoolean(KEY_RESUME_ON_BOOT, true),
            keepScreenOn = prefs.getBoolean(KEY_KEEP_SCREEN_ON, false),
            lastSessionCompleted = false
        )
    }

    fun startLockSession(durationMinutes: Int, note: String, nowMs: Long = System.currentTimeMillis()) {
        val clampedMinutes = durationMinutes.coerceIn(1, 240)
        val totalMs = clampedMinutes * 60_000L
        val endMs = nowMs + totalMs
        val cleanNote = note.trim().take(60)

        synchronized(lock) {
            prefs.edit()
                .putBoolean(KEY_IS_LOCKED, true)
                .putLong(KEY_END_TIME_MS, endMs)
                .putLong(KEY_TOTAL_DURATION_MS, totalMs)
                .putString(KEY_FOCUS_NOTE, cleanNote)
                .putInt(KEY_SELECTED_DURATION_MIN, clampedMinutes)
                .commit()

            _state.value = _state.value.copy(
                isLocked = true,
                lockEndTimeMs = endMs,
                lockTotalDurationMs = totalMs,
                focusNote = cleanNote,
                selectedDurationMinutes = clampedMinutes,
                lastSessionCompleted = false
            )
        }
    }

    fun stopLockSession(completed: Boolean) {
        isLockScreenInMultiWindow = false
        synchronized(lock) {
            prefs.edit()
                .putBoolean(KEY_IS_LOCKED, false)
                .putLong(KEY_END_TIME_MS, 0L)
                .putLong(KEY_TOTAL_DURATION_MS, 0L)
                .commit()

            _state.value = _state.value.copy(
                isLocked = false,
                lockEndTimeMs = 0L,
                lockTotalDurationMs = 0L,
                lastSessionCompleted = completed
            )
        }
    }

    fun clearLastSessionCompletedFlag() {
        synchronized(lock) {
            if (_state.value.lastSessionCompleted) {
                _state.value = _state.value.copy(lastSessionCompleted = false)
            }
        }
    }

    fun checkAndClearIfExpired(nowMs: Long = System.currentTimeMillis()): Boolean {
        synchronized(lock) {
            val current = _state.value
            if (LockSessionCalculator.isExpired(current.isLocked, current.lockEndTimeMs, nowMs)) {
                stopLockSession(completed = true)
                return true
            }
            return false
        }
    }

    fun setSelectedDurationMinutes(minutes: Int) {
        val clamped = minutes.coerceIn(1, 240)
        synchronized(lock) {
            prefs.edit().putInt(KEY_SELECTED_DURATION_MIN, clamped).apply()
            _state.value = _state.value.copy(selectedDurationMinutes = clamped)
        }
    }

    fun setFocusNote(note: String) {
        val clean = note.take(60)
        synchronized(lock) {
            prefs.edit().putString(KEY_FOCUS_NOTE, clean).apply()
            _state.value = _state.value.copy(focusNote = clean)
        }
    }

    fun toggleWhitelistPackage(packageName: String) {
        synchronized(lock) {
            val updated = _state.value.whitelistedPackages.toMutableSet()
            if (!updated.add(packageName)) {
                updated.remove(packageName)
            }
            val immutable = updated.toSet()
            prefs.edit().putStringSet(KEY_WHITELIST, immutable).commit()
            _state.value = _state.value.copy(whitelistedPackages = immutable)
        }
    }

    fun setEmergencyExitMode(mode: EmergencyExitMode) {
        synchronized(lock) {
            prefs.edit().putString(KEY_EXIT_MODE, mode.name).apply()
            _state.value = _state.value.copy(emergencyExitMode = mode)
        }
    }

    fun setEmergencyPhrase(phrase: String): Boolean {
        val trimmed = phrase.trim()
        if (trimmed.isEmpty()) return false
        synchronized(lock) {
            prefs.edit().putString(KEY_EMERGENCY_PHRASE, trimmed).apply()
            _state.value = _state.value.copy(emergencyPhrase = trimmed)
        }
        return true
    }

    fun setLongPressSeconds(seconds: Int) {
        val normalized = if (seconds == 10) 10 else 5
        synchronized(lock) {
            prefs.edit().putInt(KEY_LONG_PRESS_SECONDS, normalized).apply()
            _state.value = _state.value.copy(longPressSeconds = normalized)
        }
    }

    fun setResumeOnBoot(enabled: Boolean) {
        synchronized(lock) {
            prefs.edit().putBoolean(KEY_RESUME_ON_BOOT, enabled).apply()
            _state.value = _state.value.copy(resumeOnBoot = enabled)
        }
    }

    fun setKeepScreenOn(enabled: Boolean) {
        synchronized(lock) {
            prefs.edit().putBoolean(KEY_KEEP_SCREEN_ON, enabled).apply()
            _state.value = _state.value.copy(keepScreenOn = enabled)
        }
    }

    companion object {
        private const val PREFS_NAME = "focus_lock_prefs"
        private const val KEY_IS_LOCKED = "is_locked"
        private const val KEY_END_TIME_MS = "end_time_ms"
        private const val KEY_TOTAL_DURATION_MS = "total_duration_ms"
        private const val KEY_FOCUS_NOTE = "focus_note"
        private const val KEY_SELECTED_DURATION_MIN = "selected_duration_min"
        private const val KEY_WHITELIST = "whitelist_packages"
        private const val KEY_EXIT_MODE = "emergency_exit_mode"
        private const val KEY_EMERGENCY_PHRASE = "emergency_phrase"
        private const val KEY_LONG_PRESS_SECONDS = "long_press_seconds"
        private const val KEY_RESUME_ON_BOOT = "resume_on_boot"
        private const val KEY_KEEP_SCREEN_ON = "keep_screen_on"

        @Volatile
        private var instance: LockRepository? = null

        fun getInstance(context: Context): LockRepository {
            return instance ?: synchronized(this) {
                instance ?: LockRepository(context).also { instance = it }
            }
        }
    }
}
