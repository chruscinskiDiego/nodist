package com.nodist.ui.onboarding

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.nodist.data.system.PermissionChecker
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

class OnboardingViewModel(
    private val permissionChecker: PermissionChecker
) : ViewModel() {

    private val _uiState = MutableStateFlow(currentStatusToState())
    val uiState: StateFlow<OnboardingUiState> = _uiState.asStateFlow()

    fun onRefreshPermissions() {
        val status = permissionChecker.getCurrentStatus()
        _uiState.update { current ->
            current.copy(
                accessibilityGranted = status.accessibilityEnabled,
                usageStatsGranted = status.usageStatsEnabled,
                overlayGranted = status.overlayEnabled
            )
        }
    }

    fun onAccessibilitySettingsOpened() {
        _uiState.update { current ->
            if (current.accessibilityGranted) {
                current
            } else {
                current.copy(accessibilityOpenAttempts = current.accessibilityOpenAttempts + 1)
            }
        }
    }

    private fun currentStatusToState(): OnboardingUiState {
        val status = permissionChecker.getCurrentStatus()
        return OnboardingUiState(
            accessibilityGranted = status.accessibilityEnabled,
            usageStatsGranted = status.usageStatsEnabled,
            overlayGranted = status.overlayEnabled
        )
    }

    companion object {
        fun factory(permissionChecker: PermissionChecker): ViewModelProvider.Factory =
            viewModelFactory {
                initializer { OnboardingViewModel(permissionChecker) }
            }
    }
}
