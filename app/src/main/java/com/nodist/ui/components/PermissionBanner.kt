package com.nodist.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.nodist.R
import com.nodist.ui.theme.NodistRedContainer
import com.nodist.ui.theme.NodistRedLock
import com.nodist.ui.theme.NodistRedText
import com.nodist.ui.theme.NodistShapes

@Composable
fun PermissionBanner(
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clickable(onClick = onClick),
        shape = NodistShapes.medium,
        color = NodistRedContainer,
        border = BorderStroke(1.dp, NodistRedLock.copy(alpha = 0.5f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = NodistIcons.Warning,
                contentDescription = null,
                tint = NodistRedText,
                modifier = Modifier.size(20.dp)
            )
            Text(
                text = stringResource(R.string.dashboard_permission_banner),
                style = MaterialTheme.typography.bodyMedium,
                color = NodistRedText
            )
        }
    }
}
