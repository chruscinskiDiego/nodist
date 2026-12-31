package com.nodist.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.nodist.R
import com.nodist.domain.model.WeekdayMask
import com.nodist.ui.theme.NodistNavyAccent
import com.nodist.ui.theme.NodistNavyDeep
import com.nodist.ui.theme.NodistNavyOnContainer
import com.nodist.ui.theme.NodistOutline
import com.nodist.ui.theme.NodistSilver
import com.nodist.ui.theme.NodistSurfaceVariant

private data class DayChipSpec(
    val bit: Int,
    val shortLabelRes: Int,
    val fullNameRes: Int
)

private val orderedDaySpecs = listOf(
    DayChipSpec(WeekdayMask.SUNDAY, R.string.day_short_sun, R.string.day_sunday),
    DayChipSpec(WeekdayMask.MONDAY, R.string.day_short_mon, R.string.day_monday),
    DayChipSpec(WeekdayMask.TUESDAY, R.string.day_short_tue, R.string.day_tuesday),
    DayChipSpec(WeekdayMask.WEDNESDAY, R.string.day_short_wed, R.string.day_wednesday),
    DayChipSpec(WeekdayMask.THURSDAY, R.string.day_short_thu, R.string.day_thursday),
    DayChipSpec(WeekdayMask.FRIDAY, R.string.day_short_fri, R.string.day_friday),
    DayChipSpec(WeekdayMask.SATURDAY, R.string.day_short_sat, R.string.day_saturday)
)

@Composable
fun DayOfWeekSelector(
    selectedMask: Int,
    onToggleDayBit: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        orderedDaySpecs.forEach { spec ->
            val isSelected = (selectedMask and spec.bit) != 0
            val fullName = stringResource(spec.fullNameRes)
            val shortLabel = stringResource(spec.shortLabelRes)

            // Equal-width slot with >= 48.dp vertical touch height and guaranteed 1:1 circular button
            Box(
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .clip(CircleShape)
                    .testTag("day_bit_${spec.bit}")
                    .semantics {
                        selected = isSelected
                        contentDescription = fullName
                    }
                    .clickable(
                        role = Role.Checkbox,
                        onClick = { onToggleDayBit(spec.bit) }
                    ),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .padding(horizontal = 2.dp)
                        .widthIn(max = 40.dp)
                        .fillMaxWidth()
                        .aspectRatio(1f)
                        .clip(CircleShape)
                        .background(
                            if (isSelected) NodistNavyDeep else NodistSurfaceVariant
                        )
                        .border(
                            border = BorderStroke(
                                width = 1.dp,
                                color = if (isSelected) NodistNavyAccent else NodistOutline
                            ),
                            shape = CircleShape
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = shortLabel,
                        style = MaterialTheme.typography.labelMedium,
                        color = if (isSelected) NodistNavyOnContainer else NodistSilver
                    )
                }
            }
        }
    }
}
