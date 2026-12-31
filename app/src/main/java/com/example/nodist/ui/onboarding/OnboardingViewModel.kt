package com.example.nodist.ui.onboarding

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.nodist.data.system.PermissionMonitor
import com.example.nodist.domain.model.PermissionStatus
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
    private val permissionMonitor: PermissionMonitor
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        OnboardingUiState(permissionStatus = permissionMonitor.getCurrentStatus())
    )
    val uiState: StateFlow<OnboardingUiState> = _uiState.asStateFlow()

    fun onRefreshPermissions() {
        _uiState.value = OnboardingUiState(permissionStatus = permissionMonitor.getCurrentStatus())
    }

    companion object {
        fun factory(permissionMonitor: PermissionMonitor): ViewModelProvider.Factory =
            viewModelFactory {
                initializer { OnboardingViewModel(permissionMonitor) }
            }
    }
}
