package com.example.nodist.ui.appselection

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.nodist.data.repository.MonitoredAppRepository
import com.example.nodist.data.system.InstalledAppInfo
import com.example.nodist.data.system.InstalledAppsProvider
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class SelectableAppItem(
    val packageName: String,
    val appName: String,
    val isMonitored: Boolean
)

data class AppSelectionUiState(
    val isLoading: Boolean = true,
    val searchQuery: String = "",
    val apps: List<SelectableAppItem> = emptyList()
)

class AppSelectionViewModel(
    private val installedAppsProvider: InstalledAppsProvider,
    private val monitoredAppRepository: MonitoredAppRepository
) : ViewModel() {

    private val installedApps = MutableStateFlow<List<InstalledAppInfo>?>(null)
    private val searchQuery = MutableStateFlow("")

    val uiState: StateFlow<AppSelectionUiState> = combine(
        installedApps,
        searchQuery,
        monitoredAppRepository.observeEnabledAppsWithRules()
    ) { installed, query, monitoredList ->
        if (installed == null) {
            AppSelectionUiState(isLoading = true, searchQuery = query)
        } else {
            val monitoredPackages = monitoredList.mapTo(HashSet()) { it.packageName }
            val trimmed = query.trim()
            val filtered = installed
                .asSequence()
                .filter { app ->
                    trimmed.isEmpty() || app.appName.contains(trimmed, ignoreCase = true)
                }
                .map { app ->
                    SelectableAppItem(
                        packageName = app.packageName,
                        appName = app.appName,
                        isMonitored = app.packageName in monitoredPackages
                    )
                }
                .toList()

            AppSelectionUiState(
                isLoading = false,
                searchQuery = query,
                apps = filtered
            )
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = AppSelectionUiState(isLoading = true)
    )

    init {
        refreshInstalledApps()
    }

    fun refreshInstalledApps() {
        viewModelScope.launch {
            installedApps.value = installedAppsProvider.getLaunchableApps()
        }
    }

    fun onSearchQueryChange(query: String) {
        searchQuery.value = query
    }

    fun onToggleAppMonitoring(packageName: String, appName: String, enabled: Boolean) {
        viewModelScope.launch {
            monitoredAppRepository.setMonitoringEnabled(
                packageName = packageName,
                appName = appName,
                enabled = enabled
            )
        }
    }

    companion object {
        fun factory(
            installedAppsProvider: InstalledAppsProvider,
            monitoredAppRepository: MonitoredAppRepository
        ): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                AppSelectionViewModel(installedAppsProvider, monitoredAppRepository)
            }
        }
    }
}
