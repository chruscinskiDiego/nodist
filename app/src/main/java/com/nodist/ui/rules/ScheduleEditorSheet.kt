package com.nodist.ui.rules

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TimePickerDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.nodist.R
import com.nodist.domain.model.WeekdayMask
import com.nodist.ui.components.DayOfWeekSelector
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ScheduleEditorSheet(
    editorState: ScheduleEditorState,
    onStartMinuteChanged: (Int) -> Unit,
    onEndMinuteChanged: (Int) -> Unit,
    onToggleDayBit: (Int) -> Unit,
    onSelectDaysPreset: (Int) -> Unit,
    onDismiss: () -> Unit,
    onSave: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = NodistSurface,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
    ) {
        ScheduleEditorSheetContent(
            editorState = editorState,
            onStartMinuteChanged = onStartMinuteChanged,
            onEndMinuteChanged = onEndMinuteChanged,
            onToggleDayBit = onToggleDayBit,
            onSelectDaysPreset = onSelectDaysPreset,
            onDismiss = onDismiss,
            onSave = onSave
        )
    }
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
internal fun ScheduleEditorSheetContent(
    editorState: ScheduleEditorState,
    onStartMinuteChanged: (Int) -> Unit,
    onEndMinuteChanged: (Int) -> Unit,
    onToggleDayBit: (Int) -> Unit,
    onSelectDaysPreset: (Int) -> Unit,
    onDismiss: () -> Unit,
    onSave: () -> Unit,
    modifier: Modifier = Modifier
) {
    var pickingStartTime by remember { mutableStateOf(false) }
    var pickingEndTime by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = NodistSpacing.lg, vertical = NodistSpacing.md),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        Text(
            text = stringResource(
                if (editorState.isEditing) {
                    R.string.schedule_editor_edit_title
                } else {
                    R.string.schedule_editor_new_title
                }
            ),
            style = MaterialTheme.typography.titleLarge,
            color = NodistTextPrimary
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(NodistSpacing.cardGap)
        ) {
            TimeSelectorBox(
                label = stringResource(R.string.schedule_editor_start_label),
                formattedTime = TimeFormatters.formatMinuteOfDay(editorState.startMinuteOfDay),
                onClick = { pickingStartTime = true },
                modifier = Modifier.weight(1f)
            )
            TimeSelectorBox(
                label = stringResource(R.string.schedule_editor_end_label),
                formattedTime = TimeFormatters.formatMinuteOfDay(editorState.endMinuteOfDay),
                onClick = { pickingEndTime = true },
                modifier = Modifier.weight(1f)
            )
        }

        if (editorState.crossesMidnight) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = NodistShapes.small,
                color = NodistNavyDeep.copy(alpha = 0.7f)
            ) {
                Text(
                    text = stringResource(R.string.schedule_editor_overnight_notice),
                    style = MaterialTheme.typography.labelMedium,
                    color = NodistNavyOnContainer,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                )
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(NodistSpacing.cardGap)) {
            Text(
                text = stringResource(R.string.schedule_editor_days_title),
                style = MaterialTheme.typography.titleMedium,
                color = NodistTextPrimary
            )

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(NodistSpacing.sm),
                verticalArrangement = Arrangement.spacedBy(NodistSpacing.sm)
            ) {
                DaysPresetChip(
                    label = stringResource(R.string.schedule_editor_preset_weekdays),
                    selected = editorState.daysOfWeekMask == WeekdayMask.WEEKDAYS,
                    onClick = { onSelectDaysPreset(WeekdayMask.WEEKDAYS) }
                )
                DaysPresetChip(
                    label = stringResource(R.string.schedule_editor_preset_weekend),
                    selected = editorState.daysOfWeekMask == WeekdayMask.WEEKEND,
                    onClick = { onSelectDaysPreset(WeekdayMask.WEEKEND) }
                )
                DaysPresetChip(
                    label = stringResource(R.string.schedule_editor_preset_all),
                    selected = editorState.daysOfWeekMask == WeekdayMask.ALL_DAYS,
                    onClick = { onSelectDaysPreset(WeekdayMask.ALL_DAYS) }
                )
            }

            DayOfWeekSelector(
                selectedMask = editorState.daysOfWeekMask,
                onToggleDayBit = onToggleDayBit
            )
        }

        val error = editorState.inlineError
        if (error != null) {
            Text(
                text = stringResource(
                    when (error) {
                        ScheduleValidationError.SAME_START_AND_END -> {
                            R.string.schedule_editor_error_same_time
                        }

                        ScheduleValidationError.NO_DAYS_SELECTED -> {
                            R.string.schedule_editor_error_no_days
                        }
                    }
                ),
                style = MaterialTheme.typography.bodyMedium,
                color = NodistRedText
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(NodistSpacing.cardGap, Alignment.End),
            verticalAlignment = Alignment.CenterVertically
        ) {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text(
                    text = stringResource(R.string.action_cancel),
                    style = MaterialTheme.typography.labelLarge,
                    color = NodistSilver
                )
            }

            Button(
                onClick = onSave,
                enabled = editorState.canSave,
                modifier = Modifier.heightIn(min = 48.dp),
                shape = NodistShapes.medium,
                colors = ButtonDefaults.buttonColors(
                    containerColor = NodistNavyDeep,
                    contentColor = NodistTextPrimary,
                    disabledContainerColor = NodistSurfaceVariant,
                    disabledContentColor = NodistSilver.copy(alpha = 0.5f)
                )
            ) {
                Text(
                    text = stringResource(R.string.schedule_editor_save),
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }
    }

    if (pickingStartTime) {
        NodistTimePickerDialog(
            title = stringResource(R.string.schedule_time_picker_start_title),
            initialMinuteOfDay = editorState.startMinuteOfDay,
            onDismiss = { pickingStartTime = false },
            onConfirm = { picked ->
                onStartMinuteChanged(picked)
                pickingStartTime = false
            }
        )
    }

    if (pickingEndTime) {
        NodistTimePickerDialog(
            title = stringResource(R.string.schedule_time_picker_end_title),
            initialMinuteOfDay = editorState.endMinuteOfDay,
            onDismiss = { pickingEndTime = false },
            onConfirm = { picked ->
                onEndMinuteChanged(picked)
                pickingEndTime = false
            }
        )
    }
}

@Composable
private fun TimeSelectorBox(
    label: String,
    formattedTime: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .heightIn(min = 68.dp)
            .clickable(onClick = onClick),
        shape = NodistShapes.medium,
        color = NodistSurfaceVariant,
        border = BorderStroke(1.dp, NodistOutline)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = NodistSpacing.md, vertical = NodistSpacing.cardGap),
            verticalArrangement = Arrangement.spacedBy(NodistSpacing.xs)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = NodistSilver
            )
            Text(
                text = formattedTime,
                style = MaterialTheme.typography.titleLarge,
                color = NodistTextPrimary
            )
        }
    }
}

@Composable
private fun DaysPresetChip(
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
        containerColor = NodistSurface,
        titleContentColor = NodistTextPrimary,
        title = {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            TimePicker(
                state = state,
                colors = TimePickerDefaults.colors(
                    clockDialColor = NodistSurfaceVariant,
                    selectorColor = NodistNavyAccent,
                    containerColor = NodistSurface,
                    clockDialSelectedContentColor = NodistTextPrimary,
                    clockDialUnselectedContentColor = NodistSilver,
                    timeSelectorSelectedContainerColor = NodistNavyDeep,
                    timeSelectorUnselectedContainerColor = NodistSurfaceVariant,
                    timeSelectorSelectedContentColor = NodistTextPrimary,
                    timeSelectorUnselectedContentColor = NodistSilver
                )
            )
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
                onClick = { onConfirm(state.hour * 60 + state.minute) }
            ) {
                Text(
                    text = stringResource(R.string.schedule_time_picker_confirm),
                    color = NodistNavyAccent
                )
            }
        }
    )
}

@Preview(showBackground = true, backgroundColor = 0xFF1E1E22)
@Composable
private fun ScheduleEditorNormalPreview() {
    NodistTheme {
        Surface(color = NodistSurface) {
            ScheduleEditorSheetContent(
                editorState = ScheduleEditorState(
                    isOpen = true,
                    startMinuteOfDay = 480,
                    endMinuteOfDay = 1080,
                    daysOfWeekMask = WeekdayMask.WEEKDAYS
                ),
                onStartMinuteChanged = {},
                onEndMinuteChanged = {},
                onToggleDayBit = {},
                onSelectDaysPreset = {},
                onDismiss = {},
                onSave = {}
            )
        }
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF1E1E22)
@Composable
private fun ScheduleEditorOvernightPreview() {
    NodistTheme {
        Surface(color = NodistSurface) {
            ScheduleEditorSheetContent(
                editorState = ScheduleEditorState(
                    isOpen = true,
                    editingScheduleId = 1L,
                    startMinuteOfDay = 1320, // 22:00
                    endMinuteOfDay = 420, // 07:00
                    daysOfWeekMask = WeekdayMask.ALL_DAYS
                ),
                onStartMinuteChanged = {},
                onEndMinuteChanged = {},
                onToggleDayBit = {},
                onSelectDaysPreset = {},
                onDismiss = {},
                onSave = {}
            )
        }
    }
}
