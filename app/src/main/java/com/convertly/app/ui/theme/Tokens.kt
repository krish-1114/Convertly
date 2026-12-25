package com.convertly.app.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

object Spacing {
    val xs = 4.dp; val s = 8.dp; val m = 12.dp; val l = 16.dp
    val screen = 20.dp; val section = 24.dp
    val touch = 48.dp; val button = 56.dp
}

private fun style(size: Int, weight: FontWeight = FontWeight.Normal) =
    TextStyle(fontSize = size.sp, lineHeight = (size * 1.4f).sp, fontWeight = weight)

internal val AppType = Typography(
    displaySmall = style(32, FontWeight.Bold),      // progress percentage
    headlineSmall = style(26, FontWeight.Bold),     // screen title
    titleLarge = style(18, FontWeight.SemiBold),    // section heading
    titleMedium = style(15, FontWeight.Medium),     // card title
    bodyLarge = style(16),                          // text input
    bodyMedium = style(14),
    bodySmall = style(12),
    labelLarge = style(16, FontWeight.SemiBold)     // button
)

internal val AppShapes = Shapes(
    small = RoundedCornerShape(12.dp),   // icon containers
    medium = RoundedCornerShape(16.dp),  // cards, buttons, search
    large = RoundedCornerShape(20.dp),   // feature card
    extraLarge = RoundedCornerShape(24.dp) // sheets
)
