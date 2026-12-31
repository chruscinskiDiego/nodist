package com.example.nodist.ui.onboarding

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.example.nodist.R
import com.example.nodist.ui.components.NodistIcons
import com.example.nodist.ui.theme.DarkErrorContainer
import com.example.nodist.ui.theme.DarkOnErrorContainer
import com.example.nodist.ui.theme.DarkOnPrimaryContainer
import com.example.nodist.ui.theme.DarkOnSurface
import com.example.nodist.ui.theme.DarkOnSurfaceVariant
import com.example.nodist.ui.theme.DarkOutlineVariant
import com.example.nodist.ui.theme.DarkPrimaryContainer
import com.example.nodist.ui.theme.DarkSurface
import com.example.nodist.ui.theme.DarkSurfaceContainer
import com.example.nodist.ui.theme.DarkSurfaceContainerLow
import com.example.nodist.ui.theme.OnSuccessContainer
import com.example.nodist.ui.theme.PadlockRed
import com.example.nodist.ui.theme.SuccessContainer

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
        color = DarkSurface
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 24.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(24.dp)
            ) {
                // Header with Nodist Logo
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Surface(
                        modifier = Modifier.size(96.dp),
                        shape = RoundedCornerShape(24.dp),
                        color = DarkSurfaceContainerLow,
                        border = BorderStroke(1.dp, DarkOutlineVariant.copy(alpha = 0.6f))
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.nodist_logo),
                                contentDescription = "Logo Nodist",
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    }

                    Text(
                        text = "Configure a proteção do Nodist",
                        style = MaterialTheme.typography.headlineSmall,
                        color = DarkOnSurface,
                        textAlign = TextAlign.Center
                    )

                    Text(
                        text = "O Nodist funciona 100% offline e precisa de 3 permissões nativas do Android para proteger seu foco.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = DarkOnSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 8.dp)
                    )
                }

                // 3-Step Permissions Checklist
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    PermissionCard(
                        icon = NodistIcons.AccessibilityNew,
                        title = "Serviço de Acessibilidade",
                        description = "Detecta a abertura dos apps monitorados sem gastar bateria.",
                        isGranted = uiState.permissionStatus.accessibilityEnabled,
                        onGrantClick = onRequestAccessibility
                    )

                    PermissionCard(
                        icon = NodistIcons.QueryStats,
                        title = "Acesso ao Uso",
                        description = "Consulta o tempo diário gasto em cada aplicativo.",
                        isGranted = uiState.permissionStatus.usageStatsEnabled,
                        onGrantClick = onRequestUsageAccess
                    )

                    PermissionCard(
                        icon = NodistIcons.Layers,
                        title = "Sobreposição sobre outros apps",
                        description = "Exibe a tela de bloqueio imediatamente.",
                        isGranted = uiState.permissionStatus.overlayEnabled,
                        onGrantClick = onRequestOverlay
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Primary Footer Action
            Button(
                onClick = onContinueToDashboard,
                enabled = uiState.canCompleteOnboarding,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = DarkPrimaryContainer,
                    contentColor = DarkOnPrimaryContainer,
                    disabledContainerColor = DarkPrimaryContainer.copy(alpha = 0.4f),
                    disabledContentColor = DarkOnPrimaryContainer.copy(alpha = 0.4f)
                )
            ) {
                Text(
                    text = "Continuar para o Nodist",
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }
    }
}

@Composable
private fun PermissionCard(
    icon: ImageVector,
    title: String,
    description: String,
    isGranted: Boolean,
    onGrantClick: () -> Unit
) {
    val borderColor = if (isGranted) DarkOutlineVariant else PadlockRed.copy(alpha = 0.5f)
    val iconContainerColor = if (isGranted) SuccessContainer else DarkErrorContainer
    val iconContentColor = if (isGranted) OnSuccessContainer else DarkOnErrorContainer
    val badgeText = if (isGranted) "Concedida" else "Pendente"

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = DarkSurfaceContainer,
        border = BorderStroke(1.dp, borderColor)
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
                verticalAlignment = Alignment.Top
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(iconContainerColor),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = iconContentColor,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleMedium,
                            color = DarkOnSurface
                        )
                        Text(
                            text = description,
                            style = MaterialTheme.typography.bodyMedium,
                            color = DarkOnSurfaceVariant
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .padding(start = 10.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(iconContainerColor)
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = badgeText,
                        style = MaterialTheme.typography.labelMedium,
                        color = iconContentColor
                    )
                }
            }

            if (!isGranted) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    Button(
                        onClick = onGrantClick,
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = DarkPrimaryContainer,
                            contentColor = DarkOnPrimaryContainer
                        )
                    ) {
                        Text(
                            text = "Ativar",
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            }
        }
    }
}
