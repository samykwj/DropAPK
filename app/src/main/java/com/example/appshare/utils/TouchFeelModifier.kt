package com.example.appshare.utils

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalView

fun Modifier.touchFeel(
    enabled: Boolean = true,
    profile: HapticProfile = HapticProfile.TapConfirm(),
    onClick: () -> Unit
): Modifier = composed {
    if (!enabled) {
        return@composed this.clickable(onClick = onClick)
    }

    val view = LocalView.current
    val context = view.context
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.96f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessLow
        ),
        label = "touchScale"
    )

    LaunchedEffect(isPressed) {
        if (isPressed) {
            Haptics.perform(context, view, HapticProfile.PressDown())
        } else {
            Haptics.perform(context, view, profile)
        }
    }

    this
        .graphicsLayer(scaleX = scale, scaleY = scale)
        .clickable(
            interactionSource = interactionSource,
            indication = null,
            onClick = onClick
        )
}
