package com.focuslock.app.core

import kotlin.math.ceil

data class LockSnapshot(
    val isLocked: Boolean,
    val remainingMs: Long,
    val totalDurationMs: Long,
    val progress: Float,
    val formattedTime: String,
    val endTimestampMs: Long
)

object LockSessionCalculator {

    fun computeSnapshot(
        isLocked: Boolean,
        endTimestampMs: Long,
        totalDurationMs: Long,
        nowMs: Long
    ): LockSnapshot {
        if (!isLocked) {
            return LockSnapshot(
                isLocked = false,
                remainingMs = 0L,
                totalDurationMs = totalDurationMs.coerceAtLeast(0L),
                progress = 1f,
                formattedTime = "00:00",
                endTimestampMs = endTimestampMs
            )
        }

        val safeTotal = totalDurationMs.coerceAtLeast(1L)
        val remaining = (endTimestampMs - nowMs).coerceAtLeast(0L)
        val elapsedFraction = (safeTotal - remaining).toFloat() / safeTotal.toFloat()

        return LockSnapshot(
            isLocked = remaining > 0L,
            remainingMs = remaining,
            totalDurationMs = totalDurationMs.coerceAtLeast(0L),
            progress = elapsedFraction.coerceIn(0f, 1f),
            formattedTime = formatRemainingTime(remaining),
            endTimestampMs = endTimestampMs
        )
    }

    fun formatRemainingTime(remainingMs: Long): String {
        if (remainingMs <= 0L) return "00:00"
        val totalSeconds = ceil(remainingMs / 1000.0).toLong()
        val hours = totalSeconds / 3600L
        val minutes = (totalSeconds % 3600L) / 60L
        val seconds = totalSeconds % 60L
        return if (hours > 0L) {
            "%d:%02d:%02d".format(hours, minutes, seconds)
        } else {
            "%02d:%02d".format(minutes, seconds)
        }
    }

    fun isExpired(isLocked: Boolean, endTimestampMs: Long, nowMs: Long): Boolean {
        return isLocked && nowMs >= endTimestampMs
    }

    fun isEmergencyPhraseMatch(input: String, expected: String): Boolean {
        val normalizedExpected = expected.trim()
        if (normalizedExpected.isEmpty()) return false
        return input.trim() == normalizedExpected
    }
}
