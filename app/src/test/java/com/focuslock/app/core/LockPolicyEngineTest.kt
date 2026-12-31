package com.focuslock.app.core

import org.junit.Assert.assertEquals
import org.junit.Test

class LockPolicyEngineTest {

    private val selfPkg = "com.focuslock.app"
    private val whitelist = setOf("com.tencent.mm", "com.example.dict")
    private val dynamicSystem = setOf("com.miui.phone.dialer")
    private val imePackages = setOf("com.sohu.inputmethod.sogou")

    @Test
    fun unlocked_allowsAnyApp() {
        val decision = LockPolicyEngine.evaluate(
            packageName = "com.zhihu.android",
            isLocked = false,
            selfPackage = selfPkg,
            whitelistedPackages = emptySet()
        )
        assertEquals(AccessDecision.ALLOW, decision)
    }

    @Test
    fun locked_allowsSelfPackage() {
        val decision = LockPolicyEngine.evaluate(
            packageName = selfPkg,
            isLocked = true,
            selfPackage = selfPkg,
            whitelistedPackages = emptySet()
        )
        assertEquals(AccessDecision.ALLOW, decision)
    }

    @Test
    fun locked_allowsWhitelistedPackage() {
        val decision = LockPolicyEngine.evaluate(
            packageName = "com.example.dict",
            isLocked = true,
            selfPackage = selfPkg,
            whitelistedPackages = whitelist
        )
        assertEquals(AccessDecision.ALLOW, decision)
    }

    @Test
    fun locked_blocksNonWhitelistedPackage() {
        val decision = LockPolicyEngine.evaluate(
            packageName = "com.ss.android.ugc.aweme",
            isLocked = true,
            selfPackage = selfPkg,
            whitelistedPackages = whitelist,
            dynamicSystemAllowed = dynamicSystem,
            activeImePackages = imePackages
        )
        assertEquals(AccessDecision.BLOCK, decision)
    }

    @Test
    fun locked_allowsDefaultSystemUiAndDialer() {
        assertEquals(
            AccessDecision.ALLOW,
            LockPolicyEngine.evaluate(
                packageName = "com.android.systemui",
                isLocked = true,
                selfPackage = selfPkg,
                whitelistedPackages = emptySet()
            )
        )
        assertEquals(
            AccessDecision.ALLOW,
            LockPolicyEngine.evaluate(
                packageName = "com.android.incallui",
                isLocked = true,
                selfPackage = selfPkg,
                whitelistedPackages = emptySet()
            )
        )
    }

    @Test
    fun locked_allowsDynamicDialerAndActiveIme() {
        assertEquals(
            AccessDecision.ALLOW,
            LockPolicyEngine.evaluate(
                packageName = "com.miui.phone.dialer",
                isLocked = true,
                selfPackage = selfPkg,
                whitelistedPackages = emptySet(),
                dynamicSystemAllowed = dynamicSystem
            )
        )
        assertEquals(
            AccessDecision.ALLOW,
            LockPolicyEngine.evaluate(
                packageName = "com.sohu.inputmethod.sogou",
                isLocked = true,
                selfPackage = selfPkg,
                whitelistedPackages = emptySet(),
                activeImePackages = imePackages
            )
        )
    }

    @Test
    fun locked_allowsNullOrBlankPackageSafely() {
        assertEquals(
            AccessDecision.ALLOW,
            LockPolicyEngine.evaluate(
                packageName = null,
                isLocked = true,
                selfPackage = selfPkg,
                whitelistedPackages = emptySet()
            )
        )
        assertEquals(
            AccessDecision.ALLOW,
            LockPolicyEngine.evaluate(
                packageName = "   ",
                isLocked = true,
                selfPackage = selfPkg,
                whitelistedPackages = emptySet()
            )
        )
    }

    @Test
    fun locked_allowsNonLaunchableOemOverlay_whenLaunchableAppsProvided() {
        val launchable = setOf("com.ss.android.ugc.aweme", "com.zhihu.android")
        assertEquals(
            AccessDecision.ALLOW,
            LockPolicyEngine.evaluate(
                packageName = "com.vivo.atomicisland.overlay",
                isLocked = true,
                selfPackage = selfPkg,
                whitelistedPackages = whitelist,
                launchableAppPackages = launchable
            )
        )
    }

    @Test
    fun locked_blocksLaunchableNonWhitelistedApp_whenLaunchableAppsProvided() {
        val launchable = setOf("com.ss.android.ugc.aweme", "com.zhihu.android")
        assertEquals(
            AccessDecision.BLOCK,
            LockPolicyEngine.evaluate(
                packageName = "com.zhihu.android",
                isLocked = true,
                selfPackage = selfPkg,
                whitelistedPackages = whitelist,
                launchableAppPackages = launchable
            )
        )
    }

    @Test
    fun locked_alwaysBlocksSettingsEvenIfNotInLaunchableSet() {
        assertEquals(
            AccessDecision.BLOCK,
            LockPolicyEngine.evaluate(
                packageName = "com.android.settings",
                isLocked = true,
                selfPackage = selfPkg,
                whitelistedPackages = emptySet(),
                launchableAppPackages = emptySet()
            )
        )
    }

    @Test
    fun locked_homeLauncherBlockedNormally_allowedDuringLaunchGrace() {
        val launchers = setOf("com.bbk.launcher2")
        assertEquals(
            AccessDecision.BLOCK,
            LockPolicyEngine.evaluate(
                packageName = "com.bbk.launcher2",
                isLocked = true,
                selfPackage = selfPkg,
                whitelistedPackages = whitelist,
                homeLauncherPackages = launchers,
                withinWhitelistLaunchGrace = false
            )
        )
        assertEquals(
            AccessDecision.ALLOW,
            LockPolicyEngine.evaluate(
                packageName = "com.bbk.launcher2",
                isLocked = true,
                selfPackage = selfPkg,
                whitelistedPackages = whitelist,
                homeLauncherPackages = launchers,
                withinWhitelistLaunchGrace = true
            )
        )
    }

    @Test
    fun locked_allowsVivoPermissionManagerAndPermissionController() {
        assertEquals(
            AccessDecision.ALLOW,
            LockPolicyEngine.evaluate(
                packageName = "com.vivo.permissionmanager",
                isLocked = true,
                selfPackage = selfPkg,
                whitelistedPackages = emptySet()
            )
        )
        assertEquals(
            AccessDecision.ALLOW,
            LockPolicyEngine.evaluate(
                packageName = "com.android.permissioncontroller",
                isLocked = true,
                selfPackage = selfPkg,
                whitelistedPackages = emptySet()
            )
        )
    }

    @Test
    fun locked_allowsGoogleAppCompanion_onlyWhenGeminiWhitelisted() {
        val launchable = setOf(
            "com.google.android.apps.bard",
            "com.google.android.googlequicksearchbox"
        )
        assertEquals(
            AccessDecision.ALLOW,
            LockPolicyEngine.evaluate(
                packageName = "com.google.android.googlequicksearchbox",
                isLocked = true,
                selfPackage = selfPkg,
                whitelistedPackages = setOf("com.google.android.apps.bard"),
                launchableAppPackages = launchable
            )
        )
        assertEquals(
            AccessDecision.BLOCK,
            LockPolicyEngine.evaluate(
                packageName = "com.google.android.googlequicksearchbox",
                isLocked = true,
                selfPackage = selfPkg,
                whitelistedPackages = emptySet(),
                launchableAppPackages = launchable
            )
        )
    }

    @Test
    fun locked_allowsGooglePlayServices() {
        assertEquals(
            AccessDecision.ALLOW,
            LockPolicyEngine.evaluate(
                packageName = "com.google.android.gms",
                isLocked = true,
                selfPackage = selfPkg,
                whitelistedPackages = emptySet()
            )
        )
    }
}
