package com.nodist.ui.apps

data class SelectableAppItem(
    val packageName: String,
    val appName: String,
    val isMonitored: Boolean
)

data class AppSelectionUiState(
    val isLoading: Boolean = true,
    val searchQuery: String = "",
    val apps: List<SelectableAppItem> = emptyList(),
    val monitoredCount: Int = 0
)
