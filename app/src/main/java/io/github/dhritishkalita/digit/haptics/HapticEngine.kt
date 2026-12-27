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
    ERROR_BUZZ,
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
                        c.addPrimitive(VibrationEffect.Composition.PRIMITIVE_TICK, (0.42f * gain).coerceIn(0.20f, 1f))
                    }
                    HapticStyle.KEY_CLICK -> {
                        // Playful bouncy double-pop matching balloon pop & bubble tap
                        c.addPrimitive(VibrationEffect.Composition.PRIMITIVE_TICK, (0.32f * gain).coerceIn(0.18f, 1f))
                        c.addPrimitive(VibrationEffect.Composition.PRIMITIVE_CLICK, (0.68f * gain).coerceIn(0.25f, 1f), 14)
                    }
                    HapticStyle.OPERATOR -> {
                        // Squishy bubble plop: low bounce into crisp click
                        if (hasLowTick && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                            c.addPrimitive(VibrationEffect.Composition.PRIMITIVE_LOW_TICK, (0.56f * gain).coerceIn(0.24f, 1f))
                        } else {
                            c.addPrimitive(VibrationEffect.Composition.PRIMITIVE_TICK, (0.50f * gain).coerceIn(0.24f, 1f))
                        }
                        c.addPrimitive(VibrationEffect.Composition.PRIMITIVE_CLICK, (0.84f * gain).coerceIn(0.28f, 1f), 22)
                    }
                    HapticStyle.SPIN_DETENT -> {
                        val amp = ((0.28f + 0.32f * velocityHint.coerceIn(0f, 1f)) * gain).coerceIn(0.18f, 0.90f)
                        c.addPrimitive(VibrationEffect.Composition.PRIMITIVE_TICK, amp)
                    }
                    HapticStyle.COPY_SNAP -> {
                        // Sparkling double-ping synced to correct-answer-ding (~81ms sync)
                        c.addPrimitive(VibrationEffect.Composition.PRIMITIVE_TICK, (0.48f * gain).coerceIn(0.22f, 1f))
                        c.addPrimitive(VibrationEffect.Composition.PRIMITIVE_CLICK, (0.86f * gain).coerceIn(0.30f, 1f), 72)
                    }
                    HapticStyle.EQUALS_LATCH -> {
                        // Playful rising triple-bounce matching cartoon-wink-sparkle
                        c.addPrimitive(VibrationEffect.Composition.PRIMITIVE_TICK, (0.42f * gain).coerceIn(0.22f, 1f))
                        c.addPrimitive(VibrationEffect.Composition.PRIMITIVE_CLICK, (0.76f * gain).coerceIn(0.28f, 1f), 38)
                        if (hasThud && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                            c.addPrimitive(VibrationEffect.Composition.PRIMITIVE_THUD, (1.0f * gain).coerceIn(0.40f, 1f), 62)
                        } else {
                            c.addPrimitive(VibrationEffect.Composition.PRIMITIVE_CLICK, (1.0f * gain).coerceIn(0.40f, 1f), 62)
                        }
                    }
                    HapticStyle.ERROR_BUZZ -> {
                        // Cheeky triple buzz-wobble matching quick-wrong-buzzer
                        c.addPrimitive(VibrationEffect.Composition.PRIMITIVE_TICK, (0.78f * gain).coerceIn(0.28f, 1f))
                        c.addPrimitive(VibrationEffect.Composition.PRIMITIVE_TICK, (0.62f * gain).coerceIn(0.24f, 1f), 46)
                        if (hasLowTick && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                            c.addPrimitive(VibrationEffect.Composition.PRIMITIVE_LOW_TICK, (0.82f * gain).coerceIn(0.30f, 1f), 46)
                        } else {
                            c.addPrimitive(VibrationEffect.Composition.PRIMITIVE_CLICK, (0.76f * gain).coerceIn(0.28f, 1f), 46)
                        }
                    }
                    HapticStyle.CLEAR_DROP -> {
                        // Playful tumbling double-drop matching cute-pop-up-zip / drop-2
                        c.addPrimitive(VibrationEffect.Composition.PRIMITIVE_CLICK, (0.58f * gain).coerceIn(0.24f, 1f))
                        if (hasLowTick && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                            c.addPrimitive(VibrationEffect.Composition.PRIMITIVE_LOW_TICK, (0.80f * gain).coerceIn(0.28f, 1f), 34)
                        } else {
                            c.addPrimitive(VibrationEffect.Composition.PRIMITIVE_TICK, (0.72f * gain).coerceIn(0.26f, 1f), 34)
                        }
                    }
                    HapticStyle.UNLOCK_FANFARE -> {
                        // Playful 4-beat cascade matching full cartoon-wink-sparkle
                        c.addPrimitive(VibrationEffect.Composition.PRIMITIVE_TICK, (0.44f * gain).coerceIn(0.22f, 1f))
                        c.addPrimitive(VibrationEffect.Composition.PRIMITIVE_CLICK, (0.72f * gain).coerceIn(0.28f, 1f), 56)
                        c.addPrimitive(VibrationEffect.Composition.PRIMITIVE_CLICK, (0.88f * gain).coerceIn(0.34f, 1f), 78)
                        if (hasThud && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                            c.addPrimitive(VibrationEffect.Composition.PRIMITIVE_THUD, (1.0f * gain).coerceIn(0.42f, 1f), 108)
                        } else {
                            c.addPrimitive(VibrationEffect.Composition.PRIMITIVE_CLICK, (1.0f * gain).coerceIn(0.42f, 1f), 108)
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
                HapticStyle.ERROR_BUZZ -> if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) HapticFeedbackConstants.REJECT else HapticFeedbackConstants.LONG_PRESS
                HapticStyle.EQUALS_LATCH, HapticStyle.UNLOCK_FANFARE -> HapticFeedbackConstants.LONG_PRESS
                else -> HapticFeedbackConstants.KEYBOARD_TAP
            }
            it.performHapticFeedback(constant)
        }
    }
}
