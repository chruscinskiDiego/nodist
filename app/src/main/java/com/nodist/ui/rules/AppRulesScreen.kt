package com.nodist.ui.rules

import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.nodist.R
import com.nodist.domain.evaluator.RuleValidator
import com.nodist.domain.model.BlockSchedule
import com.nodist.domain.model.WeekdayMask
import com.nodist.ui.components.AppIcon
import com.nodist.ui.components.NodistIcons
import com.nodist.ui.components.NodistSwitch
import com.nodist.ui.components.StatusBadge
import com.nodist.ui.components.StatusBadgeTone
import com.nodist.ui.theme.NodistBackground
import com.nodist.ui.theme.NodistNavyAccent
import com.nodist.ui.theme.NodistNavyDeep
import com.nodist.ui.theme.NodistNavyOnContainer
import com.nodist.ui.theme.NodistOutline
import com.nodist.ui.theme.NodistRedText
import com.nodist.ui.theme.NodistShapes
import com.nodist.ui.theme.NodistSilver
import com.nodist.ui.theme.NodistSpacing
import com.nodist.ui.theme.NodistSurface
import com.nodist.ui.theme.NodistSurfaceVariant
import com.nodist.ui.theme.NodistTextPrimary
import com.nodist.ui.theme.NodistTheme
import com.nodist.ui.util.TimeFormatters
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AppRulesScreen(
    uiState: AppRulesUiState,
    onBackClick: () -> Unit,
    onLimitToggleChanged: (Boolean) -> Unit,
    onDraftDailyLimitChanged: (Int) -> Unit,
    onSaveDailyLimit: () -> Unit,
    onDiscardLimitChanges: () -> Unit,
    onOpenNewSchedule: () -> Unit,
    onOpenEditSchedule: (BlockSchedule) -> Unit,
    onDismissScheduleEditor: () -> Unit,
    onEditorStartMinuteChanged: (Int) -> Unit,
    onEditorEndMinuteChanged: (Int) -> Unit,
    onEditorToggleDayBit: (Int) -> Unit,
    onEditorSelectDaysPreset: (Int) -> Unit,
    onSaveSchedule: () -> Unit,
    onToggleSchedule: (scheduleId: Long, enabled: Boolean) -> Unit,
    onDeleteSchedule: (scheduleId: Long) -> Unit,
    onDeactivateMonitoring: () -> Unit,
    onDeleteAppAndHistory: () -> Unit,
    onConsumeUserMessage: () -> Unit,
    modifier: Modifier = Modifier
) {
    var overflowExpanded by remember { mutableStateOf(false) }
    var showDiscardDialog by remember { mutableStateOf(false) }
    var showRemoveAppDialog by remember { mutableStateOf(false) }
    var showCustomLimitDialog by remember { mutableStateOf(false) }
    var pendingDeleteSchedule by remember { mutableStateOf<BlockSchedule?>(null) }

    val snackbarHostState = remember { SnackbarHostState() }
    val resolvedMessage = uiState.userMessage?.let { message ->
        stringResource(
            when (message) {
                AppRulesMessage.LIMIT_SAVED -> R.string.rules_snackbar_limit_saved
                AppRulesMessage.INVALID_DAILY_LIMIT -> R.string.rules_snackbar_invalid_limit
                AppRulesMessage.SCHEDULE_SAVED -> R.string.rules_snackbar_schedule_saved
                AppRulesMessage.SCHEDULE_DELETED -> R.string.rules_snackbar_schedule_deleted
            }
        )
    }

    LaunchedEffect(uiState.userMessage) {
        if (resolvedMessage != null) {
            snackbarHostState.showSnackbar(resolvedMessage)
            onConsumeUserMessage()
        }
    }

    val attemptNavigateBack = {
        if (uiState.hasUnsavedLimitChanges) {
            showDiscardDialog = true
        } else {
            onBackClick()
        }
    }

    BackHandler(enabled = uiState.hasUnsavedLimitChanges) {
        showDiscardDialog = true
    }

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding(),
        containerColor = NodistBackground,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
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
                            horizontalArrangement = Arrangement.spacedBy(NodistSpacing.sm)
                        ) {
                            IconButton(
                                onClick = attemptNavigateBack,
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(
                                    imageVector = NodistIcons.ArrowBack,
                                    contentDescription = stringResource(R.string.cd_back),
                                    tint = NodistTextPrimary
                                )
                            }
                            AppIcon(
                                packageName = uiState.packageName,
                                contentDescription = uiState.appName.ifBlank { uiState.packageName },
                                size = 28.dp,
                                cornerRadius = 8.dp
                            )
                            Text(
                                text = uiState.appName.ifBlank { uiState.packageName },
                                style = MaterialTheme.typography.titleLarge,
                                color = NodistTextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            TextButton(
                                onClick = onSaveDailyLimit,
                                enabled = uiState.hasUnsavedLimitChanges,
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Text(
                                    text = stringResource(R.string.action_save),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (uiState.hasUnsavedLimitChanges) {
                                        NodistNavyAccent
                                    } else {
                                        NodistSilver.copy(alpha = 0.45f)
                                    }
                                )
                            }

                            Box {
                                IconButton(
                                    onClick = { overflowExpanded = true },
                                    modifier = Modifier.size(48.dp)
                                ) {
                                    Icon(
                                        imageVector = NodistIcons.MoreVert,
                                        contentDescription = stringResource(R.string.rules_menu_more_cd),
                                        tint = NodistTextPrimary
                                    )
                                }
                                DropdownMenu(
                                    expanded = overflowExpanded,
                                    onDismissRequest = { overflowExpanded = false },
                                    containerColor = NodistSurfaceVariant
                                ) {
                                    DropdownMenuItem(
                                        text = {
                                            Text(
                                                text = stringResource(R.string.rules_menu_deactivate),
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = NodistTextPrimary
                                            )
                                        },
                                        onClick = {
                                            overflowExpanded = false
                                            onDeactivateMonitoring()
                                        }
                                    )
                                    DropdownMenuItem(
                                        text = {
                                            Text(
                                                text = stringResource(R.string.rules_menu_remove_all),
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = NodistRedText
                                            )
                                        },
                                        onClick = {
                                            overflowExpanded = false
                                            showRemoveAppDialog = true
                                        }
                                    )
                                }
                            }
                        }
                    }
                    HorizontalDivider(color = NodistOutline.copy(alpha = 0.6f))
                }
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
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = NodistSpacing.md, vertical = NodistSpacing.md),
                verticalArrangement = Arrangement.spacedBy(NodistSpacing.lg)
            ) {
                // Seção 1 — Limite Diário
                DailyLimitCard(
                    usedMinutesToday = uiState.usedMinutesToday,
                    isLimitEnabled = uiState.isLimitEnabled,
                    draftDailyLimitMinutes = uiState.draftDailyLimitMinutes,
                    willBlockImmediatelyOnSave = uiState.willBlockImmediatelyOnSave,
                    onLimitToggleChanged = onLimitToggleChanged,
                    onSelectMinutes = onDraftDailyLimitChanged,
                    onOpenCustomDialog = { showCustomLimitDialog = true }
                )

                // Seção 2 — Intervalos de Bloqueio
                Column(verticalArrangement = Arrangement.spacedBy(NodistSpacing.cardGap)) {
                    Column(verticalArrangement = Arrangement.spacedBy(NodistSpacing.xs)) {
                        Text(
                            text = stringResource(R.string.rules_schedules_title),
                            style = MaterialTheme.typography.titleMedium,
                            color = NodistTextPrimary
                        )
                        Text(
                            text = stringResource(R.string.rules_schedules_or_legend),
                            style = MaterialTheme.typography.bodyMedium,
                            color = NodistSilver
                        )
                    }

                    if (uiState.schedules.isEmpty()) {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = NodistShapes.large,
                            color = NodistSurface,
                            border = BorderStroke(1.dp, NodistOutline)
                        ) {
                            Text(
                                text = stringResource(R.string.rules_schedules_empty),
                                style = MaterialTheme.typography.bodyMedium,
                                color = NodistSilver,
                                modifier = Modifier.padding(NodistSpacing.md)
                            )
                        }
                    } else {
                        uiState.schedules.forEach { schedule ->
                            ScheduleCard(
                                schedule = schedule,
                                onClick = { onOpenEditSchedule(schedule) },
                                onToggle = { enabled -> onToggleSchedule(schedule.id, enabled) },
                                onDeleteClick = { pendingDeleteSchedule = schedule }
                            )
                        }
                    }

                    OutlinedButton(
                        onClick = onOpenNewSchedule,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp),
                        shape = NodistShapes.medium,
                        border = BorderStroke(1.dp, NodistOutline)
                    ) {
                        Text(
                            text = stringResource(R.string.rules_schedules_add),
                            style = MaterialTheme.typography.labelLarge,
                            color = NodistNavyAccent
                        )
                    }
                }
            }
        }
    }

    if (uiState.editorState.isOpen) {
        ScheduleEditorSheet(
            editorState = uiState.editorState,
            onStartMinuteChanged = onEditorStartMinuteChanged,
            onEndMinuteChanged = onEditorEndMinuteChanged,
            onToggleDayBit = onEditorToggleDayBit,
            onSelectDaysPreset = onEditorSelectDaysPreset,
            onDismiss = onDismissScheduleEditor,
            onSave = onSaveSchedule
        )
    }

    if (showCustomLimitDialog) {
        CustomDailyLimitDialog(
            initialMinutes = uiState.draftDailyLimitMinutes,
            onDismiss = { showCustomLimitDialog = false },
            onApply = { customMinutes ->
                onDraftDailyLimitChanged(customMinutes)
                showCustomLimitDialog = false
            }
        )
    }

    if (showDiscardDialog) {
        AlertDialog(
            onDismissRequest = { showDiscardDialog = false },
            containerColor = NodistSurface,
            titleContentColor = NodistTextPrimary,
            textContentColor = NodistSilver,
            title = {
                Text(
                    text = stringResource(R.string.rules_discard_dialog_title),
                    style = MaterialTheme.typography.titleLarge
                )
            },
            text = {
                Text(
                    text = stringResource(R.string.rules_discard_dialog_body),
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            dismissButton = {
                TextButton(onClick = { showDiscardDialog = false }) {
                    Text(
                        text = stringResource(R.string.rules_discard_continue),
                        color = NodistNavyAccent
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDiscardDialog = false
                        onDiscardLimitChanges()
                        onBackClick()
                    }
                ) {
                    Text(
                        text = stringResource(R.string.rules_discard_confirm),
                        color = NodistRedText
                    )
                }
            }
        )
    }

    if (showRemoveAppDialog) {
        AlertDialog(
            onDismissRequest = { showRemoveAppDialog = false },
            containerColor = NodistSurface,
            titleContentColor = NodistTextPrimary,
            textContentColor = NodistSilver,
            title = {
                Text(
                    text = stringResource(R.string.rules_remove_dialog_title),
                    style = MaterialTheme.typography.titleLarge
                )
            },
            text = {
                Text(
                    text = stringResource(
                        R.string.rules_remove_dialog_body,
                        uiState.appName.ifBlank { uiState.packageName }
                    ),
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            dismissButton = {
                TextButton(onClick = { showRemoveAppDialog = false }) {
                    Text(
                        text = stringResource(R.string.action_cancel),
                        color = NodistSilver
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showRemoveAppDialog = false
                        onDeleteAppAndHistory()
                    }
                ) {
                    Text(
                        text = stringResource(R.string.rules_remove_confirm),
                        color = NodistRedText
                    )
                }
            }
        )
    }

    val scheduleToDelete = pendingDeleteSchedule
    if (scheduleToDelete != null) {
        val rangeText = "${TimeFormatters.formatMinuteOfDay(scheduleToDelete.startMinuteOfDay)} – " +
            TimeFormatters.formatMinuteOfDay(scheduleToDelete.endMinuteOfDay)
        AlertDialog(
            onDismissRequest = { pendingDeleteSchedule = null },
            containerColor = NodistSurface,
            titleContentColor = NodistTextPrimary,
            textContentColor = NodistSilver,
            title = {
                Text(
                    text = stringResource(R.string.rules_schedule_delete_dialog_title),
                    style = MaterialTheme.typography.titleLarge
                )
            },
            text = {
                Text(
                    text = stringResource(R.string.rules_schedule_delete_dialog_body, rangeText),
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteSchedule = null }) {
                    Text(
                        text = stringResource(R.string.action_cancel),
                        color = NodistSilver
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteSchedule(scheduleToDelete.id)
                        pendingDeleteSchedule = null
                    }
                ) {
                    Text(
                        text = stringResource(R.string.rules_schedule_delete_confirm),
                        color = NodistRedText
                    )
                }
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DailyLimitCard(
    usedMinutesToday: Int,
    isLimitEnabled: Boolean,
    draftDailyLimitMinutes: Int,
    willBlockImmediatelyOnSave: Boolean,
    onLimitToggleChanged: (Boolean) -> Unit,
    onSelectMinutes: (Int) -> Unit,
    onOpenCustomDialog: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .animateContentSize(),
        shape = NodistShapes.large,
        color = NodistSurface,
        border = BorderStroke(1.dp, NodistOutline)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(NodistSpacing.md),
            verticalArrangement = Arrangement.spacedBy(NodistSpacing.md)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = NodistSpacing.cardGap),
                    verticalArrangement = Arrangement.spacedBy(NodistSpacing.xs)
                ) {
                    Text(
                        text = stringResource(R.string.rules_daily_limit_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = NodistTextPrimary
                    )
                    Text(
                        text = stringResource(
                            R.string.rules_usage_today_subtitle,
                            TimeFormatters.formatMinutesDuration(usedMinutesToday)
                        ),
                        style = MaterialTheme.typography.bodyMedium,
                        color = NodistSilver
                    )
                }

                NodistSwitch(
                    checked = isLimitEnabled,
                    onCheckedChange = onLimitToggleChanged
                )
            }

            if (isLimitEnabled) {
                val isCustomValue = draftDailyLimitMinutes !in AppRulesViewModel.DAILY_LIMIT_PRESETS
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(NodistSpacing.sm),
                    verticalArrangement = Arrangement.spacedBy(NodistSpacing.sm)
                ) {
                    val presetChips = listOf(
                        15 to R.string.rules_chip_15m,
                        30 to R.string.rules_chip_30m,
                        45 to R.string.rules_chip_45m,
                        60 to R.string.rules_chip_1h
                    )
                    presetChips.forEach { (minutes, labelRes) ->
                        LimitFilterChip(
                            label = stringResource(labelRes),
                            selected = draftDailyLimitMinutes == minutes,
                            onClick = { onSelectMinutes(minutes) }
                        )
                    }
                    LimitFilterChip(
                        label = stringResource(R.string.rules_chip_custom),
                        selected = isCustomValue,
                        onClick = onOpenCustomDialog
                    )
                }

                Column(verticalArrangement = Arrangement.spacedBy(NodistSpacing.xs)) {
                    Text(
                        text = stringResource(
                            R.string.rules_limit_per_day_format,
                            TimeFormatters.formatMinutesDuration(draftDailyLimitMinutes)
                        ),
                        style = MaterialTheme.typography.titleMedium,
                        color = NodistTextPrimary
                    )

                    Slider(
                        value = draftDailyLimitMinutes.coerceIn(5, 240).toFloat(),
                        onValueChange = { raw ->
                            val snapped = ((raw / 5f).roundToInt() * 5).coerceIn(5, 240)
                            onSelectMinutes(snapped)
                        },
                        valueRange = 5f..240f,
                        steps = 46,
                        colors = SliderDefaults.colors(
                            thumbColor = NodistNavyAccent,
                            activeTrackColor = NodistNavyAccent,
                            inactiveTrackColor = NodistSurfaceVariant
                        )
                    )
                }

                if (willBlockImmediatelyOnSave) {
                    Text(
                        text = stringResource(R.string.rules_limit_already_reached_warning),
                        style = MaterialTheme.typography.bodyMedium,
                        color = NodistRedText
                    )
                }
            }
        }
    }
}

@Composable
private fun LimitFilterChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium
            )
        },
        colors = FilterChipDefaults.filterChipColors(
            containerColor = NodistSurfaceVariant,
            labelColor = NodistSilver,
            selectedContainerColor = NodistNavyDeep,
            selectedLabelColor = NodistNavyOnContainer
        ),
        border = FilterChipDefaults.filterChipBorder(
            enabled = true,
            selected = selected,
            borderColor = NodistOutline,
            selectedBorderColor = NodistNavyAccent
        )
    )
}

@Composable
private fun ScheduleCard(
    schedule: BlockSchedule,
    onClick: () -> Unit,
    onToggle: (Boolean) -> Unit,
    onDeleteClick: () -> Unit
) {
    val crossesMidnight = schedule.startMinuteOfDay > schedule.endMinuteOfDay
    val rangeText = "${TimeFormatters.formatMinuteOfDay(schedule.startMinuteOfDay)} – " +
        TimeFormatters.formatMinuteOfDay(schedule.endMinuteOfDay)

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = NodistShapes.large,
        color = NodistSurface,
        border = BorderStroke(1.dp, NodistOutline)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = NodistSpacing.md, vertical = NodistSpacing.cardGap),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(end = NodistSpacing.sm),
                verticalArrangement = Arrangement.spacedBy(NodistSpacing.xs)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(NodistSpacing.sm)
                ) {
                    Text(
                        text = rangeText,
                        style = MaterialTheme.typography.titleMedium,
                        color = NodistTextPrimary
                    )
                    if (crossesMidnight) {
                        StatusBadge(
                            text = stringResource(R.string.rules_schedule_next_day_badge),
                            tone = StatusBadgeTone.NEUTRAL
                        )
                    }
                }
                Text(
                    text = TimeFormatters.formatDaysMask(schedule.daysOfWeek.bits),
                    style = MaterialTheme.typography.bodyMedium,
                    color = NodistSilver
                )
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                NodistSwitch(
                    checked = schedule.isEnabled,
                    onCheckedChange = onToggle
                )
                IconButton(
                    onClick = onDeleteClick,
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(
                        imageVector = NodistIcons.Delete,
                        contentDescription = stringResource(R.string.rules_schedule_delete_cd),
                        tint = NodistRedText,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun CustomDailyLimitDialog(
    initialMinutes: Int,
    onDismiss: () -> Unit,
    onApply: (Int) -> Unit
) {
    var inputText by remember(initialMinutes) { mutableStateOf(initialMinutes.toString()) }
    var showError by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.imePadding(),
        containerColor = NodistSurface,
        titleContentColor = NodistTextPrimary,
        textContentColor = NodistSilver,
        title = {
            Text(
                text = stringResource(R.string.rules_custom_dialog_title),
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(NodistSpacing.sm)) {
                OutlinedTextField(
                    value = inputText,
                    onValueChange = { raw ->
                        inputText = raw.filter { it.isDigit() }.take(4)
                        showError = false
                    },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    placeholder = {
                        Text(
                            text = stringResource(R.string.rules_custom_dialog_hint),
                            color = NodistSilver
                        )
                    },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    shape = NodistShapes.medium,
                    textStyle = MaterialTheme.typography.bodyMedium.copy(color = NodistTextPrimary),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = NodistSurfaceVariant,
                        unfocusedContainerColor = NodistSurfaceVariant,
                        focusedBorderColor = NodistNavyAccent,
                        unfocusedBorderColor = NodistOutline,
                        cursorColor = NodistNavyAccent
                    )
                )
                if (showError) {
                    Text(
                        text = stringResource(R.string.rules_custom_dialog_error),
                        style = MaterialTheme.typography.labelMedium,
                        color = NodistRedText
                    )
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(
                    text = stringResource(R.string.action_cancel),
                    color = NodistSilver
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val parsed = inputText.toIntOrNull()
                    if (parsed != null &&
                        parsed in RuleValidator.MIN_DAILY_LIMIT_MINUTES..RuleValidator.MAX_DAILY_LIMIT_MINUTES
                    ) {
                        onApply(parsed)
                    } else {
                        showError = true
                    }
                }
            ) {
                Text(
                    text = stringResource(R.string.rules_custom_dialog_apply),
                    color = NodistNavyAccent
                )
            }
        }
    )
}

@Preview(showBackground = true, backgroundColor = 0xFF121214)
@Composable
private fun AppRulesScreenPreview() {
    NodistTheme {
        AppRulesScreen(
            uiState = AppRulesUiState(
                isLoading = false,
                packageName = "com.instagram.android",
                appName = "Instagram",
                usedMinutesToday = 35,
                isLimitEnabled = true,
                draftDailyLimitMinutes = 30,
                persistedDailyLimitMinutes = 45,
                schedules = listOf(
                    BlockSchedule(
                        id = 1L,
                        startMinuteOfDay = 480,
                        endMinuteOfDay = 1080,
                        daysOfWeek = WeekdayMask(WeekdayMask.WEEKDAYS),
                        isEnabled = true
                    ),
                    BlockSchedule(
                        id = 2L,
                        startMinuteOfDay = 1320,
                        endMinuteOfDay = 420,
                        daysOfWeek = WeekdayMask(WeekdayMask.ALL_DAYS),
                        isEnabled = true
                    )
                )
            ),
            onBackClick = {},
            onLimitToggleChanged = {},
            onDraftDailyLimitChanged = {},
            onSaveDailyLimit = {},
            onDiscardLimitChanges = {},
            onOpenNewSchedule = {},
            onOpenEditSchedule = {},
            onDismissScheduleEditor = {},
            onEditorStartMinuteChanged = {},
            onEditorEndMinuteChanged = {},
            onEditorToggleDayBit = {},
            onEditorSelectDaysPreset = {},
            onSaveSchedule = {},
            onToggleSchedule = { _, _ -> },
            onDeleteSchedule = {},
            onDeactivateMonitoring = {},
            onDeleteAppAndHistory = {},
            onConsumeUserMessage = {}
        )
    }
}
