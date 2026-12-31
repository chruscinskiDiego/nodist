package com.nodist.ui.rules

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.nodist.domain.model.WeekdayMask
import com.nodist.ui.theme.NodistTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class ScheduleEditorSheetTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun sameStartAndEnd_blocksSaveAndShowsInlineError() {
        composeRule.setContent {
            NodistTheme {
                ScheduleEditorSheetContent(
                    editorState = ScheduleEditorState(
                        isOpen = true,
                        startMinuteOfDay = 480,
                        endMinuteOfDay = 480,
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

        composeRule.onNodeWithText("O horário de término deve ser diferente do início.")
            .assertIsDisplayed()
        composeRule.onNodeWithText("Salvar intervalo").assertIsNotEnabled()
    }

    @Test
    fun emptyDaysMask_blocksSaveAndShowsInlineError_thenPresetEnablesSave() {
        var state by mutableStateOf(
            ScheduleEditorState(
                isOpen = true,
                startMinuteOfDay = 480,
                endMinuteOfDay = 1080,
                daysOfWeekMask = 0
            )
        )

        composeRule.setContent {
            NodistTheme {
                ScheduleEditorSheetContent(
                    editorState = state,
                    onStartMinuteChanged = {},
                    onEndMinuteChanged = {},
                    onToggleDayBit = { bit ->
                        state = state.copy(daysOfWeekMask = state.daysOfWeekMask xor bit)
                    },
                    onSelectDaysPreset = { mask ->
                        state = state.copy(daysOfWeekMask = mask)
                    },
                    onDismiss = {},
                    onSave = {}
                )
            }
        }

        composeRule.onNodeWithText("Selecione pelo menos um dia da semana.").assertIsDisplayed()
        composeRule.onNodeWithText("Salvar intervalo").assertIsNotEnabled()

        composeRule.onNodeWithText("Fim de semana").performClick()
        composeRule.runOnIdle {
            assertEquals(WeekdayMask.WEEKEND, state.daysOfWeekMask)
        }
        composeRule.onNodeWithText("Salvar intervalo").assertIsEnabled()
    }

    @Test
    fun overnightSchedule_displaysMidnightCrossingNotice() {
        composeRule.setContent {
            NodistTheme {
                ScheduleEditorSheetContent(
                    editorState = ScheduleEditorState(
                        isOpen = true,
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

        composeRule.onNodeWithText("Bloqueia durante a madrugada até a manhã do dia seguinte.")
            .assertIsDisplayed()
        composeRule.onNodeWithText("Salvar intervalo").assertIsEnabled()
    }
}
