package com.example.appshare.utils

import android.provider.Settings
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

enum class PressIntensity(val targetScale: Float) {
    Small(0.90f),
    Medium(0.95f),
    Large(0.98f)
}

fun Modifier.pressFeel(
    intensity: PressIntensity = PressIntensity.Medium,
    hapticsEnabled: Boolean = true,
    inScrollableList: Boolean = false,
    enabled: Boolean = true,
    onClick: (() -> Unit)? = null
): Modifier = composed {
    if (!enabled || onClick == null) return@composed this

    val view = LocalView.current
    val context = LocalContext.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    val animatorScale = remember {
        try {
            Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f)
        } catch (_: Exception) {
            1f
        }
    }

    val scaleAnim = remember { Animatable(1f) }
    val overlayAlphaAnim = remember { Animatable(0f) }

    LaunchedEffect(isPressed) {
        if (isPressed) {
            if (inScrollableList) {
                delay(70L)
            }
            if (hapticsEnabled) {
                Haptics.perform(context, view, HapticProfile.PressDown())
            }
            if (animatorScale > 0f) {
                launch {
                    scaleAnim.animateTo(
                        intensity.targetScale,
                        animationSpec = spring(stiffness = Spring.StiffnessHigh, dampingRatio = 0.6f)
                    )
                }
                launch {
                    overlayAlphaAnim.animateTo(0.06f, animationSpec = tween(100))
                }
            }
        } else {
            if (animatorScale > 0f) {
                launch {
                    scaleAnim.animateTo(
                        1.02f,
                        animationSpec = spring(stiffness = Spring.StiffnessHigh, dampingRatio = 0.5f)
                    )
                    scaleAnim.animateTo(
                        1.0f,
                        animationSpec = spring(stiffness = Spring.StiffnessMedium, dampingRatio = Spring.DampingRatioNoBouncy)
                    )
                }
                launch {
                    overlayAlphaAnim.animateTo(0f, animationSpec = tween(150))
                }
            } else {
                scaleAnim.snapTo(1f)
                overlayAlphaAnim.snapTo(0f)
            }
        }
    }

    this
        .graphicsLayer {
            scaleX = scaleAnim.value
            scaleY = scaleAnim.value
        }
        .drawWithContent {
            drawContent()
            if (overlayAlphaAnim.value > 0f) {
                drawRect(Color.White.copy(alpha = overlayAlphaAnim.value))
            }
        }
        .clickable(
            interactionSource = interactionSource,
            indication = null,
            onClick = {
                if (hapticsEnabled) {
                    Haptics.perform(context, view, HapticProfile.TapConfirm())
                }
                onClick()
            }
        )
}
