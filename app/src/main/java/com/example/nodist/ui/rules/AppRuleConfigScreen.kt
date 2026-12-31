package com.example.nodist.ui.rules

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.nodist.domain.RuleValidator
import com.example.nodist.domain.ValidationResult
import com.example.nodist.domain.model.ScheduleRule
import com.example.nodist.domain.model.WeekdayMask
import com.example.nodist.ui.components.InstalledAppIcon
import com.example.nodist.ui.components.NodistIcons
import com.example.nodist.ui.components.NodistSwitch
import com.example.nodist.ui.theme.DarkError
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
import com.example.nodist.ui.theme.DarkSurfaceContainerHigh
import com.example.nodist.ui.theme.DarkSurfaceContainerHighest
import com.example.nodist.ui.theme.DarkSurfaceContainerLow
import com.example.nodist.ui.theme.NodistMonoStyle
import com.example.nodist.ui.theme.NodistMonoTitleStyle
import java.time.DayOfWeek
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun AppRuleConfigScreen(
    uiState: AppRuleConfigUiState,
    onBackClick: () -> Unit,
    onSetDailyLimit: (Int?) -> Unit,
    onAddSchedule: (startMinuteOfDay: Int, endMinuteOfDay: Int, daysOfWeek: WeekdayMask) -> Unit,
    onUpdateSchedule: (ScheduleRule) -> Unit,
    onToggleSchedule: (ruleId: Long, enabled: Boolean) -> Unit,
    onDeleteSchedule: (ruleId: Long) -> Unit,
    onClearValidationError: () -> Unit,
    modifier: Modifier = Modifier
) {
    var dailyLimitEnabled by remember(uiState.packageName) {
        mutableStateOf(uiState.dailyLimitMinutes != null)
    }
    var selectedMinutes by remember(uiState.packageName) {
        mutableIntStateOf(uiState.dailyLimitMinutes ?: 30)
    }
    var isCustomSelected by remember(uiState.packageName) {
        mutableStateOf(
            uiState.dailyLimitMinutes != null &&
                uiState.dailyLimitMinutes !in AppRuleConfigViewModel.DAILY_LIMIT_PRESETS
        )
    }
    var customInputText by remember(uiState.packageName) {
        mutableStateOf((uiState.dailyLimitMinutes ?: 30).toString())
    }
    var localLimitError by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(uiState.dailyLimitMinutes) {
        val persisted = uiState.dailyLimitMinutes
        dailyLimitEnabled = persisted != null
        if (persisted != null) {
            selectedMinutes = persisted
            customInputText = persisted.toString()
            isCustomSelected = persisted !in AppRuleConfigViewModel.DAILY_LIMIT_PRESETS
        }
    }

    var showScheduleSheet by remember { mutableStateOf(false) }
    var editingSchedule by remember { mutableStateOf<ScheduleRule?>(null) }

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
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 8.dp),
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
                    InstalledAppIcon(
                        packageName = uiState.packageName,
                        appName = uiState.appName.ifBlank { uiState.packageName },
                        size = 32.dp,
                        cornerRadius = 8.dp
                    )
                    Text(
                        text = uiState.appName.ifBlank { uiState.packageName },
                        style = MaterialTheme.typography.titleLarge,
                        color = DarkOnSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Button(
                    onClick = {
                        if (!dailyLimitEnabled) {
                            localLimitError = null
                            onSetDailyLimit(null)
                            onBackClick()
                        } else {
                            val candidate = if (isCustomSelected) {
                                customInputText.trim().toIntOrNull()
                            } else {
                                selectedMinutes
                            }
                            val validation = if (candidate == null) {
                                ValidationResult.Invalid("Informe um valor numérico em minutos (1 a 1440).")
                            } else {
                                RuleValidator.validateDailyLimit(candidate)
                            }
                            when (validation) {
                                is ValidationResult.Valid -> {
                                    localLimitError = null
                                    onSetDailyLimit(candidate)
                                    onBackClick()
                                }

                                is ValidationResult.Invalid -> {
                                    localLimitError = validation.message
                                }
                            }
                        }
                    },
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = DarkPrimaryContainer,
                        contentColor = DarkOnPrimaryContainer
                    )
                ) {
                    Text(
                        text = "Salvar",
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
            HorizontalDivider(color = DarkOutlineVariant.copy(alpha = 0.4f))

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(24.dp)
            ) {
                // Section 1: Daily Limit Card
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    color = DarkSurfaceContainerLow,
                    border = BorderStroke(1.dp, DarkOutlineVariant)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(end = 12.dp)
                            ) {
                                Text(
                                    text = "Limite diário",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = DarkOnSurface
                                )
                                Text(
                                    text = "Bloqueia o app ao atingir o tempo",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = DarkOnSurfaceVariant
                                )
                            }
                            NodistSwitch(
                                checked = dailyLimitEnabled,
                                onCheckedChange = { enabled ->
                                    dailyLimitEnabled = enabled
                                    localLimitError = null
                                    if (!enabled) {
                                        onSetDailyLimit(null)
                                    } else {
                                        onSetDailyLimit(selectedMinutes)
                                    }
                                }
                            )
                        }

                        if (dailyLimitEnabled) {
                            // Preset + Custom Filter Chips
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                AppRuleConfigViewModel.DAILY_LIMIT_PRESETS.forEach { preset ->
                                    val isSelected = !isCustomSelected && selectedMinutes == preset
                                    LimitChip(
                                        label = if (preset == 60) "1h" else "$preset min",
                                        selected = isSelected,
                                        onClick = {
                                            isCustomSelected = false
                                            selectedMinutes = preset
                                            customInputText = preset.toString()
                                            localLimitError = null
                                            onSetDailyLimit(preset)
                                        }
                                    )
                                }
                                LimitChip(
                                    label = "Personalizado",
                                    selected = isCustomSelected,
                                    onClick = {
                                        isCustomSelected = true
                                        customInputText = selectedMinutes.toString()
                                    }
                                )
                            }

                            if (isCustomSelected) {
                                OutlinedTextField(
                                    value = customInputText,
                                    onValueChange = { input ->
                                        val digitsOnly = input.filter { it.isDigit() }.take(4)
                                        customInputText = digitsOnly
                                        localLimitError = null
                                        digitsOnly.toIntOrNull()?.let { parsed ->
                                            if (parsed in RuleValidator.MIN_DAILY_LIMIT_MINUTES..RuleValidator.MAX_DAILY_LIMIT_MINUTES) {
                                                selectedMinutes = parsed
                                            }
                                        }
                                    },
                                    modifier = Modifier.fillMaxWidth(),
                                    singleLine = true,
                                    label = { Text("Minutos por dia (1 a 1440)") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    shape = RoundedCornerShape(12.dp),
                                    textStyle = NodistMonoStyle.copy(color = DarkOnSurface),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedContainerColor = DarkSurfaceContainerHigh,
                                        unfocusedContainerColor = DarkSurfaceContainerHigh,
                                        focusedBorderColor = DarkPrimary,
                                        unfocusedBorderColor = DarkOutlineVariant,
                                        cursorColor = DarkPrimary
                                    )
                                )
                            }

                            // Slider synced with readout (5..120 min)
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Tempo máximo por dia",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = DarkOnSurfaceVariant
                                    )
                                    Text(
                                        text = formatLimitReadout(selectedMinutes),
                                        style = NodistMonoStyle,
                                        color = DarkOnSurface
                                    )
                                }

                                Slider(
                                    value = selectedMinutes.coerceIn(5, 120).toFloat(),
                                    onValueChange = { value ->
                                        val snapped = ((value / 5f).roundToInt() * 5).coerceIn(5, 120)
                                        selectedMinutes = snapped
                                        customInputText = snapped.toString()
                                        isCustomSelected = snapped !in AppRuleConfigViewModel.DAILY_LIMIT_PRESETS
                                        localLimitError = null
                                    },
                                    onValueChangeFinished = {
                                        onSetDailyLimit(selectedMinutes)
                                    },
                                    valueRange = 5f..120f,
                                    steps = 22,
                                    colors = SliderDefaults.colors(
                                        thumbColor = DarkPrimary,
                                        activeTrackColor = DarkPrimary,
                                        inactiveTrackColor = DarkSurfaceContainerHighest
                                    )
                                )
                            }
                        }

                        val displayedError = localLimitError ?: uiState.validationError
                        if (displayedError != null) {
                            Text(
                                text = displayedError,
                                style = MaterialTheme.typography.bodyMedium,
                                color = DarkError
                            )
                        }
                    }
                }

                // Section 2: Schedule Intervals
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Intervalos de bloqueio",
                            style = MaterialTheme.typography.titleMedium,
                            color = DarkOnSurface
                        )
                        val count = uiState.schedules.size
                        Text(
                            text = if (count == 1) "1 faixa" else "$count faixas",
                            style = MaterialTheme.typography.labelMedium,
                            color = DarkOnSurfaceVariant
                        )
                    }

                    uiState.schedules.forEach { schedule ->
                        ScheduleRuleCard(
                            rule = schedule,
                            onEdit = {
                                onClearValidationError()
                                editingSchedule = schedule
                                showScheduleSheet = true
                            },
                            onDelete = { onDeleteSchedule(schedule.id) },
                            onToggle = { enabled -> onToggleSchedule(schedule.id, enabled) }
                        )
                    }

                    Button(
                        onClick = {
                            onClearValidationError()
                            editingSchedule = null
                            showScheduleSheet = true
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = DarkSecondaryContainer,
                            contentColor = DarkOnSecondaryContainer
                        )
                    ) {
                        Icon(
                            imageVector = NodistIcons.Add,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.size(8.dp))
                        Text(
                            text = "Adicionar intervalo",
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            }
        }
    }

    if (showScheduleSheet) {
        ScheduleEditorBottomSheet(
            initialRule = editingSchedule,
            onDismiss = { showScheduleSheet = false },
            onConfirm = { startMin, endMin, mask ->
                val current = editingSchedule
                if (current == null) {
                    onAddSchedule(startMin, endMin, mask)
                } else {
                    onUpdateSchedule(
                        current.copy(
                            startMinuteOfDay = startMin,
                            endMinuteOfDay = endMin,
                            daysOfWeek = mask
                        )
                    )
                }
                showScheduleSheet = false
            }
        )
    }
}

@Composable
private fun LimitChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val containerColor = if (selected) DarkPrimaryContainer else DarkSurfaceContainerHigh
    val borderColor = if (selected) DarkPrimary else DarkOutlineVariant
    val textColor = if (selected) DarkOnPrimaryContainer else DarkOnSurfaceVariant

    Surface(
        modifier = Modifier.clickable(onClick = onClick),
        shape = RoundedCornerShape(8.dp),
        color = containerColor,
        border = BorderStroke(1.dp, borderColor)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (selected) {
                Icon(
                    imageVector = NodistIcons.Check,
                    contentDescription = null,
                    tint = textColor,
                    modifier = Modifier.size(16.dp)
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = textColor
            )
        }
    }
}

@Composable
private fun ScheduleRuleCard(
    rule: ScheduleRule,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onToggle: (Boolean) -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = DarkSurfaceContainer,
        border = BorderStroke(1.dp, DarkOutlineVariant)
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
                    .padding(end = 8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = "${formatMinuteOfDay(rule.startMinuteOfDay)} – ${formatMinuteOfDay(rule.endMinuteOfDay)}",
                    style = NodistMonoTitleStyle,
                    color = DarkOnSurface
                )
                Text(
                    text = formatWeekdayMask(rule.daysOfWeek),
                    style = MaterialTheme.typography.bodyMedium,
                    color = DarkOnSurfaceVariant
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                IconButton(onClick = onEdit, modifier = Modifier.size(36.dp)) {
                    Icon(
                        imageVector = NodistIcons.Edit,
                        contentDescription = "Editar intervalo",
                        tint = DarkOnSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
                IconButton(onClick = onDelete, modifier = Modifier.size(36.dp)) {
                    Icon(
                        imageVector = NodistIcons.Delete,
                        contentDescription = "Excluir intervalo",
                        tint = DarkOnSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
                NodistSwitch(
                    checked = rule.isEnabled,
                    onCheckedChange = onToggle
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ScheduleEditorBottomSheet(
    initialRule: ScheduleRule?,
    onDismiss: () -> Unit,
    onConfirm: (startMinuteOfDay: Int, endMinuteOfDay: Int, daysOfWeek: WeekdayMask) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var startMinute by remember(initialRule) {
        mutableIntStateOf(initialRule?.startMinuteOfDay ?: (9 * 60))
    }
    var endMinute by remember(initialRule) {
        mutableIntStateOf(initialRule?.endMinuteOfDay ?: (12 * 60))
    }
    var mask by remember(initialRule) {
        mutableStateOf(initialRule?.daysOfWeek ?: WeekdayMask(WeekdayMask.WEEKDAYS))
    }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var pickingStartTime by remember { mutableStateOf(false) }
    var pickingEndTime by remember { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = DarkSurfaceContainer,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (initialRule == null) "Novo intervalo" else "Editar intervalo",
                    style = MaterialTheme.typography.titleLarge,
                    color = DarkOnSurface
                )
                IconButton(onClick = onDismiss) {
                    Icon(
                        imageVector = NodistIcons.Close,
                        contentDescription = "Fechar",
                        tint = DarkOnSurfaceVariant
                    )
                }
            }

            // Start & End Time Pickers
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                TimeFieldBox(
                    label = "Início",
                    value = formatMinuteOfDay(startMinute),
                    onClick = { pickingStartTime = true },
                    modifier = Modifier.weight(1f)
                )
                TimeFieldBox(
                    label = "Término",
                    value = formatMinuteOfDay(endMinute),
                    onClick = { pickingEndTime = true },
                    modifier = Modifier.weight(1f)
                )
            }

            // Weekday circular selector (Dom..Sáb)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Dias da semana",
                    style = MaterialTheme.typography.labelMedium,
                    color = DarkOnSurfaceVariant
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    val orderedDays = listOf(
                        DayOfWeek.SUNDAY to "D",
                        DayOfWeek.MONDAY to "S",
                        DayOfWeek.TUESDAY to "T",
                        DayOfWeek.WEDNESDAY to "Q",
                        DayOfWeek.THURSDAY to "Q",
                        DayOfWeek.FRIDAY to "S",
                        DayOfWeek.SATURDAY to "S"
                    )
                    orderedDays.forEach { (day, label) ->
                        val selected = mask.contains(day)
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(
                                    if (selected) DarkPrimaryContainer else DarkSurfaceContainerHigh
                                )
                                .clickable {
                                    mask = mask.withDay(day, !selected)
                                    errorMessage = null
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (selected) DarkOnPrimaryContainer else DarkOnSurfaceVariant
                            )
                        }
                    }
                }
            }

            if (errorMessage != null) {
                Text(
                    text = errorMessage.orEmpty(),
                    style = MaterialTheme.typography.bodyMedium,
                    color = DarkError
                )
            }

            Button(
                onClick = {
                    when (val validation = RuleValidator.validateSchedule(startMinute, endMinute, mask)) {
                        is ValidationResult.Valid -> onConfirm(startMinute, endMinute, mask)
                        is ValidationResult.Invalid -> errorMessage = validation.message
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = DarkPrimaryContainer,
                    contentColor = DarkOnPrimaryContainer
                )
            ) {
                Text(
                    text = "Confirmar intervalo",
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }
    }

    if (pickingStartTime) {
        NodistTimePickerDialog(
            title = "Hora de início",
            initialMinuteOfDay = startMinute,
            onDismiss = { pickingStartTime = false },
            onConfirm = { picked ->
                startMinute = picked
                errorMessage = null
                pickingStartTime = false
            }
        )
    }

    if (pickingEndTime) {
        NodistTimePickerDialog(
            title = "Hora de término",
            initialMinuteOfDay = endMinute,
            onDismiss = { pickingEndTime = false },
            onConfirm = { picked ->
                endMinute = picked
                errorMessage = null
                pickingEndTime = false
            }
        )
    }
}

@Composable
private fun TimeFieldBox(
    label: String,
    value: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = DarkOnSurfaceVariant
        )
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onClick),
            shape = RoundedCornerShape(12.dp),
            color = DarkSurfaceContainerHigh,
            border = BorderStroke(1.dp, DarkOutlineVariant)
        ) {
            Text(
                text = value,
                style = NodistMonoTitleStyle,
                color = DarkOnSurface,
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun NodistTimePickerDialog(
    title: String,
    initialMinuteOfDay: Int,
    onDismiss: () -> Unit,
    onConfirm: (Int) -> Unit
) {
    val state = rememberTimePickerState(
        initialHour = (initialMinuteOfDay / 60).coerceIn(0, 23),
        initialMinute = (initialMinuteOfDay % 60).coerceIn(0, 59),
        is24Hour = true
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = DarkSurfaceContainer,
        title = {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = DarkOnSurface
            )
        },
        text = {
            TimePicker(state = state)
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(state.hour * 60 + state.minute) }) {
                Text("OK", color = DarkPrimary)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancelar", color = DarkOnSurfaceVariant)
            }
        }
    )
}

private fun formatLimitReadout(minutes: Int): String =
    if (minutes == 60) "1h" else "$minutes min"

private fun formatMinuteOfDay(minuteOfDay: Int): String {
    val hour = (minuteOfDay / 60).coerceIn(0, 23).toString().padStart(2, '0')
    val minute = (minuteOfDay % 60).coerceIn(0, 59).toString().padStart(2, '0')
    return "$hour:$minute"
}

private fun formatWeekdayMask(mask: WeekdayMask): String {
    if (mask.bits == WeekdayMask.ALL_DAYS) return "Todos os dias"
    if (mask.bits == WeekdayMask.WEEKDAYS) return "Seg, Ter, Qua, Qui, Sex"
    if (mask.bits == WeekdayMask.WEEKEND) return "Sáb, Dom"

    val labels = listOf(
        DayOfWeek.SUNDAY to "Dom",
        DayOfWeek.MONDAY to "Seg",
        DayOfWeek.TUESDAY to "Ter",
        DayOfWeek.WEDNESDAY to "Qua",
        DayOfWeek.THURSDAY to "Qui",
        DayOfWeek.FRIDAY to "Sex",
        DayOfWeek.SATURDAY to "Sáb"
    )
    return labels.filter { (day, _) -> mask.contains(day) }.joinToString(", ") { it.second }
}
