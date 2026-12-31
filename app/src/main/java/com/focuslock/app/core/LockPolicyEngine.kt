package com.focuslock.app.core

enum class AccessDecision {
    ALLOW,
    BLOCK
}

object LockPolicyEngine {

    val DEFAULT_SYSTEM_ALLOWED_PACKAGES: Set<String> = setOf(
        "android",
        "com.android.systemui",
        "com.android.server.telecom",
        "com.android.phone",
        "com.android.incallui",
        "com.android.emergency",
        "com.google.android.dialer",
        "com.android.dialer",
        "com.android.permissioncontroller",
        "com.google.android.permissioncontroller",
        "com.vivo.permissionmanager",
        "com.vivo.doubleinstance",
        "com.vivo.upslide",
        "com.vivo.fingerprintui",
        "com.vivo.faceui",
        "com.google.android.gms",
        "com.google.android.gsf"
    )

    val COMPANION_PACKAGES: Map<String, Set<String>> = mapOf(
        "com.google.android.apps.bard" to setOf("com.google.android.googlequicksearchbox"),
        "com.google.ar.lens" to setOf("com.google.android.googlequicksearchbox"),
        "com.google.android.apps.googleassistant" to setOf("com.google.android.googlequicksearchbox")
    )

    val ALWAYS_BLOCKED_PACKAGES: Set<String> = setOf(
        "com.android.settings"
    )

    fun evaluate(
        packageName: String?,
        isLocked: Boolean,
        selfPackage: String,
        whitelistedPackages: Set<String>,
        dynamicSystemAllowed: Set<String> = emptySet(),
        activeImePackages: Set<String> = emptySet(),
        homeLauncherPackages: Set<String> = emptySet(),
        launchableAppPackages: Set<String>? = null,
        withinWhitelistLaunchGrace: Boolean = false
    ): AccessDecision {
        if (!isLocked) return AccessDecision.ALLOW
        if (packageName.isNullOrBlank()) return AccessDecision.ALLOW
        if (packageName == selfPackage) return AccessDecision.ALLOW
        if (packageName in whitelistedPackages) return AccessDecision.ALLOW
        if (isCompanionOfWhitelisted(packageName, whitelistedPackages)) return AccessDecision.ALLOW
        if (packageName in DEFAULT_SYSTEM_ALLOWED_PACKAGES) return AccessDecision.ALLOW
        if (packageName in dynamicSystemAllowed) return AccessDecision.ALLOW
        if (packageName in activeImePackages) return AccessDecision.ALLOW
        if (packageName in ALWAYS_BLOCKED_PACKAGES) return AccessDecision.BLOCK
        if (packageName in homeLauncherPackages) {
            return if (withinWhitelistLaunchGrace) AccessDecision.ALLOW else AccessDecision.BLOCK
        }
        if (launchableAppPackages != null) {
            return if (packageName in launchableAppPackages) AccessDecision.BLOCK else AccessDecision.ALLOW
        }
        return AccessDecision.BLOCK
    }

    private fun isCompanionOfWhitelisted(
        packageName: String,
        whitelistedPackages: Set<String>
    ): Boolean {
        return whitelistedPackages.any { whitelistedPkg ->
            COMPANION_PACKAGES[whitelistedPkg]?.contains(packageName) == true
        }
    }
}
