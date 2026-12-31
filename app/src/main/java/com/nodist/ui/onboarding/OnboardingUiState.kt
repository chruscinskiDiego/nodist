package com.nodist.ui.onboarding

data class OnboardingUiState(
    val accessibilityGranted: Boolean = false,
    val usageStatsGranted: Boolean = false,
    val overlayGranted: Boolean = false,
    val accessibilityOpenAttempts: Int = 0
) {
    val allGranted: Boolean
        get() = accessibilityGranted && usageStatsGranted && overlayGranted

    val showRestrictedSettingsHint: Boolean
        get() = !accessibilityGranted && accessibilityOpenAttempts >= 2
}
