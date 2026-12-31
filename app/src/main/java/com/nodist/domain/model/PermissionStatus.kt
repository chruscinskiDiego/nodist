package com.nodist.domain.model

data class PermissionStatus(
    val accessibilityEnabled: Boolean = false,
    val usageStatsEnabled: Boolean = false,
    val overlayEnabled: Boolean = false
) {
    val allGranted: Boolean
        get() = accessibilityEnabled && usageStatsEnabled && overlayEnabled
}
