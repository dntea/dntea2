package com.focuslock.app.core

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WindowGuardPolicyTest {

    @Test
    fun fullscreenPortrait_returnsFalse() {
        assertFalse(
            WindowGuardPolicy.isSmallWindowOrSplitScreen(
                isInMultiWindowMode = false,
                windowWidthPx = 1080,
                windowHeightPx = 2400,
                screenWidthPx = 1080,
                screenHeightPx = 2400,
                isImeVisible = false
            )
        )
    }

    @Test
    fun fullscreenWithSystemBars_returnsFalse() {
        assertFalse(
            WindowGuardPolicy.isSmallWindowOrSplitScreen(
                isInMultiWindowMode = false,
                windowWidthPx = 1080,
                windowHeightPx = 2160,
                screenWidthPx = 1080,
                screenHeightPx = 2400,
                isImeVisible = false
            )
        )
    }

    @Test
    fun fullscreenWithImeOpen_returnsFalse() {
        assertFalse(
            WindowGuardPolicy.isSmallWindowOrSplitScreen(
                isInMultiWindowMode = false,
                windowWidthPx = 1080,
                windowHeightPx = 1350,
                screenWidthPx = 1080,
                screenHeightPx = 2400,
                isImeVisible = true
            )
        )
    }

    @Test
    fun explicitMultiWindowFlag_returnsTrue() {
        assertTrue(
            WindowGuardPolicy.isSmallWindowOrSplitScreen(
                isInMultiWindowMode = true,
                windowWidthPx = 1080,
                windowHeightPx = 2400,
                screenWidthPx = 1080,
                screenHeightPx = 2400,
                isImeVisible = false
            )
        )
    }

    @Test
    fun originOsMiniFloatingWindow_returnsTrue() {
        assertTrue(
            WindowGuardPolicy.isSmallWindowOrSplitScreen(
                isInMultiWindowMode = false,
                windowWidthPx = 380,
                windowHeightPx = 650,
                screenWidthPx = 1080,
                screenHeightPx = 2400,
                isImeVisible = false
            )
        )
    }

    @Test
    fun verticalSplitScreen_returnsTrue() {
        assertTrue(
            WindowGuardPolicy.isSmallWindowOrSplitScreen(
                isInMultiWindowMode = false,
                windowWidthPx = 1080,
                windowHeightPx = 1150,
                screenWidthPx = 1080,
                screenHeightPx = 2400,
                isImeVisible = false
            )
        )
    }

    @Test
    fun invalidOrZeroDimensions_returnsFalseWhenNotInMultiWindow() {
        assertFalse(
            WindowGuardPolicy.isSmallWindowOrSplitScreen(
                isInMultiWindowMode = false,
                windowWidthPx = 0,
                windowHeightPx = 0,
                screenWidthPx = 1080,
                screenHeightPx = 2400,
                isImeVisible = false
            )
        )
        assertFalse(
            WindowGuardPolicy.isSmallWindowOrSplitScreen(
                isInMultiWindowMode = false,
                windowWidthPx = 400,
                windowHeightPx = 600,
                screenWidthPx = 0,
                screenHeightPx = 0,
                isImeVisible = false
            )
        )
    }
}
