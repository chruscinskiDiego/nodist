package com.nodist.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.nodist.ui.theme.NodistNavyAccent
import com.nodist.ui.theme.NodistNavyDeep
import com.nodist.ui.theme.NodistNavyOnContainer
import com.nodist.ui.theme.NodistRedContainer
import com.nodist.ui.theme.NodistRedLock
import com.nodist.ui.theme.NodistRedText
import com.nodist.ui.theme.NodistSilver
import com.nodist.ui.theme.NodistSurfaceVariant

enum class StatusBadgeTone {
    ACTIVE_NAVY,
    ALERT_RED,
    NEUTRAL
}

@Composable
fun StatusBadge(
    text: String,
    tone: StatusBadgeTone,
    modifier: Modifier = Modifier,
    leadingIcon: ImageVector? = null,
    showDot: Boolean = false,
    onClick: (() -> Unit)? = null
) {
    val (containerColor, contentColor, dotColor) = when (tone) {
        StatusBadgeTone.ACTIVE_NAVY -> Triple(
            NodistNavyDeep,
            NodistNavyOnContainer,
            NodistNavyAccent
        )

        StatusBadgeTone.ALERT_RED -> Triple(
            NodistRedContainer,
            NodistRedText,
            NodistRedLock
        )

        StatusBadgeTone.NEUTRAL -> Triple(
            NodistSurfaceVariant,
            NodistSilver,
            NodistSilver
        )
    }

    Surface(
        modifier = if (onClick != null) {
            modifier.clip(RoundedCornerShape(50)).clickable(onClick = onClick)
        } else {
            modifier
        },
        shape = RoundedCornerShape(50),
        color = containerColor
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (showDot) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(dotColor)
                )
            } else if (leadingIcon != null) {
                Icon(
                    imageVector = leadingIcon,
                    contentDescription = null,
                    tint = contentColor,
                    modifier = Modifier.size(14.dp)
                )
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelMedium,
                color = contentColor
            )
        }
    }
}
