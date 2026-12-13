package com.example.appshare

import android.animation.ObjectAnimator
import android.os.Bundle
import android.provider.Settings
import android.view.View
import android.view.animation.AccelerateInterpolator
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.unit.dp
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import com.example.appshare.ui.AppShareScreen
import com.example.appshare.ui.theme.AppShareTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        val splashScreen = installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val animatorScale = try {
            Settings.Global.getFloat(contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f)
        } catch (_: Exception) {
            1f
        }

        splashScreen.setOnExitAnimationListener { splashScreenView ->
            if (animatorScale == 0f) {
                splashScreenView.remove()
                return@setOnExitAnimationListener
            }

            val view = splashScreenView.view
            val alphaAnimator = ObjectAnimator.ofFloat(view, View.ALPHA, 1f, 0f).apply {
                duration = 350L
                interpolator = AccelerateInterpolator()
            }
            val scaleXAnimator = ObjectAnimator.ofFloat(view, View.SCALE_X, 1f, 1.1f).apply {
                duration = 350L
                interpolator = AccelerateInterpolator()
            }
            val scaleYAnimator = ObjectAnimator.ofFloat(view, View.SCALE_Y, 1f, 1.1f).apply {
                duration = 350L
                interpolator = AccelerateInterpolator()
            }

            android.animation.AnimatorSet().apply {
                playTogether(alphaAnimator, scaleXAnimator, scaleYAnimator)
                addListener(object : android.animation.AnimatorListenerAdapter() {
                    override fun onAnimationEnd(animation: android.animation.Animator) {
                        splashScreenView.remove()
                    }
                })
                start()
            }
        }

        setContent {
            AppShareTheme {
                val alphaAnim = remember { Animatable(0f) }
                val offsetAnim = remember { Animatable(12f) }

                LaunchedEffect(Unit) {
                    if (animatorScale == 0f) {
                        alphaAnim.snapTo(1f)
                        offsetAnim.snapTo(0f)
                    } else {
                        alphaAnim.animateTo(
                            targetValue = 1f,
                            animationSpec = tween(durationMillis = 350, easing = FastOutSlowInEasing)
                        )
                    }
                }

                LaunchedEffect(Unit) {
                    if (animatorScale > 0f) {
                        offsetAnim.animateTo(
                            targetValue = 0f,
                            animationSpec = tween(durationMillis = 350, easing = FastOutSlowInEasing)
                        )
                    }
                }

                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background,
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .alpha(alphaAnim.value)
                            .offset(y = offsetAnim.value.dp)
                    ) {
                        AppShareScreen()
                    }
                }
            }
        }
    }
}
