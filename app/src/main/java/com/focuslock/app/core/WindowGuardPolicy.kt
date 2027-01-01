package com.focuslock.app.core

object WindowGuardPolicy {

    private const val MIN_WIDTH_RATIO = 0.85f
    private const val MIN_HEIGHT_RATIO = 0.75f

    fun isSmallWindowOrSplitScreen(
        isInMultiWindowMode: Boolean,
        windowWidthPx: Int,
        windowHeightPx: Int,
        screenWidthPx: Int,
        screenHeightPx: Int,
        isImeVisible: Boolean
    ): Boolean {
        if (isInMultiWindowMode) return true
        if (screenWidthPx <= 0 || screenHeightPx <= 0 || windowWidthPx <= 0 || windowHeightPx <= 0) {
            return false
        }
        if (windowWidthPx < screenWidthPx * MIN_WIDTH_RATIO) return true
        if (!isImeVisible && windowHeightPx < screenHeightPx * MIN_HEIGHT_RATIO) return true
        return false
    }
}
