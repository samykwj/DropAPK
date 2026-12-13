package com.example.appshare.utils

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.provider.Settings
import android.util.Log
import android.view.HapticFeedbackConstants
import android.view.View
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

object Haptics {
    private const val TAG = "DropAPKHaptics"
    private const val PREF_NAME = "dropapk_haptics_prefs"
    private const val KEY_HAPTIC_ENABLED = "haptic_enabled"

    private var lastVibrationTime = 0L
    private const val THROTTLE_MS = 30L

    fun isHapticEnabled(context: Context): Boolean {
        return try {
            val prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            prefs.getBoolean(KEY_HAPTIC_ENABLED, true)
        } catch (e: Exception) {
            true
        }
    }

    fun setHapticEnabled(context: Context, enabled: Boolean) {
        try {
            val prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            prefs.edit().putBoolean(KEY_HAPTIC_ENABLED, enabled).apply()
        } catch (_: Exception) {}
    }

    private fun canVibrate(context: Context): Boolean {
        if (!isHapticEnabled(context)) return false
        val now = System.currentTimeMillis()
        if (now - lastVibrationTime < THROTTLE_MS) return false
        lastVibrationTime = now
        return true
    }

    private fun getVibrator(context: Context): Vibrator? {
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val manager = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
                manager?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            }
        } catch (e: Exception) {
            null
        }
    }

    fun perform(context: Context, view: View? = null, profile: HapticProfile) {
        if (!canVibrate(context)) return

        CoroutineScope(Dispatchers.IO).launch {
            try {
                val vibrator = getVibrator(context)
                var vibrated = false

                if (vibrator != null && vibrator.hasVibrator()) {
                    when {
                        Build.VERSION.SDK_INT >= Build.VERSION_CODES.R -> {
                            try {
                                val primitives = profile.primitives
                                val supported = vibrator.areAllPrimitivesSupported(*primitives)
                                if (supported && primitives.isNotEmpty()) {
                                    val composition = VibrationEffect.startComposition()
                                    for (p in primitives) {
                                        composition.addPrimitive(p)
                                    }
                                    vibrator.vibrate(composition.compose())
                                    vibrated = true
                                    Log.d(TAG, "Fired API 30+ primitive composition for ${profile.name}")
                                }
                            } catch (_: Exception) {}
                        }
                    }

                    if (!vibrated && Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        try {
                            val effect = profile.getApi29Effect()
                            if (effect != null) {
                                vibrator.vibrate(effect)
                                vibrated = true
                                Log.d(TAG, "Fired API 29 predefined effect for ${profile.name}")
                            }
                        } catch (_: Exception) {}
                    }

                    if (!vibrated && Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                        try {
                            val hasAmp = vibrator.hasAmplitudeControl()
                            val effect = profile.getApi26Effect(hasAmp)
                            if (effect != null) {
                                vibrator.vibrate(effect)
                                vibrated = true
                                Log.d(TAG, "Fired API 26-28 effect for ${profile.name} (amp=$hasAmp)")
                            }
                        } catch (_: Exception) {}
                    }

                    if (!vibrated) {
                        @Suppress("DEPRECATION")
                        vibrator.vibrate(profile.legacyMs)
                        vibrated = true
                        Log.d(TAG, "Fired legacy vibrate for ${profile.name}")
                    }
                }

                if (view != null && profile.viewConstant != null) {
                    try {
                        view.performHapticFeedback(profile.viewConstant)
                        Log.d(TAG, "Fired View.performHapticFeedback for ${profile.name}")
                    } catch (_: Exception) {}
                }
            } catch (e: Exception) {
                Log.e(TAG, "Haptics error for ${profile.name}: ${e.message}")
            }
        }
    }

    fun getDiagnostics(context: Context): HapticsDiagnostics {
        val vibrator = getVibrator(context)
        val hasVib = vibrator?.hasVibrator() == true
        val hasAmp = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) vibrator?.hasAmplitudeControl() == true else false

        val supportedPrimitives = mutableListOf<String>()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && vibrator != null) {
            val testPrims = intArrayOf(
                VibrationEffect.Composition.PRIMITIVE_CLICK,
                VibrationEffect.Composition.PRIMITIVE_TICK,
                VibrationEffect.Composition.PRIMITIVE_LOW_TICK,
                VibrationEffect.Composition.PRIMITIVE_THUD,
                VibrationEffect.Composition.PRIMITIVE_QUICK_RISE,
                VibrationEffect.Composition.PRIMITIVE_SLOW_RISE
            )
            val supportArray = vibrator.areAllPrimitivesSupported(*testPrims)
            if (supportArray) supportedPrimitives.add("All standard primitives supported")
        }

        val systemTouchFeedback = try {
            Settings.System.getInt(context.contentResolver, Settings.System.HAPTIC_FEEDBACK_ENABLED, 1) == 1
        } catch (_: Exception) {
            true
        }

        return HapticsDiagnostics(
            hasVibrator = hasVib,
            hasAmplitudeControl = hasAmp,
            supportedPrimitives = supportedPrimitives,
            apiLevel = Build.VERSION.SDK_INT,
            appSwitchValue = isHapticEnabled(context),
            systemTouchFeedbackEnabled = systemTouchFeedback
        )
    }
}

data class HapticsDiagnostics(
    val hasVibrator: Boolean,
    val hasAmplitudeControl: Boolean,
    val supportedPrimitives: List<String>,
    val apiLevel: Int,
    val appSwitchValue: Boolean,
    val systemTouchFeedbackEnabled: Boolean
)

sealed class HapticProfile(
    val name: String,
    val primitives: IntArray,
    val legacyMs: Long,
    val viewConstant: Int?
) {
    abstract fun getApi29Effect(): VibrationEffect?
    abstract fun getApi26Effect(hasAmplitude: Boolean): VibrationEffect?

    class PressDown : HapticProfile(
        name = "pressDown",
        primitives = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) intArrayOf(VibrationEffect.Composition.PRIMITIVE_LOW_TICK) else intArrayOf(),
        legacyMs = 15L,
        viewConstant = HapticFeedbackConstants.KEYBOARD_TAP
    ) {
        override fun getApi29Effect() = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) VibrationEffect.createPredefined(VibrationEffect.EFFECT_TICK) else null
        override fun getApi26Effect(hasAmplitude: Boolean) = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) VibrationEffect.createOneShot(15L, if (hasAmplitude) 30 else VibrationEffect.DEFAULT_AMPLITUDE) else null
    }

    class TapConfirm : HapticProfile(
        name = "tapConfirm",
        primitives = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) intArrayOf(VibrationEffect.Composition.PRIMITIVE_CLICK) else intArrayOf(),
        legacyMs = 25L,
        viewConstant = HapticFeedbackConstants.CONFIRM
    ) {
        override fun getApi29Effect() = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) VibrationEffect.createPredefined(VibrationEffect.EFFECT_CLICK) else null
        override fun getApi26Effect(hasAmplitude: Boolean) = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) VibrationEffect.createOneShot(25L, if (hasAmplitude) 120 else VibrationEffect.DEFAULT_AMPLITUDE) else null
    }

    class SwitchOn : HapticProfile(
        name = "switchOn",
        primitives = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) intArrayOf(VibrationEffect.Composition.PRIMITIVE_LOW_TICK, VibrationEffect.Composition.PRIMITIVE_CLICK) else intArrayOf(),
        legacyMs = 40L,
        viewConstant = HapticFeedbackConstants.CLOCK_TICK
    ) {
        override fun getApi29Effect() = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) VibrationEffect.createPredefined(VibrationEffect.EFFECT_CLICK) else null
        override fun getApi26Effect(hasAmplitude: Boolean) = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) VibrationEffect.createWaveform(longArrayOf(10, 15, 20), intArrayOf(40, 0, 160), -1) else null
    }

    class SwitchOff : HapticProfile(
        name = "switchOff",
        primitives = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) intArrayOf(VibrationEffect.Composition.PRIMITIVE_CLICK, VibrationEffect.Composition.PRIMITIVE_LOW_TICK) else intArrayOf(),
        legacyMs = 40L,
        viewConstant = HapticFeedbackConstants.CLOCK_TICK
    ) {
        override fun getApi29Effect() = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) VibrationEffect.createPredefined(VibrationEffect.EFFECT_CLICK) else null
        override fun getApi26Effect(hasAmplitude: Boolean) = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) VibrationEffect.createWaveform(longArrayOf(10, 15, 20), intArrayOf(160, 0, 40), -1) else null
    }

    class ChipSelect : HapticProfile(
        name = "chipSelect",
        primitives = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) intArrayOf(VibrationEffect.Composition.PRIMITIVE_TICK, VibrationEffect.Composition.PRIMITIVE_CLICK) else intArrayOf(),
        legacyMs = 30L,
        viewConstant = HapticFeedbackConstants.VIRTUAL_KEY
    ) {
        override fun getApi29Effect() = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) VibrationEffect.createPredefined(VibrationEffect.EFFECT_CLICK) else null
        override fun getApi26Effect(hasAmplitude: Boolean) = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) VibrationEffect.createOneShot(30L, if (hasAmplitude) 100 else VibrationEffect.DEFAULT_AMPLITUDE) else null
    }

    class TabChange : HapticProfile(
        name = "tabChange",
        primitives = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) intArrayOf(VibrationEffect.Composition.PRIMITIVE_TICK, VibrationEffect.Composition.PRIMITIVE_CLICK) else intArrayOf(),
        legacyMs = 30L,
        viewConstant = HapticFeedbackConstants.VIRTUAL_KEY
    ) {
        override fun getApi29Effect() = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) VibrationEffect.createPredefined(VibrationEffect.EFFECT_TICK) else null
        override fun getApi26Effect(hasAmplitude: Boolean) = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) VibrationEffect.createOneShot(30L, if (hasAmplitude) 90 else VibrationEffect.DEFAULT_AMPLITUDE) else null
    }

    class SelectionTick : HapticProfile(
        name = "selectionTick",
        primitives = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) intArrayOf(VibrationEffect.Composition.PRIMITIVE_LOW_TICK) else intArrayOf(),
        legacyMs = 10L,
        viewConstant = HapticFeedbackConstants.CLOCK_TICK
    ) {
        override fun getApi29Effect() = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) VibrationEffect.createPredefined(VibrationEffect.EFFECT_TICK) else null
        override fun getApi26Effect(hasAmplitude: Boolean) = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) VibrationEffect.createOneShot(10L, if (hasAmplitude) 40 else VibrationEffect.DEFAULT_AMPLITUDE) else null
    }

    class ThresholdCrossed : HapticProfile(
        name = "thresholdCrossed",
        primitives = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) intArrayOf(VibrationEffect.Composition.PRIMITIVE_CLICK) else intArrayOf(),
        legacyMs = 35L,
        viewConstant = HapticFeedbackConstants.CONFIRM
    ) {
        override fun getApi29Effect() = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) VibrationEffect.createPredefined(VibrationEffect.EFFECT_CLICK) else null
        override fun getApi26Effect(hasAmplitude: Boolean) = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) VibrationEffect.createOneShot(35L, if (hasAmplitude) 140 else VibrationEffect.DEFAULT_AMPLITUDE) else null
    }

    class SoftThud : HapticProfile(
        name = "softThud",
        primitives = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) intArrayOf(VibrationEffect.Composition.PRIMITIVE_THUD) else intArrayOf(),
        legacyMs = 45L,
        viewConstant = HapticFeedbackConstants.CLOCK_TICK
    ) {
        override fun getApi29Effect() = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) VibrationEffect.createPredefined(VibrationEffect.EFFECT_HEAVY_CLICK) else null
        override fun getApi26Effect(hasAmplitude: Boolean) = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) VibrationEffect.createOneShot(45L, if (hasAmplitude) 110 else VibrationEffect.DEFAULT_AMPLITUDE) else null
    }

    class FirmThud : HapticProfile(
        name = "firmThud",
        primitives = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) intArrayOf(VibrationEffect.Composition.PRIMITIVE_THUD) else intArrayOf(),
        legacyMs = 60L,
        viewConstant = HapticFeedbackConstants.CONFIRM
    ) {
        override fun getApi29Effect() = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) VibrationEffect.createPredefined(VibrationEffect.EFFECT_HEAVY_CLICK) else null
        override fun getApi26Effect(hasAmplitude: Boolean) = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) VibrationEffect.createOneShot(60L, if (hasAmplitude) 200 else VibrationEffect.DEFAULT_AMPLITUDE) else null
    }

    class SuccessProfile : HapticProfile(
        name = "success",
        primitives = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) intArrayOf(VibrationEffect.Composition.PRIMITIVE_SLOW_RISE, VibrationEffect.Composition.PRIMITIVE_CLICK) else intArrayOf(),
        legacyMs = 70L,
        viewConstant = HapticFeedbackConstants.CONFIRM
    ) {
        override fun getApi29Effect() = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) VibrationEffect.createPredefined(VibrationEffect.EFFECT_CLICK) else null
        override fun getApi26Effect(hasAmplitude: Boolean) = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) VibrationEffect.createWaveform(longArrayOf(20, 30, 20), intArrayOf(50, 100, 200), -1) else null
    }

    class ErrorProfile : HapticProfile(
        name = "error",
        primitives = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) intArrayOf(VibrationEffect.Composition.PRIMITIVE_CLICK, VibrationEffect.Composition.PRIMITIVE_CLICK) else intArrayOf(),
        legacyMs = 90L,
        viewConstant = HapticFeedbackConstants.REJECT
    ) {
        override fun getApi29Effect() = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) VibrationEffect.createPredefined(VibrationEffect.EFFECT_HEAVY_CLICK) else null
        override fun getApi26Effect(hasAmplitude: Boolean) = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) VibrationEffect.createWaveform(longArrayOf(30, 30, 30), intArrayOf(180, 0, 180), -1) else null
    }

    class DestructiveConfirm : HapticProfile(
        name = "destructiveConfirm",
        primitives = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) intArrayOf(VibrationEffect.Composition.PRIMITIVE_THUD, VibrationEffect.Composition.PRIMITIVE_CLICK) else intArrayOf(),
        legacyMs = 100L,
        viewConstant = HapticFeedbackConstants.REJECT
    ) {
        override fun getApi29Effect() = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) VibrationEffect.createPredefined(VibrationEffect.EFFECT_HEAVY_CLICK) else null
        override fun getApi26Effect(hasAmplitude: Boolean) = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) VibrationEffect.createWaveform(longArrayOf(40, 20, 40), intArrayOf(255, 0, 255), -1) else null
    }
}
