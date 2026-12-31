package com.nodist.ui.onboarding

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.nodist.data.system.PermissionChecker
import com.nodist.domain.model.PermissionStatus
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class OnboardingUiState(
    val permissionStatus: PermissionStatus = PermissionStatus()
) {
    val canCompleteOnboarding: Boolean
        get() = permissionStatus.allGranted
}

class OnboardingViewModel(
    private val permissionChecker: PermissionChecker
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        OnboardingUiState(permissionStatus = permissionChecker.getCurrentStatus())
    )
    val uiState: StateFlow<OnboardingUiState> = _uiState.asStateFlow()

    fun onRefreshPermissions() {
        _uiState.value = OnboardingUiState(permissionStatus = permissionChecker.getCurrentStatus())
    }

    companion object {
        fun factory(permissionChecker: PermissionChecker): ViewModelProvider.Factory =
            viewModelFactory {
                initializer { OnboardingViewModel(permissionChecker) }
            }
    }
}
