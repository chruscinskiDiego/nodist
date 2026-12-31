package com.nodist.ui.components

import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.nodist.ui.theme.NodistBackground
import com.nodist.ui.theme.NodistNavyAccent
import com.nodist.ui.theme.NodistOutline
import com.nodist.ui.theme.NodistSilver
import com.nodist.ui.theme.NodistSurfaceVariant

@Composable
fun NodistSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    Switch(
        checked = checked,
        onCheckedChange = onCheckedChange,
        modifier = modifier,
        enabled = enabled,
        colors = SwitchDefaults.colors(
            checkedThumbColor = NodistBackground,
            checkedTrackColor = NodistNavyAccent,
            checkedBorderColor = NodistNavyAccent,
            uncheckedThumbColor = NodistSilver,
            uncheckedTrackColor = NodistSurfaceVariant,
            uncheckedBorderColor = NodistOutline
        )
    )
}
