package com.example.appshare.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

object BorderTokens {
    val Hairline = 1.dp
    val Selected = 1.5.dp
    val FocusRing = 2.dp
    val Error = 1.5.dp

    // Dark mode alphas
    val DarkDefaultAlpha = 0.12f
    val DarkPressedAlpha = 0.20f
    val DarkSelectedAccentAlpha = 0.50f

    // Light mode alphas
    val LightDefaultAlpha = 0.10f
    val LightPressedAlpha = 0.16f
    val LightSelectedAccentAlpha = 0.40f

    // Glass gradient hairline colors
    @Composable
    fun glassGradientBrush(isDark: Boolean): Brush {
        val topStart = if (isDark) Color.White.copy(alpha = 0.28f) else Color.Black.copy(alpha = 0.14f)
        val middle = if (isDark) Color.White.copy(alpha = 0.06f) else Color.Black.copy(alpha = 0.06f)
        val bottomEnd = if (isDark) Color.White.copy(alpha = 0.14f) else Color.Black.copy(alpha = 0.07f)

        return Brush.linearGradient(
            colors = listOf(topStart, middle, bottomEnd),
            start = Offset(0f, 0f),
            end = Offset(Float.POSITIVE_INFINITY, Float.POSITIVE_INFINITY)
        )
    }
}

@Composable
fun Dp.toPxSnapped(): Float {
    val density = LocalDensity.current
    val px = with(density) { this@toPxSnapped.toPx() }
    val rounded = kotlin.math.round(px)
    return if (rounded < 1f) 1f else rounded
}

@Composable
fun Dp.toDpSnapped(): Dp {
    val density = LocalDensity.current
    val pxSnapped = this.toPxSnapped()
    return with(density) { pxSnapped.toDp() }
}
