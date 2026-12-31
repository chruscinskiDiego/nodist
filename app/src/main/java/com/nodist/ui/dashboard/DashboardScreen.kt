package com.nodist.ui.dashboard

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.nodist.R
import com.nodist.ui.components.AppIcon
import com.nodist.ui.components.NodistIcons
import com.nodist.ui.components.PermissionBanner
import com.nodist.ui.components.StatusBadge
import com.nodist.ui.components.StatusBadgeTone
import com.nodist.ui.theme.NodistBackground
import com.nodist.ui.theme.NodistNavyAccent
import com.nodist.ui.theme.NodistNavyDeep
import com.nodist.ui.theme.NodistOutline
import com.nodist.ui.theme.NodistRedLock
import com.nodist.ui.theme.NodistRedText
import com.nodist.ui.theme.NodistShapes
import com.nodist.ui.theme.NodistSilver
import com.nodist.ui.theme.NodistSpacing
import com.nodist.ui.theme.NodistSurface
import com.nodist.ui.theme.NodistSurfaceVariant
import com.nodist.ui.theme.NodistTextPrimary
import com.nodist.ui.theme.NodistTheme
import com.nodist.ui.util.TimeFormatters

@Composable
fun DashboardScreen(
    uiState: DashboardUiState,
    onResumeRefresh: () -> Unit,
    onOpenPermissionFix: () -> Unit,
    onOpenAppSelection: () -> Unit,
    onAppClick: (String) -> Unit,
    onDeactivateApp: (String) -> Unit,
    onRemoveApp: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        onResumeRefresh()
    }

    var uninstalledDialogApp by remember { mutableStateOf<DashboardAppItem?>(null) }

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding(),
        containerColor = NodistBackground,
        topBar = {
            Surface(color = NodistSurface) {
                Column {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 56.dp)
                            .padding(horizontal = NodistSpacing.md, vertical = NodistSpacing.cardGap),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(R.string.app_name),
                            style = MaterialTheme.typography.titleLarge,
                            color = NodistTextPrimary
                        )

                        if (uiState.allPermissionsGranted) {
                            StatusBadge(
                                text = stringResource(R.string.dashboard_status_active),
                                tone = StatusBadgeTone.ACTIVE_NAVY,
                                showDot = true
                            )
                        } else {
                            StatusBadge(
                                text = stringResource(R.string.dashboard_status_attention),
                                tone = StatusBadgeTone.ALERT_RED,
                                showDot = true,
                                onClick = onOpenPermissionFix
                            )
                        }
                    }
                    HorizontalDivider(color = NodistOutline.copy(alpha = 0.6f))
                }
            }
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = onOpenAppSelection,
                shape = CircleShape,
                containerColor = NodistNavyDeep,
                contentColor = NodistTextPrimary
            ) {
                Icon(
                    imageVector = NodistIcons.Add,
                    contentDescription = stringResource(R.string.dashboard_fab_manage_apps)
                )
            }
        }
    ) { innerPadding ->
        if (uiState.isLoading) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = NodistNavyAccent)
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(horizontal = NodistSpacing.md),
                contentPadding = PaddingValues(top = NodistSpacing.md, bottom = 96.dp),
                verticalArrangement = Arrangement.spacedBy(NodistSpacing.md)
            ) {
                if (!uiState.allPermissionsGranted) {
                    item(key = "permission_banner") {
                        PermissionBanner(onClick = onOpenPermissionFix)
                    }
                }

                item(key = "metrics_row") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(IntrinsicSize.Max),
                        horizontalArrangement = Arrangement.spacedBy(NodistSpacing.cardGap)
                    ) {
                        MetricCard(
                            value = uiState.totalBlockedAttemptsToday.toString(),
                            label = stringResource(R.string.dashboard_metric_avoided_label),
                            useDisplayStyle = true,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                        )
                        MetricCard(
                            value = TimeFormatters.formatMinutesDuration(uiState.totalUsageMinutesToday),
                            label = stringResource(R.string.dashboard_metric_usage_label),
                            useDisplayStyle = false,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                        )
                    }
                }

                item(key = "apps_section_header") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = NodistSpacing.xs),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(R.string.dashboard_section_apps),
                            style = MaterialTheme.typography.titleMedium,
                            color = NodistTextPrimary
                        )
                        Text(
                            text = pluralStringResource(
                                R.plurals.dashboard_active_count,
                                uiState.activeAppsCount,
                                uiState.activeAppsCount
                            ),
                            style = MaterialTheme.typography.labelMedium,
                            color = NodistSilver
                        )
                    }
                }

                if (uiState.isEmpty) {
                    item(key = "empty_state") {
                        DashboardEmptyStateCard(onSelectAppsClick = onOpenAppSelection)
                    }
                } else {
                    items(
                        items = uiState.monitoredApps,
                        key = { it.packageName }
                    ) { item ->
                        MonitoredAppCard(
                            item = item,
                            onClick = {
                                if (item.status == DashboardAppStatus.UNINSTALLED) {
                                    uninstalledDialogApp = item
                                } else {
                                    onAppClick(item.packageName)
                                }
                            },
                            onRemoveUninstalledClick = { uninstalledDialogApp = item }
                        )
                    }
                }
            }
        }
    }

    val pendingUninstalled = uninstalledDialogApp
    if (pendingUninstalled != null) {
        AlertDialog(
            onDismissRequest = { uninstalledDialogApp = null },
            containerColor = NodistSurface,
            titleContentColor = NodistTextPrimary,
            textContentColor = NodistSilver,
            title = {
                Text(
                    text = stringResource(R.string.dashboard_uninstalled_dialog_title),
                    style = MaterialTheme.typography.titleLarge
                )
            },
            text = {
                Text(
                    text = stringResource(
                        R.string.dashboard_uninstalled_dialog_body,
                        pendingUninstalled.appName
                    ),
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        onDeactivateApp(pendingUninstalled.packageName)
                        uninstalledDialogApp = null
                    }
                ) {
                    Text(
                        text = stringResource(R.string.action_deactivate),
                        color = NodistNavyAccent
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onRemoveApp(pendingUninstalled.packageName)
                        uninstalledDialogApp = null
                    }
                ) {
                    Text(
                        text = stringResource(R.string.action_remove),
                        color = NodistRedText
                    )
                }
            }
        )
    }
}

@Composable
private fun MetricCard(
    value: String,
    label: String,
    useDisplayStyle: Boolean,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.heightIn(min = 108.dp),
        shape = NodistShapes.large,
        color = NodistSurface,
        border = BorderStroke(1.dp, NodistOutline)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(NodistSpacing.md),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = value,
                style = if (useDisplayStyle) {
                    MaterialTheme.typography.displayMedium
                } else {
                    MaterialTheme.typography.titleLarge
                },
                color = NodistTextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(NodistSpacing.sm))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = NodistSilver
            )
        }
    }
}

@Composable
private fun MonitoredAppCard(
    item: DashboardAppItem,
    onClick: () -> Unit,
    onRemoveUninstalledClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = NodistShapes.large,
        color = NodistSurface,
        border = BorderStroke(1.dp, NodistOutline)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(NodistSpacing.md),
            verticalArrangement = Arrangement.spacedBy(NodistSpacing.cardGap)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = NodistSpacing.sm),
                    horizontalArrangement = Arrangement.spacedBy(NodistSpacing.cardGap),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AppIcon(
                        packageName = item.packageName,
                        contentDescription = item.appName,
                        size = 44.dp
                    )
                    Text(
                        text = item.appName,
                        style = MaterialTheme.typography.titleMedium,
                        color = NodistTextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                DashboardStatusBadge(status = item.status)
            }

            if (item.status == DashboardAppStatus.UNINSTALLED) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(
                        onClick = onRemoveUninstalledClick,
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.action_remove),
                            style = MaterialTheme.typography.labelLarge,
                            color = NodistRedText
                        )
                    }
                }
            } else {
                val limit = item.dailyLimitMinutes
                if (limit != null && limit > 0) {
                    val isLimitReached = item.usedMinutesToday >= limit ||
                        item.status == DashboardAppStatus.BLOCKED_DAILY_LIMIT
                    val remaining = (limit - item.usedMinutesToday).coerceAtLeast(0)
                    val targetProgress = (item.usedMinutesToday.toFloat() / limit.toFloat())
                        .coerceIn(0f, 1f)
                    val animatedProgress by animateFloatAsState(
                        targetValue = targetProgress,
                        label = "daily_limit_progress"
                    )

                    Column(verticalArrangement = Arrangement.spacedBy(NodistSpacing.sm)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = TimeFormatters.formatShortUsageRatio(
                                    usedMinutes = item.usedMinutesToday,
                                    limitMinutes = limit
                                ),
                                style = MaterialTheme.typography.bodyMedium,
                                color = NodistTextPrimary
                            )
                            Text(
                                text = if (isLimitReached) {
                                    stringResource(R.string.dashboard_limit_reached)
                                } else {
                                    stringResource(
                                        R.string.dashboard_remaining_format,
                                        TimeFormatters.formatMinutesDuration(remaining)
                                    )
                                },
                                style = MaterialTheme.typography.labelMedium,
                                color = if (isLimitReached) NodistRedText else NodistSilver
                            )
                        }

                        LinearProgressIndicator(
                            progress = { animatedProgress },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp),
                            color = if (isLimitReached) NodistRedLock else NodistNavyAccent,
                            trackColor = NodistSurfaceVariant,
                            strokeCap = StrokeCap.Round,
                            drawStopIndicator = {}
                        )
                    }
                } else {
                    // RF-06: apps sem limite diário NÃO exibem barra de porcentagem
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(
                                R.string.dashboard_usage_today_format,
                                TimeFormatters.formatMinutesDuration(item.usedMinutesToday)
                            ),
                            style = MaterialTheme.typography.bodyMedium,
                            color = NodistTextPrimary
                        )
                        Text(
                            text = stringResource(R.string.dashboard_no_daily_limit),
                            style = MaterialTheme.typography.labelSmall,
                            color = NodistSilver
                        )
                    }
                }
            }

            if (item.blockedAttemptsToday > 0) {
                Text(
                    text = pluralStringResource(
                        R.plurals.dashboard_avoided_attempts_today,
                        item.blockedAttemptsToday,
                        item.blockedAttemptsToday
                    ),
                    style = MaterialTheme.typography.labelSmall,
                    color = NodistSilver
                )
            }
        }
    }
}

@Composable
private fun DashboardStatusBadge(status: DashboardAppStatus) {
    val (labelRes, tone) = when (status) {
        DashboardAppStatus.ALLOWED -> R.string.dashboard_badge_allowed to StatusBadgeTone.ACTIVE_NAVY
        DashboardAppStatus.BLOCKED_DAILY_LIMIT -> R.string.dashboard_badge_blocked to StatusBadgeTone.ALERT_RED
        DashboardAppStatus.BLOCKED_SCHEDULE -> R.string.dashboard_badge_schedule to StatusBadgeTone.ALERT_RED
        DashboardAppStatus.UNINSTALLED -> R.string.dashboard_badge_uninstalled to StatusBadgeTone.NEUTRAL
    }
    StatusBadge(text = stringResource(labelRes), tone = tone)
}

@Composable
private fun DashboardEmptyStateCard(
    onSelectAppsClick: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = NodistShapes.large,
        color = NodistSurface,
        border = BorderStroke(1.dp, NodistOutline)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(NodistSpacing.lg),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(NodistSpacing.cardGap)
        ) {
            Icon(
                imageVector = NodistIcons.Shield,
                contentDescription = null,
                tint = NodistNavyAccent,
                modifier = Modifier.size(36.dp)
            )
            Text(
                text = stringResource(R.string.dashboard_empty_title),
                style = MaterialTheme.typography.titleMedium,
                color = NodistTextPrimary,
                textAlign = TextAlign.Center
            )
            Text(
                text = stringResource(R.string.dashboard_empty_subtitle),
                style = MaterialTheme.typography.bodyMedium,
                color = NodistSilver,
                textAlign = TextAlign.Center
            )
            Button(
                onClick = onSelectAppsClick,
                modifier = Modifier.heightIn(min = 48.dp),
                shape = NodistShapes.medium,
                colors = ButtonDefaults.buttonColors(
                    containerColor = NodistNavyDeep,
                    contentColor = NodistTextPrimary
                )
            ) {
                Text(
                    text = stringResource(R.string.dashboard_empty_cta),
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF121214)
@Composable
private fun DashboardPopulatedPreview() {
    NodistTheme {
        DashboardScreen(
            uiState = DashboardUiState(
                isLoading = false,
                allPermissionsGranted = true,
                totalBlockedAttemptsToday = 7,
                totalUsageMinutesToday = 75,
                monitoredApps = listOf(
                    DashboardAppItem(
                        packageName = "com.instagram.android",
                        appName = "Instagram",
                        usedMinutesToday = 12,
                        dailyLimitMinutes = 45,
                        blockedAttemptsToday = 0,
                        status = DashboardAppStatus.ALLOWED
                    ),
                    DashboardAppItem(
                        packageName = "com.zhiliaoapp.musically",
                        appName = "TikTok",
                        usedMinutesToday = 30,
                        dailyLimitMinutes = 30,
                        blockedAttemptsToday = 4,
                        status = DashboardAppStatus.BLOCKED_DAILY_LIMIT
                    ),
                    DashboardAppItem(
                        packageName = "com.twitter.android",
                        appName = "X",
                        usedMinutesToday = 21,
                        dailyLimitMinutes = 60,
                        blockedAttemptsToday = 3,
                        status = DashboardAppStatus.BLOCKED_SCHEDULE,
                        unblockMinuteOfDay = 1080
                    ),
                    DashboardAppItem(
                        packageName = "com.google.android.youtube",
                        appName = "YouTube",
                        usedMinutesToday = 12,
                        dailyLimitMinutes = null,
                        blockedAttemptsToday = 0,
                        status = DashboardAppStatus.ALLOWED
                    ),
                    DashboardAppItem(
                        packageName = "com.removed.app",
                        appName = "App Antigo",
                        usedMinutesToday = 0,
                        dailyLimitMinutes = 20,
                        blockedAttemptsToday = 0,
                        status = DashboardAppStatus.UNINSTALLED
                    )
                )
            ),
            onResumeRefresh = {},
            onOpenPermissionFix = {},
            onOpenAppSelection = {},
            onAppClick = {},
            onDeactivateApp = {},
            onRemoveApp = {}
        )
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF121214)
@Composable
private fun DashboardEmptyPreview() {
    NodistTheme {
        DashboardScreen(
            uiState = DashboardUiState(
                isLoading = false,
                allPermissionsGranted = true,
                totalBlockedAttemptsToday = 0,
                totalUsageMinutesToday = 0,
                monitoredApps = emptyList()
            ),
            onResumeRefresh = {},
            onOpenPermissionFix = {},
            onOpenAppSelection = {},
            onAppClick = {},
            onDeactivateApp = {},
            onRemoveApp = {}
        )
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF121214)
@Composable
private fun DashboardPermissionBannerPreview() {
    NodistTheme {
        DashboardScreen(
            uiState = DashboardUiState(
                isLoading = false,
                allPermissionsGranted = false,
                totalBlockedAttemptsToday = 2,
                totalUsageMinutesToday = 18,
                monitoredApps = listOf(
                    DashboardAppItem(
                        packageName = "com.instagram.android",
                        appName = "Instagram",
                        usedMinutesToday = 18,
                        dailyLimitMinutes = 30,
                        blockedAttemptsToday = 2,
                        status = DashboardAppStatus.ALLOWED
                    )
                )
            ),
            onResumeRefresh = {},
            onOpenPermissionFix = {},
            onOpenAppSelection = {},
            onAppClick = {},
            onDeactivateApp = {},
            onRemoveApp = {}
        )
    }
}
