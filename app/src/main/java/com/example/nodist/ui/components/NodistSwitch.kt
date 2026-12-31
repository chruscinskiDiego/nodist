package com.example.nodist.ui.components

import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.example.nodist.ui.theme.DarkOnPrimary
import com.example.nodist.ui.theme.DarkOutline
import com.example.nodist.ui.theme.DarkPrimary
import com.example.nodist.ui.theme.DarkSurfaceContainerHighest

@Composable
fun NodistSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    Switch(
        checked = checked,
        onCheckedChange = onCheckedChange,
        modifier = modifier,
        colors = SwitchDefaults.colors(
            checkedThumbColor = DarkOnPrimary,
            checkedTrackColor = DarkPrimary,
            checkedBorderColor = DarkPrimary,
            uncheckedThumbColor = DarkOutline,
            uncheckedTrackColor = DarkSurfaceContainerHighest,
            uncheckedBorderColor = DarkOutline
        )
    )
}
