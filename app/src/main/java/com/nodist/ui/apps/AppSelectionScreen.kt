package com.nodist.ui.apps

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.nodist.R
import com.nodist.ui.components.AppIcon
import com.nodist.ui.components.NodistIcons
import com.nodist.ui.components.NodistSwitch
import com.nodist.ui.theme.NodistBackground
import com.nodist.ui.theme.NodistNavyAccent
import com.nodist.ui.theme.NodistOutline
import com.nodist.ui.theme.NodistShapes
import com.nodist.ui.theme.NodistSilver
import com.nodist.ui.theme.NodistSpacing
import com.nodist.ui.theme.NodistSurface
import com.nodist.ui.theme.NodistTextPrimary
import com.nodist.ui.theme.NodistTheme

@Composable
fun AppSelectionScreen(
    uiState: AppSelectionUiState,
    onBackClick: () -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onToggleAppMonitoring: (packageName: String, appName: String, enabled: Boolean) -> Unit,
    onMonitoredAppClick: (packageName: String) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxSize(),
        color = NodistBackground
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding()
        ) {
            Surface(color = NodistSurface) {
                Column {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 56.dp)
                            .padding(horizontal = NodistSpacing.xs, vertical = NodistSpacing.xs),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(NodistSpacing.xs)
                        ) {
                            IconButton(
                                onClick = onBackClick,
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(
                                    imageVector = NodistIcons.ArrowBack,
                                    contentDescription = stringResource(R.string.cd_back),
                                    tint = NodistTextPrimary
                                )
                            }
                            Text(
                                text = stringResource(R.string.apps_title),
                                style = MaterialTheme.typography.titleLarge,
                                color = NodistTextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Text(
                            text = pluralStringResource(
                                R.plurals.dashboard_active_count,
                                uiState.monitoredCount,
                                uiState.monitoredCount
                            ),
                            style = MaterialTheme.typography.labelMedium,
                            color = NodistSilver,
                            modifier = Modifier.padding(end = NodistSpacing.md)
                        )
                    }
                    HorizontalDivider(color = NodistOutline.copy(alpha = 0.6f))
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = NodistSpacing.md),
                verticalArrangement = Arrangement.spacedBy(NodistSpacing.md)
            ) {
                OutlinedTextField(
                    value = uiState.searchQuery,
                    onValueChange = onSearchQueryChange,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = NodistSpacing.md),
                    singleLine = true,
                    shape = RoundedCornerShape(50),
                    placeholder = {
                        Text(
                            text = stringResource(R.string.apps_search_placeholder),
                            style = MaterialTheme.typography.bodyMedium,
                            color = NodistSilver
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = NodistIcons.Search,
                            contentDescription = null,
                            tint = NodistSilver,
                            modifier = Modifier.size(20.dp)
                        )
                    },
                    trailingIcon = {
                        if (uiState.searchQuery.isNotEmpty()) {
                            IconButton(
                                onClick = { onSearchQueryChange("") },
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(
                                    imageVector = NodistIcons.Close,
                                    contentDescription = stringResource(R.string.apps_search_clear_cd),
                                    tint = NodistSilver,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    },
                    textStyle = MaterialTheme.typography.bodyMedium.copy(color = NodistTextPrimary),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = NodistSurface,
                        unfocusedContainerColor = NodistSurface,
                        focusedBorderColor = NodistNavyAccent,
                        unfocusedBorderColor = NodistOutline,
                        cursorColor = NodistNavyAccent
                    )
                )

                when {
                    uiState.isLoading -> {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(color = NodistNavyAccent)
                        }
                    }

                    uiState.apps.isEmpty() -> {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(NodistSpacing.lg),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(NodistSpacing.cardGap)
                            ) {
                                val trimmedQuery = uiState.searchQuery.trim()
                                Text(
                                    text = if (trimmedQuery.isNotEmpty()) {
                                        stringResource(R.string.apps_empty_search_format, trimmedQuery)
                                    } else {
                                        stringResource(R.string.apps_empty_none)
                                    },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = NodistSilver,
                                    textAlign = TextAlign.Center
                                )
                                if (trimmedQuery.isNotEmpty()) {
                                    OutlinedButton(
                                        onClick = { onSearchQueryChange("") },
                                        modifier = Modifier.heightIn(min = 48.dp),
                                        shape = NodistShapes.medium,
                                        border = BorderStroke(1.dp, NodistOutline)
                                    ) {
                                        Text(
                                            text = stringResource(R.string.apps_empty_search_clear),
                                            style = MaterialTheme.typography.labelLarge,
                                            color = NodistNavyAccent
                                        )
                                    }
                                }
                            }
                        }
                    }

                    else -> {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(bottom = NodistSpacing.lg),
                            verticalArrangement = Arrangement.spacedBy(NodistSpacing.sm)
                        ) {
                            items(
                                items = uiState.apps,
                                key = { it.packageName }
                            ) { app ->
                                SelectableAppRow(
                                    item = app,
                                    onRowClick = {
                                        if (app.isMonitored) {
                                            onMonitoredAppClick(app.packageName)
                                        }
                                    },
                                    onToggle = { enabled ->
                                        onToggleAppMonitoring(app.packageName, app.appName, enabled)
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SelectableAppRow(
    item: SelectableAppItem,
    onRowClick: () -> Unit,
    onToggle: (Boolean) -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 64.dp)
            .then(
                if (item.isMonitored) {
                    Modifier.clickable(onClick = onRowClick)
                } else {
                    Modifier
                }
            ),
        shape = NodistShapes.large,
        color = NodistSurface,
        border = BorderStroke(1.dp, NodistOutline.copy(alpha = 0.7f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = NodistSpacing.md, vertical = NodistSpacing.cardGap),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .padding(end = NodistSpacing.cardGap),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(NodistSpacing.cardGap)
            ) {
                AppIcon(
                    packageName = item.packageName,
                    contentDescription = item.appName,
                    size = 40.dp
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = item.appName,
                        style = MaterialTheme.typography.titleMedium,
                        color = NodistTextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (item.isMonitored) {
                        Text(
                            text = stringResource(R.string.apps_label_monitored),
                            style = MaterialTheme.typography.labelSmall,
                            color = NodistNavyAccent
                        )
                    }
                }
            }

            NodistSwitch(
                checked = item.isMonitored,
                onCheckedChange = onToggle
            )
        }
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF121214)
@Composable
private fun AppSelectionPreview() {
    NodistTheme {
        AppSelectionScreen(
            uiState = AppSelectionUiState(
                isLoading = false,
                searchQuery = "",
                monitoredCount = 2,
                apps = listOf(
                    SelectableAppItem("com.instagram.android", "Instagram", isMonitored = true),
                    SelectableAppItem("com.spotify.music", "Spotify", isMonitored = false),
                    SelectableAppItem("com.zhiliaoapp.musically", "TikTok", isMonitored = true)
                )
            ),
            onBackClick = {},
            onSearchQueryChange = {},
            onToggleAppMonitoring = { _, _, _ -> },
            onMonitoredAppClick = {}
        )
    }
}
