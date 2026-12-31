package com.example.nodist.ui.dashboard

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.example.nodist.domain.model.BlockReason
import com.example.nodist.ui.components.InstalledAppIcon
import com.example.nodist.ui.components.NodistIcons
import com.example.nodist.ui.theme.DarkErrorContainer
import com.example.nodist.ui.theme.DarkOnErrorContainer
import com.example.nodist.ui.theme.DarkOnPrimaryContainer
import com.example.nodist.ui.theme.DarkOnSecondaryContainer
import com.example.nodist.ui.theme.DarkOnSurface
import com.example.nodist.ui.theme.DarkOnSurfaceVariant
import com.example.nodist.ui.theme.DarkOutlineVariant
import com.example.nodist.ui.theme.DarkPrimary
import com.example.nodist.ui.theme.DarkPrimaryContainer
import com.example.nodist.ui.theme.DarkSecondaryContainer
import com.example.nodist.ui.theme.DarkSurface
import com.example.nodist.ui.theme.DarkSurfaceContainer
import com.example.nodist.ui.theme.DarkSurfaceContainerHighest
import com.example.nodist.ui.theme.DarkSurfaceContainerLow
import com.example.nodist.ui.theme.NodistMonoStyle
import com.example.nodist.ui.theme.OnSuccessContainer
import com.example.nodist.ui.theme.PadlockRed
import com.example.nodist.ui.theme.SuccessContainer

@Composable
fun DashboardScreen(
    uiState: DashboardUiState,
    onResumeRefresh: () -> Unit,
    onOpenPermissionFix: () -> Unit,
    onOpenAppSelection: () -> Unit,
    onAppClick: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        onResumeRefresh()
    }

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding(),
        containerColor = DarkSurface,
        topBar = {
            Column {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Nodist",
                        style = MaterialTheme.typography.headlineSmall,
                        color = DarkOnSurface
                    )

                    ProtectionStatusChip(
                        isFullyActive = uiState.isProtectionFullyActive,
                        onClick = if (uiState.isProtectionFullyActive) null else onOpenPermissionFix
                    )
                }
                HorizontalDivider(color = DarkOutlineVariant.copy(alpha = 0.4f))
            }
        },
        floatingActionButton = {
            Surface(
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, DarkOutlineVariant),
                color = DarkPrimaryContainer
            ) {
                ExtendedFloatingActionButton(
                    onClick = onOpenAppSelection,
                    shape = RoundedCornerShape(16.dp),
                    containerColor = DarkPrimaryContainer,
                    contentColor = DarkOnPrimaryContainer,
                    icon = {
                        Icon(
                            imageVector = NodistIcons.Add,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp)
                        )
                    },
                    text = {
                        Text(
                            text = "Gerenciar apps",
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                )
            }
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp),
            contentPadding = PaddingValues(top = 16.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(24.dp)
        ) {
            if (!uiState.isProtectionFullyActive) {
                item(key = "permission_warning") {
                    IncompleteProtectionBanner(onFixClick = onOpenPermissionFix)
                }
            }

            // Metrics Grid
            item(key = "metrics_grid") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Max),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    MetricCard(
                        title = "Tentativas evitadas hoje",
                        value = uiState.avoidedAttemptsToday.toString(),
                        icon = NodistIcons.Block,
                        iconTint = DarkPrimary,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                    )

                    MetricCard(
                        title = "Tempo total hoje",
                        value = formatMinutesCompact(uiState.totalUsageMinutesToday),
                        icon = NodistIcons.Schedule,
                        iconTint = DarkOnSurfaceVariant,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                    )
                }
            }

            // Section Header
            item(key = "apps_header") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Apps monitorados",
                        style = MaterialTheme.typography.titleMedium,
                        color = DarkOnSurface
                    )
                    val count = uiState.monitoredApps.size
                    Text(
                        text = if (count == 1) "1 ativo" else "$count ativos",
                        style = MaterialTheme.typography.labelMedium,
                        color = DarkOnSurfaceVariant
                    )
                }
            }

            if (uiState.isEmpty) {
                item(key = "empty_state") {
                    EmptyMonitoredAppsCard(onOpenAppSelection = onOpenAppSelection)
                }
            } else {
                items(
                    items = uiState.monitoredApps,
                    key = { it.packageName }
                ) { item ->
                    MonitoredAppCard(
                        item = item,
                        onClick = { onAppClick(item.packageName) }
                    )
                }
            }
        }
    }
}

@Composable
private fun ProtectionStatusChip(
    isFullyActive: Boolean,
    onClick: (() -> Unit)?
) {
    val bgColor = if (isFullyActive) SuccessContainer else DarkErrorContainer
    val textColor = if (isFullyActive) OnSuccessContainer else DarkOnErrorContainer
    val label = if (isFullyActive) "Proteção Ativa" else "Atenção necessária"

    Surface(
        shape = RoundedCornerShape(999.dp),
        color = bgColor,
        modifier = if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = NodistIcons.Shield,
                contentDescription = null,
                tint = textColor,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = textColor
            )
        }
    }
}

@Composable
private fun IncompleteProtectionBanner(
    onFixClick: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = DarkSurfaceContainer,
        border = BorderStroke(1.dp, PadlockRed.copy(alpha = 0.5f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 12.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = "Proteção incompleta",
                    style = MaterialTheme.typography.titleMedium,
                    color = DarkOnSurface
                )
                Text(
                    text = "Alguma permissão obrigatória está desativada. Reative para manter os bloqueios funcionando.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = DarkOnSurfaceVariant
                )
            }
            Button(
                onClick = onFixClick,
                shape = RoundedCornerShape(12.dp),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = DarkPrimaryContainer,
                    contentColor = DarkOnPrimaryContainer
                )
            ) {
                Text(
                    text = "Reativar",
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }
    }
}

@Composable
private fun MetricCard(
    title: String,
    value: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    iconTint: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = DarkSurfaceContainerLow,
        border = BorderStroke(1.dp, DarkOutlineVariant)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelMedium,
                    color = DarkOnSurfaceVariant,
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 6.dp)
                )
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(18.dp)
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.displayMedium,
                color = DarkOnSurface
            )
        }
    }
}

@Composable
private fun MonitoredAppCard(
    item: DashboardAppItem,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        color = DarkSurfaceContainer,
        border = BorderStroke(1.dp, DarkOutlineVariant)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    InstalledAppIcon(
                        packageName = item.packageName,
                        appName = item.appName,
                        size = 40.dp,
                        cornerRadius = 12.dp
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = item.appName,
                            style = MaterialTheme.typography.titleMedium,
                            color = DarkOnSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        val subtitle = if (item.dailyLimitMinutes != null) {
                            "${item.usageMinutesToday}m / ${item.dailyLimitMinutes}m"
                        } else {
                            "${item.usageMinutesToday}m hoje · Sem limite diário"
                        }
                        Text(
                            text = subtitle,
                            style = NodistMonoStyle,
                            color = DarkOnSurfaceVariant,
                            maxLines = 2
                        )
                    }
                }

                StatusBadge(reason = item.activeBlockReason)
            }

            // Progress bar rendered ONLY when a daily limit is configured (RF-06)
            val dailyLimit = item.dailyLimitMinutes
            if (dailyLimit != null && dailyLimit > 0) {
                val progress = (item.usageMinutesToday.toFloat() / dailyLimit.toFloat()).coerceIn(0f, 1f)
                val barColor = if (
                    item.activeBlockReason == BlockReason.DAILY_LIMIT ||
                    item.usageMinutesToday >= dailyLimit
                ) {
                    PadlockRed
                } else {
                    DarkPrimary
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(DarkSurfaceContainerHighest)
                ) {
                    if (progress > 0f) {
                        Box(
                            modifier = Modifier
                                .fillMaxHeight()
                                .fillMaxWidth(progress)
                                .clip(RoundedCornerShape(999.dp))
                                .background(barColor)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StatusBadge(reason: BlockReason?) {
    val (bg, fg, label) = when (reason) {
        BlockReason.DAILY_LIMIT -> Triple(DarkErrorContainer, DarkOnErrorContainer, "Bloqueado")
        BlockReason.SCHEDULE -> Triple(
            DarkSecondaryContainer,
            DarkOnSecondaryContainer,
            "Horário bloqueado"
        )

        null -> Triple(SuccessContainer, OnSuccessContainer, "Liberado")
    }

    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(bg)
            .padding(horizontal = 8.dp, vertical = 4.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = fg
        )
    }
}

@Composable
private fun EmptyMonitoredAppsCard(
    onOpenAppSelection: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = DarkSurfaceContainerLow,
        border = BorderStroke(1.dp, DarkOutlineVariant)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Nenhum aplicativo monitorado",
                style = MaterialTheme.typography.titleMedium,
                color = DarkOnSurface
            )
            Text(
                text = "Escolha os aplicativos que geram distração para definir limites diários ou horários de bloqueio.",
                style = MaterialTheme.typography.bodyMedium,
                color = DarkOnSurfaceVariant
            )
            Button(
                onClick = onOpenAppSelection,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = DarkPrimaryContainer,
                    contentColor = DarkOnPrimaryContainer
                )
            ) {
                Text(
                    text = "Escolher aplicativos",
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }
    }
}

private fun formatMinutesCompact(totalMinutes: Int): String {
    if (totalMinutes < 60) return "$totalMinutes min"
    val hours = totalMinutes / 60
    val mins = totalMinutes % 60
    return if (mins == 0) "${hours}h" else "${hours}h ${mins}m"
}
