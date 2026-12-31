package com.nodist.ui.onboarding

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.nodist.R
import com.nodist.ui.components.NodistIcons
import com.nodist.ui.components.StatusBadge
import com.nodist.ui.components.StatusBadgeTone
import com.nodist.ui.theme.NodistBackground
import com.nodist.ui.theme.NodistNavyDeep
import com.nodist.ui.theme.NodistNavyOnContainer
import com.nodist.ui.theme.NodistOutline
import com.nodist.ui.theme.NodistRedContainer
import com.nodist.ui.theme.NodistRedLock
import com.nodist.ui.theme.NodistRedText
import com.nodist.ui.theme.NodistShapes
import com.nodist.ui.theme.NodistSilver
import com.nodist.ui.theme.NodistSpacing
import com.nodist.ui.theme.NodistSurface
import com.nodist.ui.theme.NodistTextPrimary
import com.nodist.ui.theme.NodistTheme

@Composable
fun OnboardingScreen(
    uiState: OnboardingUiState,
    onRefreshPermissions: () -> Unit,
    onRequestAccessibility: () -> Unit,
    onRequestUsageAccess: () -> Unit,
    onRequestOverlay: () -> Unit,
    onContinueToDashboard: () -> Unit,
    modifier: Modifier = Modifier
) {
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        onRefreshPermissions()
    }

    Surface(
        modifier = modifier.fillMaxSize(),
        color = NodistBackground
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = NodistSpacing.md, vertical = NodistSpacing.lg),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(NodistSpacing.lg)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = NodistSpacing.sm),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(NodistSpacing.cardGap)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.nodist_logo),
                        contentDescription = stringResource(R.string.cd_nodist_logo),
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.size(88.dp)
                    )

                    Text(
                        text = stringResource(R.string.onboarding_title),
                        style = MaterialTheme.typography.headlineSmall,
                        color = NodistTextPrimary,
                        textAlign = TextAlign.Center
                    )

                    Text(
                        text = stringResource(R.string.onboarding_subtitle),
                        style = MaterialTheme.typography.bodyMedium,
                        color = NodistSilver,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = NodistSpacing.sm)
                    )
                }

                Column(verticalArrangement = Arrangement.spacedBy(NodistSpacing.cardGap)) {
                    PermissionChecklistCard(
                        icon = NodistIcons.AccessibilityNew,
                        title = stringResource(R.string.onboarding_perm_accessibility_title),
                        description = stringResource(R.string.onboarding_perm_accessibility_desc),
                        isGranted = uiState.accessibilityGranted,
                        hint = if (uiState.showRestrictedSettingsHint) {
                            stringResource(R.string.onboarding_perm_accessibility_restricted_hint)
                        } else {
                            null
                        },
                        onEnableClick = onRequestAccessibility
                    )

                    PermissionChecklistCard(
                        icon = NodistIcons.QueryStats,
                        title = stringResource(R.string.onboarding_perm_usage_title),
                        description = stringResource(R.string.onboarding_perm_usage_desc),
                        isGranted = uiState.usageStatsGranted,
                        hint = null,
                        onEnableClick = onRequestUsageAccess
                    )

                    PermissionChecklistCard(
                        icon = NodistIcons.Layers,
                        title = stringResource(R.string.onboarding_perm_overlay_title),
                        description = stringResource(R.string.onboarding_perm_overlay_desc),
                        isGranted = uiState.overlayGranted,
                        hint = null,
                        onEnableClick = onRequestOverlay
                    )
                }
            }

            Spacer(modifier = Modifier.height(NodistSpacing.md))

            Button(
                onClick = onContinueToDashboard,
                enabled = uiState.allGranted,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 52.dp),
                shape = NodistShapes.medium,
                colors = ButtonDefaults.buttonColors(
                    containerColor = NodistNavyDeep,
                    contentColor = NodistTextPrimary,
                    disabledContainerColor = NodistNavyDeep.copy(alpha = 0.4f),
                    disabledContentColor = NodistTextPrimary.copy(alpha = 0.45f)
                )
            ) {
                Text(
                    text = stringResource(R.string.onboarding_action_continue),
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }
    }
}

@Composable
private fun PermissionChecklistCard(
    icon: ImageVector,
    title: String,
    description: String,
    isGranted: Boolean,
    hint: String?,
    onEnableClick: () -> Unit
) {
    val borderColor = if (isGranted) NodistOutline else NodistRedLock.copy(alpha = 0.5f)
    val iconContainer = if (isGranted) NodistNavyDeep else NodistRedContainer
    val iconTint = if (isGranted) NodistNavyOnContainer else NodistRedText

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .then(
                if (!isGranted) {
                    Modifier.clickable(onClick = onEnableClick)
                } else {
                    Modifier
                }
            ),
        shape = NodistShapes.large,
        color = NodistSurface,
        border = BorderStroke(1.dp, borderColor)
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
                verticalAlignment = Alignment.Top
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = NodistSpacing.sm),
                    horizontalArrangement = Arrangement.spacedBy(NodistSpacing.cardGap),
                    verticalAlignment = Alignment.Top
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(NodistShapes.medium)
                            .background(iconContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = iconTint,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(NodistSpacing.xs)
                    ) {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleMedium,
                            color = NodistTextPrimary
                        )
                        Text(
                            text = description,
                            style = MaterialTheme.typography.bodyMedium,
                            color = NodistSilver
                        )
                    }
                }

                if (isGranted) {
                    StatusBadge(
                        text = stringResource(R.string.onboarding_badge_granted),
                        tone = StatusBadgeTone.ACTIVE_NAVY,
                        leadingIcon = NodistIcons.Check
                    )
                } else {
                    StatusBadge(
                        text = stringResource(R.string.onboarding_badge_pending),
                        tone = StatusBadgeTone.ALERT_RED
                    )
                }
            }

            if (hint != null) {
                Text(
                    text = hint,
                    style = MaterialTheme.typography.labelSmall,
                    color = NodistSilver
                )
            }

            if (!isGranted) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    Button(
                        onClick = onEnableClick,
                        modifier = Modifier.heightIn(min = 48.dp),
                        shape = NodistShapes.medium,
                        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 10.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = NodistNavyDeep,
                            contentColor = NodistTextPrimary
                        )
                    ) {
                        Text(
                            text = stringResource(R.string.onboarding_action_enable),
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            }
        }
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF121214)
@Composable
private fun OnboardingAllPendingPreview() {
    NodistTheme {
        OnboardingScreen(
            uiState = OnboardingUiState(),
            onRefreshPermissions = {},
            onRequestAccessibility = {},
            onRequestUsageAccess = {},
            onRequestOverlay = {},
            onContinueToDashboard = {}
        )
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF121214)
@Composable
private fun OnboardingPartiallyGrantedPreview() {
    NodistTheme {
        OnboardingScreen(
            uiState = OnboardingUiState(
                accessibilityGranted = false,
                usageStatsGranted = true,
                overlayGranted = true,
                accessibilityOpenAttempts = 2
            ),
            onRefreshPermissions = {},
            onRequestAccessibility = {},
            onRequestUsageAccess = {},
            onRequestOverlay = {},
            onContinueToDashboard = {}
        )
    }
}
