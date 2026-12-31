package com.focuslock.app.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LockSessionCalculatorTest {

    @Test
    fun formatRemainingTime_underOneHour_usesMmSsWithCeiling() {
        assertEquals("25:00", LockSessionCalculator.formatRemainingTime(25 * 60_000L))
        assertEquals("00:01", LockSessionCalculator.formatRemainingTime(100L))
        assertEquals("00:01", LockSessionCalculator.formatRemainingTime(1_000L))
        assertEquals("00:02", LockSessionCalculator.formatRemainingTime(1_001L))
        assertEquals("00:00", LockSessionCalculator.formatRemainingTime(0L))
        assertEquals("00:00", LockSessionCalculator.formatRemainingTime(-5_000L))
    }

    @Test
    fun formatRemainingTime_oneHourOrMore_usesHmmSs() {
        assertEquals("1:00:00", LockSessionCalculator.formatRemainingTime(3_600_000L))
        assertEquals("2:05:09", LockSessionCalculator.formatRemainingTime((2 * 3600 + 5 * 60 + 9) * 1000L))
    }

    @Test
    fun computeSnapshot_calculatesProgressAndRemainingCorrectly() {
        val total = 10 * 60_000L
        val end = 1_000_000L + total
        val mid = LockSessionCalculator.computeSnapshot(
            isLocked = true,
            endTimestampMs = end,
            totalDurationMs = total,
            nowMs = 1_000_000L + 250_000L
        )
        assertTrue(mid.isLocked)
        assertEquals(350_000L, mid.remainingMs)
        assertEquals(250_000f / 600_000f, mid.progress, 0.0001f)
        assertEquals("05:50", mid.formattedTime)
    }

    @Test
    fun computeSnapshot_whenExpired_clampsToZero() {
        val snap = LockSessionCalculator.computeSnapshot(
            isLocked = true,
            endTimestampMs = 100_000L,
            totalDurationMs = 60_000L,
            nowMs = 120_000L
        )
        assertFalse(snap.isLocked)
        assertEquals(0L, snap.remainingMs)
        assertEquals(1f, snap.progress, 0.0001f)
        assertEquals("00:00", snap.formattedTime)
    }

    @Test
    fun isExpired_returnsTrueOnlyWhenLockedAndPastEnd() {
        assertFalse(LockSessionCalculator.isExpired(isLocked = false, endTimestampMs = 100L, nowMs = 200L))
        assertFalse(LockSessionCalculator.isExpired(isLocked = true, endTimestampMs = 200L, nowMs = 199L))
        assertTrue(LockSessionCalculator.isExpired(isLocked = true, endTimestampMs = 200L, nowMs = 200L))
        assertTrue(LockSessionCalculator.isExpired(isLocked = true, endTimestampMs = 200L, nowMs = 201L))
    }

    @Test
    fun isEmergencyPhraseMatch_trimsAndRejectsBlankExpected() {
        assertTrue(LockSessionCalculator.isEmergencyPhraseMatch("  退出专注  ", "退出专注"))
        assertFalse(LockSessionCalculator.isEmergencyPhraseMatch("退出", "退出专注"))
        assertFalse(LockSessionCalculator.isEmergencyPhraseMatch("", ""))
        assertFalse(LockSessionCalculator.isEmergencyPhraseMatch("abc", "   "))
    }
}
