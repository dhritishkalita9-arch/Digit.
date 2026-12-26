package io.github.dhritishkalita.digit.haptics

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.view.HapticFeedbackConstants
import android.view.View

enum class HapticStrength(val label: String, val scale: Float) {
    OFF("Off", 0f),
    LIGHT("Light", 0.55f),
    CRISP("Crisp", 0.85f),
    STRONG("Strong", 1.0f)
}

enum class HapticStyle {
    MICRO_TICK,
    KEY_CLICK,
    OPERATOR,
    EQUALS_LATCH,
    CLEAR_DROP,
    SPIN_DETENT,
    COPY_SNAP,
    UNLOCK_FANFARE
}

/**
 * Multi-tier hardware-tuned haptics using VibrationEffect.Composition on API 30/31+
 * with distinct mechanical signatures per key role and graceful fallbacks.
 */
class HapticEngine(context: Context) {
    private val appContext = context.applicationContext

    @Volatile
    var strength: HapticStrength = HapticStrength.CRISP

    private val vibrator: Vibrator? by lazy {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            (appContext.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager)?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            appContext.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
    }

    private val hasBasicPrimitives: Boolean by lazy {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            vibrator?.hasVibrator() == true && vibrator?.areAllPrimitivesSupported(
                VibrationEffect.Composition.PRIMITIVE_CLICK,
                VibrationEffect.Composition.PRIMITIVE_TICK
            ) == true
        } else false
    }

    private val hasThud: Boolean by lazy {
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
            vibrator?.areAllPrimitivesSupported(VibrationEffect.Composition.PRIMITIVE_THUD) == true
    }

    private val hasLowTick: Boolean by lazy {
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
            vibrator?.areAllPrimitivesSupported(VibrationEffect.Composition.PRIMITIVE_LOW_TICK) == true
    }

    fun perform(style: HapticStyle, view: View? = null, velocityHint: Float = 0.5f) {
        val gain = strength.scale
        if (gain <= 0f) return
        val v = vibrator
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && v != null && hasBasicPrimitives) {
            try {
                val c = VibrationEffect.startComposition()
                when (style) {
                    HapticStyle.MICRO_TICK -> {
                        c.addPrimitive(VibrationEffect.Composition.PRIMITIVE_TICK, (0.36f * gain).coerceIn(0.1f, 1f))
                    }
                    HapticStyle.KEY_CLICK -> {
                        c.addPrimitive(VibrationEffect.Composition.PRIMITIVE_CLICK, (0.58f * gain).coerceIn(0.15f, 1f))
                    }
                    HapticStyle.OPERATOR -> {
                        c.addPrimitive(VibrationEffect.Composition.PRIMITIVE_CLICK, (0.86f * gain).coerceIn(0.25f, 1f))
                    }
                    HapticStyle.SPIN_DETENT -> {
                        val amp = ((0.22f + 0.30f * velocityHint.coerceIn(0f, 1f)) * gain).coerceIn(0.12f, 0.85f)
                        c.addPrimitive(VibrationEffect.Composition.PRIMITIVE_TICK, amp)
                    }
                    HapticStyle.COPY_SNAP -> {
                        c.addPrimitive(VibrationEffect.Composition.PRIMITIVE_TICK, (0.45f * gain).coerceIn(0.15f, 1f))
                        c.addPrimitive(VibrationEffect.Composition.PRIMITIVE_CLICK, (0.76f * gain).coerceIn(0.25f, 1f), 28)
                    }
                    HapticStyle.EQUALS_LATCH -> {
                        c.addPrimitive(VibrationEffect.Composition.PRIMITIVE_TICK, (0.48f * gain).coerceIn(0.15f, 1f))
                        if (hasThud && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                            c.addPrimitive(VibrationEffect.Composition.PRIMITIVE_THUD, (0.95f * gain).coerceIn(0.35f, 1f), 18)
                        } else {
                            c.addPrimitive(VibrationEffect.Composition.PRIMITIVE_CLICK, (0.95f * gain).coerceIn(0.35f, 1f), 18)
                        }
                    }
                    HapticStyle.CLEAR_DROP -> {
                        if (hasLowTick && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                            c.addPrimitive(VibrationEffect.Composition.PRIMITIVE_LOW_TICK, (0.72f * gain).coerceIn(0.2f, 1f))
                        } else if (hasThud && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                            c.addPrimitive(VibrationEffect.Composition.PRIMITIVE_THUD, (0.58f * gain).coerceIn(0.2f, 1f))
                        } else {
                            c.addPrimitive(VibrationEffect.Composition.PRIMITIVE_TICK, (0.65f * gain).coerceIn(0.2f, 1f))
                        }
                    }
                    HapticStyle.UNLOCK_FANFARE -> {
                        c.addPrimitive(VibrationEffect.Composition.PRIMITIVE_TICK, (0.45f * gain).coerceIn(0.2f, 1f))
                        c.addPrimitive(VibrationEffect.Composition.PRIMITIVE_CLICK, (0.78f * gain).coerceIn(0.3f, 1f), 52)
                        if (hasThud && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                            c.addPrimitive(VibrationEffect.Composition.PRIMITIVE_THUD, (1.0f * gain).coerceIn(0.4f, 1f), 64)
                        } else {
                            c.addPrimitive(VibrationEffect.Composition.PRIMITIVE_CLICK, (1.0f * gain).coerceIn(0.4f, 1f), 64)
                        }
                    }
                }
                v.vibrate(c.compose())
                return
            } catch (_: Exception) {
                // Fall back to view feedback
            }
        }
        view?.let {
            val constant = when (style) {
                HapticStyle.MICRO_TICK, HapticStyle.SPIN_DETENT -> HapticFeedbackConstants.CLOCK_TICK
                HapticStyle.EQUALS_LATCH, HapticStyle.UNLOCK_FANFARE -> HapticFeedbackConstants.LONG_PRESS
                else -> HapticFeedbackConstants.KEYBOARD_TAP
            }
            it.performHapticFeedback(constant)
        }
    }
}
