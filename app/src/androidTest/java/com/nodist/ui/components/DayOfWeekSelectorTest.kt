package com.nodist.ui.components

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import com.nodist.domain.model.WeekdayMask
import com.nodist.ui.theme.NodistTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class DayOfWeekSelectorTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun clickingEachCircularDayButtonTogglesExactBitmaskPosition() {
        var mask by mutableIntStateOf(0)

        composeRule.setContent {
            NodistTheme {
                DayOfWeekSelector(
                    selectedMask = mask,
                    onToggleDayBit = { bit -> mask = mask xor bit }
                )
            }
        }

        val allBits = listOf(
            WeekdayMask.SUNDAY,
            WeekdayMask.MONDAY,
            WeekdayMask.TUESDAY,
            WeekdayMask.WEDNESDAY,
            WeekdayMask.THURSDAY,
            WeekdayMask.FRIDAY,
            WeekdayMask.SATURDAY
        )

        var expected = 0
        allBits.forEach { bit ->
            composeRule.onNodeWithTag("day_bit_$bit").performClick()
            expected = expected or bit
            composeRule.runOnIdle {
                assertEquals(expected, mask)
            }
        }

        assertEquals(WeekdayMask.ALL_DAYS, mask)

        // Toggle Sunday and Saturday off -> should yield WEEKDAYS (62)
        composeRule.onNodeWithTag("day_bit_${WeekdayMask.SUNDAY}").performClick()
        composeRule.onNodeWithTag("day_bit_${WeekdayMask.SATURDAY}").performClick()
        composeRule.runOnIdle {
            assertEquals(WeekdayMask.WEEKDAYS, mask)
        }
    }
}
