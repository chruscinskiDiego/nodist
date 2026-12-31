package com.example.nodist.ui.appselection

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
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
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.nodist.ui.components.InstalledAppIcon
import com.example.nodist.ui.components.NodistIcons
import com.example.nodist.ui.components.NodistSwitch
import com.example.nodist.ui.theme.DarkOnSurface
import com.example.nodist.ui.theme.DarkOnSurfaceVariant
import com.example.nodist.ui.theme.DarkOutlineVariant
import com.example.nodist.ui.theme.DarkPrimary
import com.example.nodist.ui.theme.DarkSurface
import com.example.nodist.ui.theme.DarkSurfaceContainerHigh
import com.example.nodist.ui.theme.DarkSurfaceContainerLow

@Composable
fun AppSelectionScreen(
    uiState: AppSelectionUiState,
    onBackClick: () -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onToggleAppMonitoring: (packageName: String, appName: String, enabled: Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxSize(),
        color = DarkSurface
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            // TopAppBar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                IconButton(onClick = onBackClick) {
                    Icon(
                        imageVector = NodistIcons.ArrowBack,
                        contentDescription = "Voltar",
                        tint = DarkOnSurface
                    )
                }
                Text(
                    text = "Selecionar aplicativos",
                    style = MaterialTheme.typography.titleLarge,
                    color = DarkOnSurface
                )
            }
            HorizontalDivider(color = DarkOutlineVariant.copy(alpha = 0.4f))

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Search Bar
                OutlinedTextField(
                    value = uiState.searchQuery,
                    onValueChange = onSearchQueryChange,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 16.dp),
                    singleLine = true,
                    shape = RoundedCornerShape(999.dp),
                    placeholder = {
                        Text(
                            text = "Buscar aplicativo...",
                            style = MaterialTheme.typography.bodyMedium,
                            color = DarkOnSurfaceVariant
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = NodistIcons.Search,
                            contentDescription = null,
                            tint = DarkOnSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                    },
                    trailingIcon = {
                        if (uiState.searchQuery.isNotEmpty()) {
                            IconButton(onClick = { onSearchQueryChange("") }) {
                                Icon(
                                    imageVector = NodistIcons.Close,
                                    contentDescription = "Limpar busca",
                                    tint = DarkOnSurfaceVariant,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    },
                    textStyle = MaterialTheme.typography.bodyMedium.copy(color = DarkOnSurface),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = DarkSurfaceContainerHigh,
                        unfocusedContainerColor = DarkSurfaceContainerHigh,
                        focusedBorderColor = DarkPrimary,
                        unfocusedBorderColor = DarkOutlineVariant,
                        cursorColor = DarkPrimary
                    )
                )

                when {
                    uiState.isLoading -> {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(color = DarkPrimary)
                        }
                    }

                    uiState.apps.isEmpty() -> {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "Nenhum aplicativo encontrado.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = DarkOnSurfaceVariant
                            )
                        }
                    }

                    else -> {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(bottom = 24.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(
                                items = uiState.apps,
                                key = { it.packageName }
                            ) { app ->
                                SelectableAppRow(
                                    item = app,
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
    onToggle: (Boolean) -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = DarkSurfaceContainerLow,
        border = BorderStroke(1.dp, DarkOutlineVariant.copy(alpha = 0.6f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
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
                    Text(
                        text = if (item.isMonitored) "Monitorado" else "Não monitorado",
                        style = MaterialTheme.typography.bodyMedium,
                        color = DarkOnSurfaceVariant
                    )
                }
            }

            NodistSwitch(
                checked = item.isMonitored,
                onCheckedChange = onToggle
            )
        }
    }
}
