package com.example.nodist.ui.block

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.nodist.R
import com.example.nodist.domain.model.BlockReason
import com.example.nodist.ui.components.NodistIcons
import com.example.nodist.ui.theme.DarkErrorContainer
import com.example.nodist.ui.theme.DarkOnErrorContainer
import com.example.nodist.ui.theme.DarkOnPrimaryContainer
import com.example.nodist.ui.theme.DarkOnSurface
import com.example.nodist.ui.theme.DarkOnSurfaceVariant
import com.example.nodist.ui.theme.DarkOutlineVariant
import com.example.nodist.ui.theme.DarkPrimaryContainer
import com.example.nodist.ui.theme.DarkSurfaceContainerLow
import com.example.nodist.ui.theme.DarkSurfaceContainerLowest
import com.example.nodist.ui.theme.PadlockRed

@Composable
fun BlockScreen(
    args: BlockScreenArgs?,
    onReturnHome: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxSize(),
        color = DarkSurfaceContainerLowest
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp, vertical = 32.dp),
            verticalArrangement = Arrangement.SpaceBetween,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(modifier = Modifier.height(16.dp))

            // Central Block Composition (Low-Stimulus)
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(24.dp)
            ) {
                Surface(
                    modifier = Modifier.size(144.dp),
                    shape = RoundedCornerShape(24.dp),
                    color = DarkSurfaceContainerLow,
                    border = BorderStroke(1.dp, DarkOutlineVariant.copy(alpha = 0.6f))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(12.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.nodist_logo),
                            contentDescription = "Logo Nodist",
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Acesso bloqueado pelo Nodist",
                        style = MaterialTheme.typography.headlineMedium,
                        color = DarkOnSurface,
                        textAlign = TextAlign.Center
                    )

                    Text(
                        text = args?.appName.orEmpty().ifBlank { "Aplicativo monitorado" },
                        style = MaterialTheme.typography.titleMedium,
                        color = DarkOnSurfaceVariant,
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(4.dp))

                    // Objective Reason Pill
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = DarkErrorContainer,
                        border = BorderStroke(1.dp, PadlockRed.copy(alpha = 0.4f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = NodistIcons.Lock,
                                contentDescription = null,
                                tint = DarkOnErrorContainer,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = formatBlockReason(args),
                                style = MaterialTheme.typography.labelLarge,
                                color = DarkOnErrorContainer
                            )
                        }
                    }
                }
            }

            // Single Prominent Action at Bottom
            Button(
                onClick = onReturnHome,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = DarkPrimaryContainer,
                    contentColor = DarkOnPrimaryContainer
                )
            ) {
                Text(
                    text = "Voltar para o início",
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }
    }
}

private fun formatBlockReason(args: BlockScreenArgs?): String {
    if (args == null) return "Acesso bloqueado pelo Nodist"
    return when (args.reason) {
        BlockReason.DAILY_LIMIT -> {
            val limit = args.dailyLimitMinutes
            if (limit != null) "Limite diário de $limit min atingido" else "Limite diário atingido"
        }

        BlockReason.SCHEDULE -> {
            val until = args.blockedUntilMinuteOfDay
            if (until != null) {
                val hour = (until / 60).toString().padStart(2, '0')
                val minute = (until % 60).toString().padStart(2, '0')
                "Bloqueado até $hour:$minute"
            } else {
                "Bloqueado neste horário"
            }
        }
    }
}
