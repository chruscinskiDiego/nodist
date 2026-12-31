package com.nodist.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.ui.unit.dp

object NodistSpacing {
    val xs = 4.dp
    val sm = 8.dp
    val cardGap = 12.dp
    val md = 16.dp
    val lg = 24.dp
    val xl = 32.dp
}

val NodistShapes = Shapes(
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(24.dp)
)
